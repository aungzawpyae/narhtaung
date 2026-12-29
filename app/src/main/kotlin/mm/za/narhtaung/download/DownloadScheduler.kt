package mm.za.narhtaung.download

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

interface DownloadScheduler {
    fun enqueue(trackId: String, isWifiOnly: Boolean)
    fun cancel(trackId: String)
}

class WorkManagerDownloadScheduler(private val context: Context) : DownloadScheduler {
    override fun enqueue(trackId: String, isWifiOnly: Boolean) {
        val networkType = if (isWifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(workDataOf(DownloadWorker.KEY_TRACK_ID to trackId))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(networkType).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(workName(trackId), ExistingWorkPolicy.REPLACE, request)
    }

    override fun cancel(trackId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(trackId))
    }

    private fun workName(trackId: String) = "download-$trackId"
}
