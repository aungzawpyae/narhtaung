package mm.za.narhtaung.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class PlaylistRepository(
    private val playlistDao: PlaylistDao,
    private val trackDao: TrackDao,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** User playlists with their tracks in order, recently played first. */
    val playlists: Flow<List<PlaylistWithTracks>> =
        combine(playlistDao.observePlaylists(), playlistDao.observeEntries()) { playlists, entries ->
            val tracksByPlaylist = entries.groupBy({ it.playlistId }, { it.track })
            playlists
                .map { PlaylistWithTracks(it, tracksByPlaylist[it.id].orEmpty()) }
                .recentlyPlayedFirst()
        }

    /** Null for the auto playlists, which have no row. */
    fun observePlaylist(playlistId: Long): Flow<Playlist?> = playlistDao.observePlaylist(playlistId)

    fun observeTracks(playlistId: Long): Flow<List<Track>> = when (playlistId) {
        Playlist.ALL_DOWNLOADS_ID -> trackDao.observeReady()
        Playlist.FAVOURITES_ID -> trackDao.observeLibrary().map { it.favourites() }
        else -> playlistDao.observeTracks(playlistId)
    }

    suspend fun create(name: String): Long = playlistDao.insert(Playlist(name = name, createdAt = now()))

    suspend fun rename(playlistId: Long, name: String) = playlistDao.rename(playlistId, name)

    /** Deletes the playlist only — the audio files stay in the library. */
    suspend fun delete(playlistId: Long) = playlistDao.delete(playlistId)

    suspend fun addTrack(playlistId: Long, trackId: String) = playlistDao.appendTrack(playlistId, trackId)

    suspend fun removeTrack(playlistId: Long, trackId: String) {
        playlistDao.deleteEntry(playlistId, trackId)
        playlistDao.reorder(playlistId, playlistDao.trackIds(playlistId))
    }

    suspend fun moveTrack(playlistId: Long, from: Int, to: Int) {
        playlistDao.reorder(playlistId, playlistDao.trackIds(playlistId).moved(from, to))
    }

    suspend fun markPlayed(playlistId: Long) {
        if (playlistId > 0) playlistDao.updateLastPlayed(playlistId, now())
    }
}
