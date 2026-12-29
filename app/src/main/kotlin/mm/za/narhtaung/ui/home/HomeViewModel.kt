package mm.za.narhtaung.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mm.za.narhtaung.data.PlaylistRepository
import mm.za.narhtaung.data.PlaylistWithTracks
import mm.za.narhtaung.data.Track
import mm.za.narhtaung.data.TrackRepository
import mm.za.narhtaung.data.continueListening
import mm.za.narhtaung.data.favourites
import mm.za.narhtaung.data.mostPlayed
import mm.za.narhtaung.playback.PlaybackController
import mm.za.narhtaung.playback.buildQueue

enum class HomeFilter { FAVOURITES, MOST_PLAYED, RECENT }

data class HomeUiState(
    val isLibraryEmpty: Boolean = false,
    /** The two most recently played playlists, shown next to Favourites and All downloads. */
    val shortcutPlaylists: List<PlaylistWithTracks> = emptyList(),
    val continueListening: List<Track> = emptyList(),
    val filter: HomeFilter = HomeFilter.RECENT,
    val tracks: List<Track> = emptyList(),
    val currentTrackId: String? = null,
)

class HomeViewModel(
    private val trackRepository: TrackRepository,
    playlistRepository: PlaylistRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {
    private val filter = MutableStateFlow(HomeFilter.RECENT)

    val uiState: StateFlow<HomeUiState> = combine(
        trackRepository.readyTracks,
        playlistRepository.playlists,
        filter,
        playbackController.state,
    ) { tracks, playlists, filter, playback ->
        HomeUiState(
            isLibraryEmpty = tracks.isEmpty(),
            shortcutPlaylists = playlists.take(2),
            continueListening = tracks.continueListening(),
            filter = filter,
            tracks = when (filter) {
                HomeFilter.FAVOURITES -> tracks.favourites()
                HomeFilter.MOST_PLAYED -> tracks.mostPlayed()
                HomeFilter.RECENT -> tracks
            },
            currentTrackId = playback.trackId,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun selectFilter(newFilter: HomeFilter) {
        filter.value = newFilter
    }

    fun play(tracks: List<Track>, trackId: String, sourceTitle: String) {
        playbackController.play(buildQueue(tracks, trackId), sourceTitle)
    }

    fun toggleFavourite(trackId: String) {
        viewModelScope.launch { trackRepository.toggleFavourite(trackId) }
    }
}
