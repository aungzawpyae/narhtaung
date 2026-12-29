package mm.za.narhtaung.playback

import mm.za.narhtaung.data.Track
import mm.za.narhtaung.data.TrackStatus
import kotlin.random.Random

data class PlayQueue(val tracks: List<Track>, val startIndex: Int)

/**
 * Builds the queue for "play this list". Shuffling reorders only the queue — the playlist keeps its
 * order — and keeps the tapped track first. Tracks that are not downloaded yet are left out.
 */
fun buildQueue(
    tracks: List<Track>,
    startTrackId: String? = null,
    isShuffled: Boolean = false,
    random: Random = Random,
): PlayQueue {
    val playable = tracks.filter { it.status == TrackStatus.READY && it.fileName != null }
    if (!isShuffled) {
        return PlayQueue(playable, playable.indexOfFirst { it.id == startTrackId }.coerceAtLeast(0))
    }
    val first = playable.firstOrNull { it.id == startTrackId }
    val rest = playable.filter { it !== first }.shuffled(random)
    return PlayQueue(listOfNotNull(first) + rest, 0)
}

object PositionRules {
    /** A listen counts towards "Most played" once more than half of the track has gone by. */
    fun countsAsPlay(positionMs: Long, durationMs: Long): Boolean = durationMs > 0 && positionMs * 2 > durationMs
}
