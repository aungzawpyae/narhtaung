package mm.za.narhtaung.playback

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import mm.za.narhtaung.NarHtaungApp
import mm.za.narhtaung.MainActivity
import mm.za.narhtaung.extract.NewPipeDownloader
import mm.za.narhtaung.extract.ResolveException
import java.io.IOException

/** Background audio: owns the player, the media notification, and saving where each track stopped. */
@OptIn(UnstableApi::class) // wake mode and discontinuity details are not in media3's stable surface yet
class PlaybackService : MediaSessionService() {
    private val scope = MainScope()
    private val trackRepository get() = (application as NarHtaungApp).container.trackRepository
    private var session: MediaSession? = null
    private lateinit var player: ExoPlayer

    /** The track already counted towards playCount during this play-through. */
    private var countedTrackId: String? = null

    /** The streamed track whose link was already refreshed after an error, to avoid retrying forever. */
    private var retriedTrackId: String? = null

    override fun onCreate() {
        super.onCreate()
        val settings = (application as NarHtaungApp).container.settings.value
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            // Streamed tracks need the network kept awake too while the screen is off.
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setMediaSourceFactory(DefaultMediaSourceFactory(this).setDataSourceFactory(dataSourceFactory()))
            .build()
        player.setPlaybackSpeed(settings.playbackSpeed)
        player.addListener(progressListener)

        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player)
            .setCallback(sessionCallback)
            .setSessionActivity(openApp)
            .build()

        scope.launch {
            while (isActive) {
                delay(SAVE_INTERVAL_MS)
                if (player.isPlaying) saveProgress()
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        session?.release()
        session = null
        player.release()
        scope.cancel()
        super.onDestroy()
    }

    /**
     * Reads files as usual, and swaps a [StreamUri] placeholder for the track's current stream URL
     * every time a connection is opened — stream links expire, so they cannot be fixed up front.
     */
    private fun dataSourceFactory(): DataSource.Factory {
        val http = DefaultHttpDataSource.Factory().setUserAgent(NewPipeDownloader.USER_AGENT)
        return ResolvingDataSource.Factory(DefaultDataSource.Factory(this, http)) { dataSpec ->
            val trackId = StreamUri.trackIdOf(dataSpec.uri) ?: return@Factory dataSpec
            val url = try {
                // Runs on the player's loading thread, where blocking is expected.
                runBlocking { trackRepository.streamUrl(trackId) }
            } catch (e: ResolveException) {
                throw IOException("Could not look up the stream", e)
            }
            dataSpec.withUri(Uri.parse(url))
        }
    }

    private fun isStreaming(mediaItem: MediaItem?): Boolean =
        mediaItem?.localConfiguration?.uri?.scheme == StreamUri.SCHEME

    private fun saveProgress() {
        val trackId = player.currentMediaItem?.mediaId ?: return
        val positionMs = player.currentPosition
        val durationMs = player.duration
        scope.launch {
            trackRepository.savePosition(trackId, positionMs)
            if (countedTrackId != trackId && PositionRules.countsAsPlay(positionMs, durationMs)) {
                countedTrackId = trackId
                trackRepository.countPlay(trackId)
            }
        }
    }

    private val progressListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!isPlaying && player.playbackState != Player.STATE_ENDED) saveProgress()
        }

        /** A stream link that expired mid-play fails with an I/O error: get a new one and carry on, once. */
        override fun onPlayerError(error: PlaybackException) {
            val current = player.currentMediaItem ?: return
            val isIoError = error.errorCode in IO_ERROR_CODES
            if (!isStreaming(current) || !isIoError || retriedTrackId == current.mediaId) return
            retriedTrackId = current.mediaId
            trackRepository.forgetStreamUrl(current.mediaId)
            player.prepare()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) retriedTrackId = null
            if (playbackState != Player.STATE_ENDED) return
            val trackId = player.currentMediaItem?.mediaId ?: return
            scope.launch { trackRepository.markFinished(trackId) }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            val previousId = oldPosition.mediaItem?.mediaId ?: return
            if (previousId == newPosition.mediaItem?.mediaId) return
            scope.launch {
                if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) {
                    trackRepository.markFinished(previousId)
                } else {
                    // Skipped away, or the queue was replaced: remember where the old track stopped.
                    trackRepository.savePosition(previousId, oldPosition.positionMs)
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val trackId = mediaItem?.mediaId ?: return
            countedTrackId = null
            scope.launch {
                val track = trackRepository.find(trackId) ?: return@launch
                val resumeMs = track.resumePositionMs ?: return@launch
                val isStillAtStart = player.currentMediaItem?.mediaId == trackId &&
                    player.currentPosition < RESUME_WINDOW_MS
                if (isStillAtStart) player.seekTo(resumeMs)
            }
        }
    }

    private val sessionCallback = object : MediaSession.Callback {
        /** Controllers cannot send playable URIs across the session; they arrive in requestMetadata. */
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>,
        ): ListenableFuture<List<MediaItem>> = Futures.immediateFuture(
            mediaItems.map { it.buildUpon().setUri(it.requestMetadata.mediaUri).build() },
        )
    }

    private companion object {
        const val SAVE_INTERVAL_MS = 5_000L
        const val RESUME_WINDOW_MS = 2_000L
        val IO_ERROR_CODES = 2000..2999
    }
}
