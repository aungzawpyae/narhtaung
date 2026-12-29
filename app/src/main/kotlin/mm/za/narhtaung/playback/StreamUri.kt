package mm.za.narhtaung.playback

import android.net.Uri

/**
 * Placeholder URI for a track that is streamed instead of read from a file. The real, short-lived
 * URL is looked up by [PlaybackService] each time the player opens a connection.
 */
object StreamUri {
    const val SCHEME = "narhtaung-stream"

    fun of(trackId: String): Uri = Uri.Builder().scheme(SCHEME).appendPath(trackId).build()

    fun trackIdOf(uri: Uri): String? = uri.lastPathSegment.takeIf { uri.scheme == SCHEME }
}
