package mm.za.narhtaung.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import mm.za.narhtaung.download.DownloadScheduler
import mm.za.narhtaung.extract.Extractor
import mm.za.narhtaung.extract.ResolvedAudio

class TrackRepository(
    private val trackDao: TrackDao,
    private val extractor: Extractor,
    private val downloadScheduler: DownloadScheduler,
    private val settingsStore: SettingsStore,
    val files: AudioFiles,
    private val now: () -> Long = System::currentTimeMillis,
) {
    val readyTracks: Flow<List<Track>> = trackDao.observeReady()
    val downloadingTracks: Flow<List<Track>> = trackDao.observeDownloading()

    fun observe(trackId: String): Flow<Track?> = trackDao.observe(trackId)

    suspend fun find(trackId: String): Track? = trackDao.find(trackId)

    /** Looks a video up without saving anything. Throws [mm.za.narhtaung.extract.ResolveException]. */
    suspend fun resolve(url: String): ResolvedAudio = extractor.resolve(url)

    /** Saves the track as QUEUED and starts its download. Returns false if it is already in the library. */
    suspend fun startDownload(resolved: ResolvedAudio): Boolean {
        val existing = trackDao.find(resolved.id)
        if (existing != null && existing.status != TrackStatus.FAILED) return false
        if (existing == null) {
            trackDao.insert(
                Track(
                    id = resolved.id,
                    title = resolved.title,
                    channel = resolved.channel,
                    durationMs = resolved.durationMs,
                    sourceUrl = resolved.sourceUrl,
                    sizeBytes = resolved.sizeBytes,
                    addedAt = now(),
                    membersOnly = resolved.membersOnly,
                ),
            )
        }
        enqueue(resolved.id)
        return true
    }

    suspend fun retryDownload(trackId: String) = enqueue(trackId)

    private suspend fun enqueue(trackId: String) {
        trackDao.updateStatus(trackId, TrackStatus.QUEUED, null)
        downloadScheduler.enqueue(trackId, isWifiOnly = settingsStore.settings.first().wifiOnly)
    }

    /** Cancels a running download if there is one, then removes the files and the row. */
    suspend fun delete(trackId: String) {
        downloadScheduler.cancel(trackId)
        trackDao.delete(trackId)
        files.deleteAll(trackId)
    }

    suspend fun toggleFavourite(trackId: String) = trackDao.toggleFavourite(trackId)

    suspend fun savePosition(trackId: String, positionMs: Long) =
        trackDao.updatePosition(trackId, positionMs, now())

    suspend fun markFinished(trackId: String) = trackDao.markFinished(trackId, now())

    suspend fun countPlay(trackId: String) = trackDao.incrementPlayCount(trackId)
}
