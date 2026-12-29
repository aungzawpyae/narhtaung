package mm.za.narhtaung.playback

import mm.za.narhtaung.data.Track
import mm.za.narhtaung.data.TrackStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PlayQueueTest {
    private fun track(
        id: String,
        status: TrackStatus = TrackStatus.READY,
        positionMs: Long = 0,
        finished: Boolean = false,
    ) = Track(
        id = id,
        title = id,
        channel = "",
        durationMs = 600_000,
        sourceUrl = "",
        fileName = if (status == TrackStatus.READY) "$id.m4a" else null,
        status = status,
        positionMs = positionMs,
        finished = finished,
        addedAt = 0,
    )

    private val tracks = listOf("a", "b", "c", "d", "e").map { track(it) }

    @Test
    fun `plays in list order from the tapped track`() {
        val queue = buildQueue(tracks, startTrackId = "c")
        assertEquals(tracks, queue.tracks)
        assertEquals(2, queue.startIndex)
    }

    @Test
    fun `starts at the top when no track is given`() {
        assertEquals(0, buildQueue(tracks).startIndex)
    }

    @Test
    fun `tracks that are not downloaded stay in the queue, because they stream`() {
        val mixed = listOf(track("a"), track("b", TrackStatus.DOWNLOADING), track("c", TrackStatus.STREAM))
        val queue = buildQueue(mixed, startTrackId = "c")
        assertEquals(listOf("a", "b", "c"), queue.tracks.map { it.id })
        assertEquals(2, queue.startIndex)
    }

    @Test
    fun `restarting a queue keeps the track that was playing`() {
        val queue = buildQueue(tracks, startTrackId = "b")
        assertEquals(3, queue.startingAt("d").startIndex)
        assertEquals(1, queue.startingAt("gone").startIndex)
        assertEquals(1, queue.startingAt(null).startIndex)
    }

    @Test
    fun `shuffle keeps every track once and puts the tapped one first`() {
        val queue = buildQueue(tracks, startTrackId = "d", isShuffled = true, random = Random(7))
        assertEquals(0, queue.startIndex)
        assertEquals("d", queue.tracks.first().id)
        assertEquals(tracks.map { it.id }.sorted(), queue.tracks.map { it.id }.sorted())
    }

    @Test
    fun `shuffle does not change the source list`() {
        val before = tracks.map { it.id }
        buildQueue(tracks, isShuffled = true, random = Random(7))
        assertEquals(before, tracks.map { it.id })
    }

    @Test
    fun `resumes only unfinished tracks that are neither at the very start nor the very end`() {
        assertEquals(120_000L, track("a", positionMs = 120_000).resumePositionMs)
        assertNull(track("a", positionMs = 1_000).resumePositionMs)
        assertNull(track("a", positionMs = 595_000).resumePositionMs)
        assertNull(track("a", positionMs = 120_000, finished = true).resumePositionMs)
    }

    @Test
    fun `a play counts once past the halfway point`() {
        assertFalse(PositionRules.countsAsPlay(300_000, 600_000))
        assertTrue(PositionRules.countsAsPlay(300_001, 600_000))
        assertFalse(PositionRules.countsAsPlay(5_000, 0))
    }
}
