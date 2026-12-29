package mm.za.narhtaung.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import mm.za.narhtaung.data.PlaylistRepository
import mm.za.narhtaung.data.PlaylistWithTracks
import mm.za.narhtaung.data.Track
import mm.za.narhtaung.data.TrackRepository
import mm.za.narhtaung.data.continueListening
import mm.za.narhtaung.data.mostPlayed
import mm.za.narhtaung.playback.PlaybackController
import mm.za.narhtaung.playback.buildQueue

data class HomeUiState(
    /** False until the library has been read once, so the empty state does not flash on launch. */
    val isLoaded: Boolean = false,
    val isLibraryEmpty: Boolean = true,
    /** Recently played first; the first few also appear as quick-access tiles. */
    val playlists: List<PlaylistWithTracks> = emptyList(),
    val continueListening: List<Track> = emptyList(),
    val recentlyAdded: List<Track> = emptyList(),
    val mostPlayed: List<Track> = emptyList(),
    val currentTrackId: String? = null,
) {
    val quickPlaylists: List<PlaylistWithTracks> get() = playlists.take(QUICK_PLAYLISTS)

    private companion object {
        const val QUICK_PLAYLISTS = 4
    }
}

class HomeViewModel(
    trackRepository: TrackRepository,
    playlistRepository: PlaylistRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {
    val uiState: StateFlow<HomeUiState> = combine(
        trackRepository.libraryTracks,
        playlistRepository.playlists,
        playbackController.state,
    ) { tracks, playlists, playback ->
        HomeUiState(
            isLoaded = true,
            isLibraryEmpty = tracks.isEmpty(),
            playlists = playlists,
            continueListening = tracks.continueListening().take(SHELF_SIZE),
            recentlyAdded = tracks.take(SHELF_SIZE),
            mostPlayed = tracks.mostPlayed().take(SHELF_SIZE),
            currentTrackId = playback.trackId,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** Plays [tracks] as the queue, starting at the tapped one. */
    fun play(tracks: List<Track>, trackId: String, sourceTitle: String) {
        playbackController.play(buildQueue(tracks, trackId), sourceTitle)
    }

    private companion object {
        const val SHELF_SIZE = 12
    }
}
