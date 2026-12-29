package mm.za.narhtaung.playback

import mm.za.narhtaung.data.Track
import kotlin.random.Random

data class PlayQueue(val tracks: List<Track>, val startIndex: Int) {
    /** The same queue, starting at [trackId] when it is in it. */
    fun startingAt(trackId: String?): PlayQueue {
        val index = tracks.indexOfFirst { it.id == trackId }
        return if (index >= 0) copy(startIndex = index) else this
    }
}

/**
 * Builds the queue for "play this list". Shuffling reorders only the queue — the playlist keeps its
 * order — and keeps the tapped track first.
 */
fun buildQueue(
    tracks: List<Track>,
    startTrackId: String? = null,
    isShuffled: Boolean = false,
    random: Random = Random,
): PlayQueue {
    if (!isShuffled) {
        return PlayQueue(tracks, tracks.indexOfFirst { it.id == startTrackId }.coerceAtLeast(0))
    }
    val first = tracks.firstOrNull { it.id == startTrackId }
    val rest = tracks.filter { it !== first }.shuffled(random)
    return PlayQueue(listOfNotNull(first) + rest, 0)
}

object PositionRules {
    /** A listen counts towards "Most played" once more than half of the track has gone by. */
    fun countsAsPlay(positionMs: Long, durationMs: Long): Boolean = durationMs > 0 && positionMs * 2 > durationMs
}
