package mm.za.narhtaung.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mm.za.narhtaung.NarHtaungApp
import mm.za.narhtaung.R
import mm.za.narhtaung.data.Track
import mm.za.narhtaung.data.TrackStatus
import mm.za.narhtaung.extract.ResolveError
import mm.za.narhtaung.extract.ResolveException
import okhttp3.Request
import java.io.File
import java.io.IOException

/** Downloads one track's audio. Network failures are retried by WorkManager and resume from the partial file. */
class DownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val container get() = (applicationContext as NarHtaungApp).container

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val trackId = inputData.getString(KEY_TRACK_ID) ?: return@withContext Result.failure()
        val trackDao = container.database.trackDao()
        val files = container.audioFiles
        val track = trackDao.find(trackId) ?: return@withContext Result.failure()

        showForegroundNotification(track)
        trackDao.updateStatus(trackId, TrackStatus.DOWNLOADING, null)
        try {
            // Stream URLs expire, so every attempt resolves a fresh one.
            val resolved = container.extractor.resolve(track.sourceUrl)
            val partial = files.partial(trackId)
            val totalBytes = container.audioDownloader.download(resolved.audioUrl, partial) { downloaded, total ->
                trackDao.updateProgress(trackId, downloaded, total.coerceAtLeast(downloaded))
            }
            if (!partial.renameTo(files.audio(trackId))) throw IOException("Could not move the finished file")
            val thumbName = resolved.thumbnailUrl
                ?.takeIf { saveThumbnail(it, files.thumb(trackId)) }
                ?.let { files.thumbName(trackId) }
            trackDao.markReady(trackId, files.audioName(trackId), thumbName, totalBytes)
            Result.success()
        } catch (e: ResolveException) {
            if (e.error == ResolveError.NETWORK) retryOrFail(trackId, e.error) else fail(trackId, e.error)
        } catch (e: IOException) {
            retryOrFail(trackId, ResolveError.NETWORK)
        }
    }

    private suspend fun retryOrFail(trackId: String, error: ResolveError): Result {
        if (runAttemptCount >= MAX_ATTEMPTS) return fail(trackId, error)
        container.database.trackDao().updateStatus(trackId, TrackStatus.QUEUED, null)
        return Result.retry()
    }

    private suspend fun fail(trackId: String, error: ResolveError): Result {
        container.database.trackDao().updateStatus(trackId, TrackStatus.FAILED, error.name)
        return Result.failure()
    }

    /** The audio is what matters; a missing thumbnail only means a placeholder cover. */
    private fun saveThumbnail(url: String, target: File): Boolean = try {
        target.parentFile?.mkdirs()
        container.httpClient.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) return false
            target.outputStream().use { response.body.byteStream().copyTo(it) }
        }
        true
    } catch (e: IOException) {
        target.delete()
        false
    }

    private suspend fun showForegroundNotification(track: Track) {
        try {
            setForeground(foregroundInfo(track.title))
        } catch (e: IllegalStateException) {
            // Android 12+ refuses a foreground start while the app is in the background (for example
            // on a retry). The download still runs as ordinary background work.
        }
    }

    private fun foregroundInfo(title: String): ForegroundInfo {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                applicationContext.getString(R.string.downloads_channel),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
        val notification: Notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_download)
            .setContentTitle(applicationContext.getString(R.string.downloads_notification_title))
            .setContentText(title)
            .setOngoing(true)
            .setProgress(0, 0, true)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(id.hashCode(), notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(id.hashCode(), notification)
        }
    }

    companion object {
        const val KEY_TRACK_ID = "trackId"
        private const val CHANNEL_ID = "downloads"
        private const val MAX_ATTEMPTS = 8
    }
}
