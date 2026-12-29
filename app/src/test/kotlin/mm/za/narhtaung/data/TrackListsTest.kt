package mm.za.narhtaung.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class TrackListsTest {
    private fun track(
        id: String,
        positionMs: Long = 0,
        finished: Boolean = false,
        playCount: Int = 0,
        lastPlayedAt: Long? = null,
        status: TrackStatus = TrackStatus.READY,
    ) = Track(
        id = id,
        title = id,
        channel = "",
        durationMs = 600_000,
        sourceUrl = "",
        fileName = "$id.m4a",
        status = status,
        positionMs = positionMs,
        finished = finished,
        addedAt = 0,
        playCount = playCount,
        lastPlayedAt = lastPlayedAt,
    )

    @Test
    fun `continue listening holds started, unfinished tracks, latest first`() {
        val tracks = listOf(
            track("untouched"),
            track("older", positionMs = 5_000, lastPlayedAt = 100),
            track("finished", finished = true, lastPlayedAt = 300),
            track("newer", positionMs = 9_000, lastPlayedAt = 200),
            track("stopped at the end", positionMs = 599_000, lastPlayedAt = 400),
            track("downloading", positionMs = 9_000, lastPlayedAt = 500, status = TrackStatus.DOWNLOADING),
            track("streamed", positionMs = 9_000, lastPlayedAt = 50, status = TrackStatus.STREAM),
        )
        assertEquals(listOf("newer", "older", "streamed"), tracks.continueListening().map { it.id })
    }

    @Test
    fun `most played leaves out tracks never played`() {
        val tracks = listOf(track("a", playCount = 2), track("b"), track("c", playCount = 7))
        assertEquals(listOf("c", "a"), tracks.mostPlayed().map { it.id })
    }

    @Test
    fun `playlists sort by last played, then newest`() {
        fun playlist(id: Long, createdAt: Long, lastPlayedAt: Long?) =
            PlaylistWithTracks(Playlist(id, "p$id", createdAt, lastPlayedAt), emptyList())
        val sorted = listOf(playlist(1, 10, null), playlist(2, 20, null), playlist(3, 5, 99)).recentlyPlayedFirst()
        assertEquals(listOf(3L, 2L, 1L), sorted.map { it.playlist.id })
    }

    @Test
    fun `moved reorders in both directions`() {
        val list = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "c", "a", "d"), list.moved(0, 2))
        assertEquals(listOf("d", "a", "b", "c"), list.moved(3, 0))
    }

    @Test
    fun `moved ignores out-of-range and no-op moves`() {
        val list = listOf("a", "b")
        assertSame(list, list.moved(0, 2))
        assertSame(list, list.moved(-1, 0))
        assertSame(list, list.moved(1, 1))
    }
}
