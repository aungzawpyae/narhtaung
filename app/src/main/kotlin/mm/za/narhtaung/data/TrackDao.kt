package mm.za.narhtaung.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks WHERE status = 'READY' ORDER BY addedAt DESC")
    fun observeReady(): Flow<List<Track>>

    /** The whole library, newest first. Tracks without a finished download play over the network. */
    @Query("SELECT * FROM tracks ORDER BY addedAt DESC")
    fun observeLibrary(): Flow<List<Track>>

    @Query("SELECT * FROM tracks WHERE status IN ('QUEUED', 'DOWNLOADING', 'FAILED') ORDER BY addedAt ASC")
    fun observeDownloading(): Flow<List<Track>>

    @Query("SELECT * FROM tracks WHERE id = :id")
    fun observe(id: String): Flow<Track?>

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun find(id: String): Track?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(track: Track): Long

    @Query("UPDATE tracks SET status = :status, error = :error WHERE id = :id")
    suspend fun updateStatus(id: String, status: TrackStatus, error: String?)

    @Query("UPDATE tracks SET downloadedBytes = :downloadedBytes, sizeBytes = :sizeBytes WHERE id = :id")
    suspend fun updateProgress(id: String, downloadedBytes: Long, sizeBytes: Long)

    @Query(
        "UPDATE tracks SET status = 'READY', error = NULL, fileName = :fileName, thumbName = :thumbName, " +
            "sizeBytes = :sizeBytes, downloadedBytes = :sizeBytes WHERE id = :id",
    )
    suspend fun markReady(id: String, fileName: String, thumbName: String?, sizeBytes: Long)

    @Query("UPDATE tracks SET thumbName = :thumbName WHERE id = :id")
    suspend fun updateThumbnail(id: String, thumbName: String)

    @Query("UPDATE tracks SET positionMs = :positionMs, finished = 0, lastPlayedAt = :playedAt WHERE id = :id")
    suspend fun updatePosition(id: String, positionMs: Long, playedAt: Long)

    @Query("UPDATE tracks SET positionMs = 0, finished = 1, lastPlayedAt = :playedAt WHERE id = :id")
    suspend fun markFinished(id: String, playedAt: Long)

    @Query("UPDATE tracks SET playCount = playCount + 1 WHERE id = :id")
    suspend fun incrementPlayCount(id: String)

    @Query("UPDATE tracks SET isFavourite = NOT isFavourite WHERE id = :id")
    suspend fun toggleFavourite(id: String)

    @Query("DELETE FROM tracks WHERE id = :id")
    suspend fun delete(id: String)
}
