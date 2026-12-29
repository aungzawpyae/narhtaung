package mm.za.narhtaung.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mm.za.narhtaung.data.PlaylistRepository
import mm.za.narhtaung.data.PlaylistWithTracks
import mm.za.narhtaung.data.Track
import mm.za.narhtaung.data.TrackRepository
import mm.za.narhtaung.playback.PlaybackController
import mm.za.narhtaung.playback.PlaybackState

data class PlayerUiState(
    val track: Track? = null,
    val playback: PlaybackState = PlaybackState(),
    val queueTitle: String? = null,
    val queue: List<Track> = emptyList(),
    val sleepTimerEndsAt: Long? = null,
)

/** Backs both the mini-player and the full Player screen. */
class PlayerViewModel(
    private val trackRepository: TrackRepository,
    private val playlistRepository: PlaylistRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {
    val uiState: StateFlow<PlayerUiState> = combine(
        playbackController.state,
        trackRepository.libraryTracks,
        playbackController.queueTitle,
        playbackController.sleepTimerEndsAt,
    ) { playback, tracks, queueTitle, sleepTimerEndsAt ->
        val tracksById = tracks.associateBy { it.id }
        PlayerUiState(
            track = tracksById[playback.trackId],
            playback = playback,
            queueTitle = queueTitle,
            queue = playback.queueIds.mapNotNull(tracksById::get),
            sleepTimerEndsAt = sleepTimerEndsAt,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerUiState())

    val playlists: StateFlow<List<PlaylistWithTracks>> =
        playlistRepository.playlists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun connect() = playbackController.connect()
    fun togglePlay() = playbackController.togglePlay()
    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)
    fun skipBack() = playbackController.skipBack()
    fun skipForward() = playbackController.skipForward()
    fun next() = playbackController.next()
    fun previous() = playbackController.previous()
    fun jumpTo(trackId: String) {
        val queueIndex = uiState.value.playback.queueIds.indexOf(trackId)
        if (queueIndex >= 0) playbackController.jumpTo(queueIndex)
    }

    fun setSpeed(speed: Float) = playbackController.setSpeed(speed)
    fun setSleepTimer(minutes: Int?) = playbackController.setSleepTimer(minutes)

    fun download(trackId: String) {
        viewModelScope.launch { trackRepository.queueDownload(trackId) }
    }

    fun toggleFavourite(trackId: String) {
        viewModelScope.launch { trackRepository.toggleFavourite(trackId) }
    }

    fun addToPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch { playlistRepository.addTrack(playlistId, trackId) }
    }

    fun addToNewPlaylist(name: String, trackId: String) {
        viewModelScope.launch { playlistRepository.addTrack(playlistRepository.create(name), trackId) }
    }
}
