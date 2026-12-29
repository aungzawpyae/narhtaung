package mm.za.narhtaung.ui.browse

import android.os.Bundle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mm.za.narhtaung.browse.VideoUrlDetector
import mm.za.narhtaung.data.TrackRepository
import mm.za.narhtaung.data.TrackStatus
import mm.za.narhtaung.extract.ResolveError
import mm.za.narhtaung.extract.ResolveException
import mm.za.narhtaung.extract.ResolvedAudio
import mm.za.narhtaung.playback.PlaybackController
import mm.za.narhtaung.playback.buildQueue

/** The "Video found" panel under the web page. */
sealed interface VideoPanel {
    data object Hidden : VideoPanel
    data object LookingUp : VideoPanel
    data class Found(val audio: ResolvedAudio, val isDownloadStarted: Boolean) : VideoPanel
    data class Failed(val error: ResolveError) : VideoPanel
}

class BrowseViewModel(
    private val trackRepository: TrackRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {
    private val notDownloading = setOf(TrackStatus.STREAM, TrackStatus.FAILED)

    private val _panel = MutableStateFlow<VideoPanel>(VideoPanel.Hidden)
    val panel: StateFlow<VideoPanel> = _panel.asStateFlow()

    /** WebView back/forward history, kept while the user is on another tab. */
    var webViewState: Bundle? = null

    private var currentVideoId: String? = null
    private var lookupJob: Job? = null

    /** Called on every navigation. Only the URL is inspected — never the page itself. */
    fun onPageChanged(url: String) {
        val videoId = VideoUrlDetector.videoId(url)
        if (videoId == currentVideoId) return
        currentVideoId = videoId
        lookUp()
    }

    fun retry() = lookUp()

    fun download(audio: ResolvedAudio) {
        viewModelScope.launch {
            trackRepository.startDownload(audio)
            if (currentVideoId == audio.id) _panel.value = VideoPanel.Found(audio, isDownloadStarted = true)
        }
    }

    /** Plays the video's audio over the network. It is kept in the library so it can be resumed later. */
    fun playNow(audio: ResolvedAudio, sourceTitle: String) {
        viewModelScope.launch {
            val track = trackRepository.addForStreaming(audio)
            // A track whose download has not finished yet is streamed for now.
            val playable = if (track.isPlayable) track else track.copy(status = TrackStatus.STREAM)
            playbackController.play(buildQueue(listOf(playable)), sourceTitle)
        }
    }

    private fun lookUp() {
        lookupJob?.cancel()
        val videoId = currentVideoId
        if (videoId == null) {
            _panel.value = VideoPanel.Hidden
            return
        }
        _panel.value = VideoPanel.LookingUp
        lookupJob = viewModelScope.launch {
            _panel.value = try {
                val audio = trackRepository.resolve(VideoUrlDetector.watchUrl(videoId))
                val status = trackRepository.find(audio.id)?.status
                VideoPanel.Found(audio, isDownloadStarted = status != null && status !in notDownloading)
            } catch (e: ResolveException) {
                VideoPanel.Failed(e.error)
            }
        }
    }
}
