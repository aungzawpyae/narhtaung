package mm.za.narhtaung.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import mm.za.narhtaung.download.DownloadScheduler
import mm.za.narhtaung.download.ThumbnailStore
import mm.za.narhtaung.extract.Extractor
import mm.za.narhtaung.extract.ResolveError
import mm.za.narhtaung.extract.ResolveException
import mm.za.narhtaung.extract.ResolvedAudio

class TrackRepository(
    private val trackDao: TrackDao,
    private val extractor: Extractor,
    private val downloadScheduler: DownloadScheduler,
    private val settingsStore: SettingsStore,
    private val thumbnailStore: ThumbnailStore,
    val files: AudioFiles,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val streamUrls = StreamUrlCache(now = now)

    /** Downloaded tracks only. */
    val readyTracks: Flow<List<Track>> = trackDao.observeReady()

    /** Every track, downloaded or not — all of them can be played. */
    val libraryTracks: Flow<List<Track>> = trackDao.observeLibrary()
    val downloadingTracks: Flow<List<Track>> = trackDao.observeDownloading()

    fun observe(trackId: String): Flow<Track?> = trackDao.observe(trackId)

    suspend fun find(trackId: String): Track? = trackDao.find(trackId)

    /** Looks a video up without saving anything. Throws [mm.za.narhtaung.extract.ResolveException]. */
    suspend fun resolve(url: String): ResolvedAudio = extractor.resolve(url)

    /** Saves the track and starts its download. Returns false if it is already downloaded or on its way. */
    suspend fun startDownload(resolved: ResolvedAudio): Boolean {
        val existing = trackDao.find(resolved.id)
        if (existing != null && existing.status !in setOf(TrackStatus.STREAM, TrackStatus.FAILED)) return false
        if (existing == null) trackDao.insert(resolved.toTrack(TrackStatus.QUEUED))
        enqueue(resolved.id)
        return true
    }

    /** Starts (or restarts) the download of a track that is already in the library. */
    suspend fun queueDownload(trackId: String) = enqueue(trackId)

    /**
     * Keeps the track in the library for playing over the network, without downloading it.
     * A track that is already there is left as it is. Returns the library's row.
     */
    suspend fun addForStreaming(resolved: ResolvedAudio): Track {
        streamUrls.put(resolved.id, resolved.audioUrl)
        trackDao.insert(resolved.toTrack(TrackStatus.STREAM))
        return checkNotNull(trackDao.find(resolved.id))
    }

    /** Fetches the cover picture of a track that has none yet. Safe to call for any track. */
    suspend fun saveThumbnail(resolved: ResolvedAudio) {
        val url = resolved.thumbnailUrl ?: return
        if (trackDao.find(resolved.id)?.thumbName != null) return
        thumbnailStore.save(resolved.id, url)?.let { trackDao.updateThumbnail(resolved.id, it) }
    }

    /**
     * The current stream URL of a track. Stream links expire, so this looks a fresh one up when the
     * remembered one is too old. Throws [mm.za.narhtaung.extract.ResolveException].
     */
    suspend fun streamUrl(trackId: String): String {
        streamUrls.get(trackId)?.let { return it }
        val track = trackDao.find(trackId) ?: throw ResolveException(ResolveError.UNAVAILABLE)
        return extractor.resolve(track.sourceUrl).audioUrl.also { streamUrls.put(trackId, it) }
    }

    /** Call when the source rejected a stream URL, so that the next [streamUrl] looks a new one up. */
    fun forgetStreamUrl(trackId: String) = streamUrls.remove(trackId)

    private fun ResolvedAudio.toTrack(status: TrackStatus) = Track(
        id = id,
        title = title,
        channel = channel,
        durationMs = durationMs,
        sourceUrl = sourceUrl,
        sizeBytes = sizeBytes,
        status = status,
        addedAt = now(),
        membersOnly = membersOnly,
    )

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
