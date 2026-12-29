package mm.za.narhtaung.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import mm.za.narhtaung.data.AudioFiles
import mm.za.narhtaung.data.Settings
import mm.za.narhtaung.data.Track

data class PlaybackState(
    val trackId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val speed: Float = 1f,
    val queueIds: List<String> = emptyList(),
    val hasNext: Boolean = false,
) {
    val progress: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

/** The UI's handle on [PlaybackService]. Commands issued before the service connects are run once it has. */
class PlaybackController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val files: AudioFiles,
    private val settings: StateFlow<Settings>,
) {
    private var controller: MediaController? = null
    private var isConnecting = false
    private val pendingCommands = mutableListOf<(MediaController) -> Unit>()
    private var sleepJob: Job? = null

    /** The queue last sent to the service, kept so playback can be restarted after the service stops. */
    private var lastQueue: PlayQueue? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    /** Name of the playlist the queue was started from. */
    private val _queueTitle = MutableStateFlow<String?>(null)
    val queueTitle: StateFlow<String?> = _queueTitle.asStateFlow()

    /** Wall-clock time at which the sleep timer pauses playback, or null when it is off. */
    private val _sleepTimerEndsAt = MutableStateFlow<Long?>(null)
    val sleepTimerEndsAt: StateFlow<Long?> = _sleepTimerEndsAt.asStateFlow()

    init {
        scope.launch {
            while (isActive) {
                delay(POSITION_TICK_MS)
                val current = controller ?: continue
                if (current.isPlaying) _state.update { it.copy(positionMs = current.currentPosition) }
            }
        }
    }

    /** Binds to the service so that a session already playing shows up in the UI. */
    fun connect() {
        if (controller != null || isConnecting) return
        isConnecting = true
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token)
            .setListener(object : MediaController.Listener {
                // The service stops itself after a while paused. Drop the dead handle so that the
                // next command reconnects instead of being sent nowhere.
                override fun onDisconnected(disconnected: MediaController) {
                    if (controller === disconnected) controller = null
                    _state.update { it.copy(isPlaying = false) }
                }
            })
            .buildAsync()
        future.addListener(
            {
                isConnecting = false
                val connected = try {
                    future.get()
                } catch (e: Exception) {
                    pendingCommands.clear()
                    return@addListener
                }
                controller = connected
                connected.addListener(object : Player.Listener {
                    override fun onEvents(player: Player, events: Player.Events) = publish(player)
                })
                publish(connected)
                pendingCommands.forEach { it(connected) }
                pendingCommands.clear()
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun play(queue: PlayQueue, sourceTitle: String?) {
        if (queue.tracks.isEmpty()) return
        _queueTitle.value = sourceTitle
        lastQueue = queue
        withController { start(it, queue) }
    }

    fun togglePlay() = withController {
        when {
            it.isPlaying -> it.pause()
            // A restarted service has an empty player: load what was playing before, at the same track.
            it.mediaItemCount == 0 -> lastQueue?.let { queue -> start(it, queue.startingAt(state.value.trackId)) }
            else -> {
                // After an error the player sits idle and has to be prepared again before it plays.
                if (it.playbackState == Player.STATE_IDLE) it.prepare()
                if (it.playbackState == Player.STATE_ENDED) it.seekToDefaultPosition()
                it.play()
            }
        }
    }

    private fun start(player: MediaController, queue: PlayQueue) {
        player.setMediaItems(queue.tracks.map(::mediaItemOf), queue.startIndex, C.TIME_UNSET)
        player.prepare()
        player.play()
    }

    fun seekTo(positionMs: Long) = withController {
        it.seekTo(positionMs)
        _state.update { state -> state.copy(positionMs = positionMs) }
    }

    /** Skip lengths come from Settings and apply immediately, so they are read on every press. */
    fun skipBack() = withController {
        seekTo((it.currentPosition - settings.value.skipBackSec * 1000L).coerceAtLeast(0))
    }

    fun skipForward() = withController {
        val target = it.currentPosition + settings.value.skipForwardSec * 1000L
        seekTo(if (it.duration == C.TIME_UNSET) target else target.coerceAtMost(it.duration))
    }

    fun next() = withController { it.seekToNextMediaItem() }
    fun previous() = withController { it.seekToPrevious() }
    fun jumpTo(queueIndex: Int) = withController { it.seekToDefaultPosition(queueIndex) }
    fun setSpeed(speed: Float) = withController { it.setPlaybackSpeed(speed) }

    /** Pauses playback after [minutes]; null turns the timer off. */
    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        if (minutes == null) {
            _sleepTimerEndsAt.value = null
            return
        }
        _sleepTimerEndsAt.value = System.currentTimeMillis() + minutes * 60_000L
        sleepJob = scope.launch {
            delay(minutes * 60_000L)
            controller?.pause()
            _sleepTimerEndsAt.value = null
        }
    }

    private fun withController(command: (MediaController) -> Unit) {
        val current = controller
        if (current != null) {
            command(current)
        } else {
            pendingCommands += command
            connect()
        }
    }

    private fun publish(player: Player) {
        // A freshly restarted service reports an empty player; keep showing the last track until it is reloaded.
        if (player.mediaItemCount == 0 && lastQueue != null) {
            _state.update { it.copy(isPlaying = false) }
            return
        }
        _state.value = PlaybackState(
            trackId = player.currentMediaItem?.mediaId,
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0),
            durationMs = player.duration.takeIf { it != C.TIME_UNSET } ?: 0,
            speed = player.playbackParameters.speed,
            queueIds = List(player.mediaItemCount) { player.getMediaItemAt(it).mediaId },
            hasNext = player.hasNextMediaItem(),
        )
    }

    private fun mediaItemOf(track: Track): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.channel)
            .setArtworkUri(files.thumbOf(track)?.let(Uri::fromFile))
            .build()
        return MediaItem.Builder()
            .setMediaId(track.id)
            .setMediaMetadata(metadata)
            .setRequestMetadata(
                MediaItem.RequestMetadata.Builder().setMediaUri(playbackUriOf(track)).build(),
            )
            .build()
    }

    /** The downloaded file when there is one, otherwise a placeholder the service resolves to a stream. */
    private fun playbackUriOf(track: Track): Uri =
        files.audioOf(track)?.takeIf { track.isDownloaded }?.let(Uri::fromFile) ?: StreamUri.of(track.id)

    private companion object {
        const val POSITION_TICK_MS = 500L
    }
}
