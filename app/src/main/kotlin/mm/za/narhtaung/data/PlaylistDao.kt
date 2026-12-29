package mm.za.narhtaung.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists")
    fun observePlaylists(): Flow<List<Playlist>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    fun observePlaylist(id: Long): Flow<Playlist?>

    @Query(
        "SELECT pt.playlistId AS playlistId, pt.position AS position, t.* FROM playlist_tracks pt " +
            "JOIN tracks t ON t.id = pt.trackId ORDER BY pt.playlistId, pt.position",
    )
    fun observeEntries(): Flow<List<PlaylistEntry>>

    @Query(
        "SELECT t.* FROM playlist_tracks pt JOIN tracks t ON t.id = pt.trackId " +
            "WHERE pt.playlistId = :playlistId ORDER BY pt.position",
    )
    fun observeTracks(playlistId: Long): Flow<List<Track>>

    @Query("SELECT trackId FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position")
    suspend fun trackIds(playlistId: Long): List<String>

    @Insert
    suspend fun insert(playlist: Playlist): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("UPDATE playlists SET lastPlayedAt = :playedAt WHERE id = :id")
    suspend fun updateLastPlayed(id: Long, playedAt: Long)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun lastPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntry(entry: PlaylistTrack)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun deleteEntry(playlistId: Long, trackId: String)

    @Query("UPDATE playlist_tracks SET position = :position WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun updatePosition(playlistId: Long, trackId: String, position: Int)

    @Transaction
    suspend fun appendTrack(playlistId: Long, trackId: String) {
        insertEntry(PlaylistTrack(playlistId, trackId, lastPosition(playlistId) + 1))
    }

    @Transaction
    suspend fun reorder(playlistId: Long, orderedTrackIds: List<String>) {
        orderedTrackIds.forEachIndexed { position, trackId -> updatePosition(playlistId, trackId, position) }
    }
}
