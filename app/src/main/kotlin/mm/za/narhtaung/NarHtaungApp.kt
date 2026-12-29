package mm.za.narhtaung

import android.app.Application
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import mm.za.narhtaung.data.AudioFiles
import mm.za.narhtaung.data.NarHtaungDatabase
import mm.za.narhtaung.data.PlaylistRepository
import mm.za.narhtaung.data.Settings
import mm.za.narhtaung.data.SettingsStore
import mm.za.narhtaung.data.TrackRepository
import mm.za.narhtaung.download.AudioDownloader
import mm.za.narhtaung.download.ThumbnailStore
import mm.za.narhtaung.download.WorkManagerDownloadScheduler
import mm.za.narhtaung.extract.Extractor
import mm.za.narhtaung.extract.NewPipeExtractorImpl
import mm.za.narhtaung.playback.PlaybackController
import okhttp3.OkHttpClient

class NarHtaungApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Manual dependency injection: the app is small enough that one hand-wired graph is clearer than Hilt. */
class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val httpClient = OkHttpClient()
    val database = NarHtaungDatabase.create(context)
    val audioFiles = AudioFiles(context)
    val settingsStore = SettingsStore(context)
    val settings: StateFlow<Settings> = settingsStore.settings.stateIn(appScope, SharingStarted.Eagerly, Settings())
    val extractor: Extractor = NewPipeExtractorImpl(httpClient)
    val audioDownloader = AudioDownloader(httpClient)
    val thumbnailStore = ThumbnailStore(httpClient, audioFiles)

    val trackRepository = TrackRepository(
        trackDao = database.trackDao(),
        extractor = extractor,
        downloadScheduler = WorkManagerDownloadScheduler(context),
        settingsStore = settingsStore,
        thumbnailStore = thumbnailStore,
        files = audioFiles,
    )
    val playlistRepository = PlaylistRepository(database.playlistDao(), database.trackDao())
    val playbackController = PlaybackController(context, appScope, audioFiles, settings)
}
