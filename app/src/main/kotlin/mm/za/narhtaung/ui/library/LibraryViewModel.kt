package mm.za.narhtaung.ui.library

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
import mm.za.narhtaung.data.favourites
import mm.za.narhtaung.playback.PlaybackController
import mm.za.narhtaung.playback.buildQueue

enum class LibraryTab { PLAYLISTS, TRACKS, DOWNLOADING }

data class LibraryUiState(
    val tab: LibraryTab = LibraryTab.PLAYLISTS,
    val playlists: List<PlaylistWithTracks> = emptyList(),
    val tracks: List<Track> = emptyList(),
    val downloading: List<Track> = emptyList(),
    val currentTrackId: String? = null,
) {
    val favouriteCount: Int get() = tracks.favourites().size
    val downloadedCount: Int get() = tracks.count { it.isDownloaded }
    val downloadedBytes: Long get() = tracks.filter { it.isDownloaded }.sumOf { it.sizeBytes }
}

class LibraryViewModel(
    private val trackRepository: TrackRepository,
    private val playlistRepository: PlaylistRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {
    private val tab = MutableStateFlow(LibraryTab.PLAYLISTS)

    val uiState: StateFlow<LibraryUiState> = combine(
        tab,
        playlistRepository.playlists,
        trackRepository.libraryTracks,
        trackRepository.downloadingTracks,
        playbackController.state,
    ) { tab, playlists, tracks, downloading, playback ->
        LibraryUiState(tab, playlists, tracks, downloading, playback.trackId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    fun selectTab(newTab: LibraryTab) {
        tab.value = newTab
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch { playlistRepository.create(name) }
    }

    fun renamePlaylist(playlistId: Long, name: String) {
        viewModelScope.launch { playlistRepository.rename(playlistId, name) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { playlistRepository.delete(playlistId) }
    }

    fun play(trackId: String, sourceTitle: String) {
        playbackController.play(buildQueue(uiState.value.tracks, trackId), sourceTitle)
    }

    fun addToPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch { playlistRepository.addTrack(playlistId, trackId) }
    }

    fun addToNewPlaylist(name: String, trackId: String) {
        viewModelScope.launch { playlistRepository.addTrack(playlistRepository.create(name), trackId) }
    }

    /** Downloads a stream-only track, or retries a failed download. */
    fun download(trackId: String) {
        viewModelScope.launch { trackRepository.queueDownload(trackId) }
    }

    /** Also used to cancel a download: it stops the work and removes the partial file. */
    fun deleteTrack(trackId: String) {
        viewModelScope.launch { trackRepository.delete(trackId) }
    }
}
