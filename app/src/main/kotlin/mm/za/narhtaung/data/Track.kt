package mm.za.narhtaung.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TrackStatus {
    /** In the library but not downloaded: it plays over the network. */
    STREAM,
    QUEUED,
    DOWNLOADING,
    READY,
    FAILED,
}

@Entity(tableName = "tracks")
data class Track(
    /** Video id of the source. */
    @PrimaryKey val id: String,
    val title: String,
    val channel: String,
    val durationMs: Long,
    val sourceUrl: String,
    /** File name inside files/audio/, null until the download has finished. */
    val fileName: String? = null,
    /** File name inside files/thumbs/. */
    val thumbName: String? = null,
    val sizeBytes: Long = 0,
    val downloadedBytes: Long = 0,
    val status: TrackStatus = TrackStatus.QUEUED,
    /** Name of the last [mm.za.narhtaung.extract.ResolveError], or null. */
    val error: String? = null,
    val positionMs: Long = 0,
    val finished: Boolean = false,
    val addedAt: Long,
    val isFavourite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long? = null,
    val membersOnly: Boolean = false,
) {
    /**
     * Where to pick the track up again, or null to start from the beginning: finished tracks, and
     * positions within the first seconds or the last seconds, are not worth resuming.
     */
    val resumePositionMs: Long?
        get() = positionMs.takeIf {
            !finished && it >= MIN_RESUME_MS && it < durationMs - END_MARGIN_MS
        }

    /** Downloaded, or streamable. Tracks that are mid-download are not playable yet. */
    val isPlayable: Boolean
        get() = status == TrackStatus.STREAM || (status == TrackStatus.READY && fileName != null)

    val isDownloaded: Boolean
        get() = status == TrackStatus.READY

    val remainingMs: Long
        get() = (durationMs - positionMs).coerceAtLeast(0)

    private companion object {
        const val MIN_RESUME_MS = 3_000L
        const val END_MARGIN_MS = 10_000L
    }
}
