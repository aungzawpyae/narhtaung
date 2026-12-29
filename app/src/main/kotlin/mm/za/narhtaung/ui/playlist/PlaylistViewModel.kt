package mm.za.narhtaung.ui.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mm.za.narhtaung.data.Playlist
import mm.za.narhtaung.data.PlaylistRepository
import mm.za.narhtaung.data.PlaylistWithTracks
import mm.za.narhtaung.data.Track
import mm.za.narhtaung.data.TrackRepository
import mm.za.narhtaung.playback.PlaybackController
import mm.za.narhtaung.playback.buildQueue

data class PlaylistUiState(
    /** Null for the auto playlists and while loading. */
    val playlist: Playlist? = null,
    val tracks: List<Track> = emptyList(),
    /** Library tracks that are not in this playlist yet. */
    val addableTracks: List<Track> = emptyList(),
    val otherPlaylists: List<PlaylistWithTracks> = emptyList(),
    val currentTrackId: String? = null,
) {
    val totalDurationMs: Long get() = tracks.sumOf { it.durationMs }
    val isAllOffline: Boolean get() = tracks.isNotEmpty() && tracks.all { it.isDownloaded }
}

class PlaylistViewModel(
    private val playlistId: Long,
    private val trackRepository: TrackRepository,
    private val playlistRepository: PlaylistRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {
    /** Auto playlists (All downloads, Favourites) cannot be renamed, reordered or edited. */
    val isEditable: Boolean = playlistId > 0

    val uiState: StateFlow<PlaylistUiState> = combine(
        playlistRepository.observePlaylist(playlistId),
        playlistRepository.observeTracks(playlistId),
        trackRepository.libraryTracks,
        playlistRepository.playlists,
        playbackController.state,
    ) { playlist, tracks, libraryTracks, playlists, playback ->
        val idsInPlaylist = tracks.mapTo(HashSet()) { it.id }
        PlaylistUiState(
            playlist = playlist,
            tracks = tracks,
            addableTracks = libraryTracks.filter { it.id !in idsInPlaylist },
            otherPlaylists = playlists.filter { it.playlist.id != playlistId },
            currentTrackId = playback.trackId,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlaylistUiState())

    fun play(sourceTitle: String, trackId: String? = null, isShuffled: Boolean = false) {
        playbackController.play(buildQueue(uiState.value.tracks, trackId, isShuffled), sourceTitle)
        viewModelScope.launch { playlistRepository.markPlayed(playlistId) }
    }

    fun rename(name: String) {
        viewModelScope.launch { playlistRepository.rename(playlistId, name) }
    }

    fun delete() {
        viewModelScope.launch { playlistRepository.delete(playlistId) }
    }

    fun addTrack(trackId: String) {
        viewModelScope.launch { playlistRepository.addTrack(playlistId, trackId) }
    }

    fun removeTrack(trackId: String) {
        viewModelScope.launch { playlistRepository.removeTrack(playlistId, trackId) }
    }

    fun moveTrack(from: Int, to: Int) {
        viewModelScope.launch { playlistRepository.moveTrack(playlistId, from, to) }
    }

    fun addToPlaylist(otherPlaylistId: Long, trackId: String) {
        viewModelScope.launch { playlistRepository.addTrack(otherPlaylistId, trackId) }
    }

    fun addToNewPlaylist(name: String, trackId: String) {
        viewModelScope.launch { playlistRepository.addTrack(playlistRepository.create(name), trackId) }
    }

    fun deleteDownload(trackId: String) {
        viewModelScope.launch { trackRepository.delete(trackId) }
    }
}
