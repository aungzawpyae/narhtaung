package mm.za.narhtaung.browse

import java.net.URI
import java.net.URISyntaxException

/** Reads a video id out of a page URL. It only ever looks at the URL, never at page content. */
object VideoUrlDetector {
    private val idPattern = Regex("[A-Za-z0-9_-]{11}")
    private val watchHosts = setOf("youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com")
    private val pathPrefixes = listOf("/shorts/", "/live/", "/embed/")
    private val urlPattern = Regex("https?://\\S+")

    /** The video id if [url] is a video page, otherwise null. */
    fun videoId(url: String): String? {
        val uri = try {
            URI(url.trim())
        } catch (e: URISyntaxException) {
            return null
        }
        val host = uri.host?.lowercase() ?: return null
        val path = uri.path.orEmpty()
        val candidate = when {
            host == "youtu.be" -> path.removePrefix("/").substringBefore('/')
            host !in watchHosts -> return null
            path == "/watch" -> queryParameter(uri.rawQuery, "v")
            else -> pathPrefixes.firstOrNull { path.startsWith(it) }?.let { path.removePrefix(it).substringBefore('/') }
        }
        return candidate?.takeIf { idPattern.matches(it) }
    }

    /** A canonical page URL for [videoId], used as the track's sourceUrl. */
    fun watchUrl(videoId: String) = "https://www.youtube.com/watch?v=$videoId"

    /** Share intents often wrap the link in other text ("Watch this: https://…"). */
    fun firstVideoUrl(text: String): String? =
        urlPattern.findAll(text).map { it.value }.firstNotNullOfOrNull { url -> videoId(url)?.let(::watchUrl) }

    private fun queryParameter(rawQuery: String?, name: String): String? =
        rawQuery?.split('&')?.firstOrNull { it.startsWith("$name=") }?.substringAfter('=')
}
