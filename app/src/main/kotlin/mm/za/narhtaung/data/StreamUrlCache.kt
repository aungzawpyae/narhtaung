package mm.za.narhtaung.data

import java.util.concurrent.ConcurrentHashMap

/**
 * Remembers the short-lived stream URL of tracks that are played without downloading. Entries are
 * dropped after [ttlMs], well before the source lets them expire, so a stale link is rarely handed out.
 */
class StreamUrlCache(
    private val ttlMs: Long = 60 * 60 * 1000L,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private data class Entry(val url: String, val savedAt: Long)

    private val entries = ConcurrentHashMap<String, Entry>()

    fun put(trackId: String, url: String) {
        entries[trackId] = Entry(url, now())
    }

    fun get(trackId: String): String? {
        val entry = entries[trackId] ?: return null
        if (now() - entry.savedAt >= ttlMs) {
            entries.remove(trackId)
            return null
        }
        return entry.url
    }

    fun remove(trackId: String) {
        entries.remove(trackId)
    }
}
