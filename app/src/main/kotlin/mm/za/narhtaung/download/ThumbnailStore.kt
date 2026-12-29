package mm.za.narhtaung.download

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mm.za.narhtaung.data.AudioFiles
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/** Saves a track's cover picture next to its audio so that it shows without a network connection. */
class ThumbnailStore(private val client: OkHttpClient, private val files: AudioFiles) {
    /**
     * Returns the saved file's name, or null when it could not be fetched — the audio is what
     * matters, a missing picture only means a placeholder cover.
     */
    suspend fun save(trackId: String, url: String): String? = withContext(Dispatchers.IO) {
        val target = files.thumb(trackId)
        try {
            target.parentFile?.mkdirs()
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                target.outputStream().use { response.body.byteStream().copyTo(it) }
            }
            files.thumbName(trackId)
        } catch (e: IOException) {
            target.delete()
            null
        }
    }
}
