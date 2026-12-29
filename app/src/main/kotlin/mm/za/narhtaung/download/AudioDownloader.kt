package mm.za.narhtaung.download

import kotlinx.coroutines.ensureActive
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.coroutines.coroutineContext

class HttpStatusException(val code: Int) : IOException("HTTP $code")

/**
 * Downloads a file in Range-request chunks, appending to [File] so that a second call continues
 * where a failed one stopped. Chunking also avoids the throttling some hosts apply to one long request.
 */
class AudioDownloader(
    private val client: OkHttpClient,
    private val chunkBytes: Long = 8L * 1024 * 1024,
) {
    /**
     * Blocking I/O — call it from an IO dispatcher. Returns the total size in bytes.
     * On [IOException] the bytes received so far stay in [target].
     */
    suspend fun download(
        url: String,
        target: File,
        onProgress: suspend (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): Long {
        target.parentFile?.mkdirs()
        var offset = if (target.exists()) target.length() else 0L
        var total = UNKNOWN
        var hasRestarted = false
        while (total == UNKNOWN || offset < total) {
            coroutineContext.ensureActive()
            val request = Request.Builder()
                .url(url)
                .header("Range", "bytes=$offset-${offset + chunkBytes - 1}")
                .build()
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    206 -> {
                        total = totalOf(response) ?: throw IOException("Missing Content-Range")
                        offset = append(response, target, offset, total, onProgress)
                    }
                    // The server ignored Range and is sending the whole file.
                    200 -> {
                        target.delete()
                        val declared = response.body.contentLength()
                        offset = append(response, target, 0, declared, onProgress)
                        total = offset
                    }
                    // Nothing left to send: either the partial file is already complete, or it is stale.
                    416 -> {
                        if (totalOf(response) == offset && offset > 0) {
                            total = offset
                        } else if (offset > 0 && !hasRestarted) {
                            hasRestarted = true
                            target.delete()
                            offset = 0
                        } else {
                            throw HttpStatusException(416)
                        }
                    }
                    else -> throw HttpStatusException(response.code)
                }
            }
        }
        onProgress(offset, total)
        return total
    }

    private suspend fun append(
        response: Response,
        target: File,
        startOffset: Long,
        total: Long,
        onProgress: suspend (Long, Long) -> Unit,
    ): Long {
        var offset = startOffset
        var lastReportNanos = System.nanoTime()
        val buffer = ByteArray(64 * 1024)
        FileOutputStream(target, true).use { output ->
            val input = response.body.byteStream()
            while (true) {
                coroutineContext.ensureActive()
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                offset += read
                if (System.nanoTime() - lastReportNanos > PROGRESS_INTERVAL_NANOS) {
                    lastReportNanos = System.nanoTime()
                    onProgress(offset, total)
                }
            }
        }
        return offset
    }

    // Content-Range looks like "bytes 0-99/1234", or "bytes */1234" on a 416.
    private fun totalOf(response: Response): Long? =
        response.header("Content-Range")?.substringAfterLast('/')?.toLongOrNull()

    private companion object {
        const val UNKNOWN = -1L
        const val PROGRESS_INTERVAL_NANOS = 500_000_000L
    }
}
