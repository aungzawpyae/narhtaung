package mm.za.narhtaung.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreamUrlCacheTest {
    private var clock = 0L
    private val cache = StreamUrlCache(ttlMs = 1_000, now = { clock })

    @Test
    fun `returns a link until it is too old`() {
        cache.put("a", "https://example.com/a")

        clock = 999
        assertEquals("https://example.com/a", cache.get("a"))

        clock = 1_000
        assertNull(cache.get("a"))
    }

    @Test
    fun `a newer link replaces the old one and restarts its age`() {
        cache.put("a", "https://example.com/old")
        clock = 900
        cache.put("a", "https://example.com/new")

        clock = 1_500
        assertEquals("https://example.com/new", cache.get("a"))
    }

    @Test
    fun `forgets a link that was rejected`() {
        cache.put("a", "https://example.com/a")
        cache.remove("a")

        assertNull(cache.get("a"))
        assertNull(cache.get("never saved"))
    }
}
