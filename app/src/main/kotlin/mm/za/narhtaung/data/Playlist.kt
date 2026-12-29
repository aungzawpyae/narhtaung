package mm.za.narhtaung.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
    val lastPlayedAt: Long? = null,
) {
    companion object {
        /** Auto playlists are queries, not rows; they use negative ids. */
        const val ALL_DOWNLOADS_ID = -1L
        const val FAVOURITES_ID = -2L
    }
}

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = Playlist::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = Track::class,
            parentColumns = ["id"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("trackId")],
)
data class PlaylistTrack(
    val playlistId: Long,
    val trackId: String,
    val position: Int,
)

/** One row of the playlist ⨝ track join. */
data class PlaylistEntry(
    val playlistId: Long,
    val position: Int,
    @Embedded val track: Track,
)

data class PlaylistWithTracks(
    val playlist: Playlist,
    val tracks: List<Track>,
) {
    val totalDurationMs: Long
        get() = tracks.sumOf { it.durationMs }
}
