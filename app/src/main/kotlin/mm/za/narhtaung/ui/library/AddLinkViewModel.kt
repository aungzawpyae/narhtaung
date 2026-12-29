package mm.za.narhtaung.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mm.za.narhtaung.browse.VideoUrlDetector
import mm.za.narhtaung.data.TrackRepository
import mm.za.narhtaung.extract.ResolveError
import mm.za.narhtaung.extract.ResolveException
import mm.za.narhtaung.extract.ResolvedAudio

sealed interface AddLinkState {
    data object Editing : AddLinkState
    data object InvalidLink : AddLinkState
    data object Resolving : AddLinkState
    data class Found(val audio: ResolvedAudio) : AddLinkState
    data class Failed(val error: ResolveError) : AddLinkState
    data object Added : AddLinkState
}

class AddLinkViewModel(private val trackRepository: TrackRepository) : ViewModel() {
    private val _state = MutableStateFlow<AddLinkState>(AddLinkState.Editing)
    val state: StateFlow<AddLinkState> = _state.asStateFlow()
    private var resolveJob: Job? = null

    fun reset() {
        resolveJob?.cancel()
        _state.value = AddLinkState.Editing
    }

    /** [text] may be a bare link or shared text that contains one. */
    fun resolve(text: String) {
        val url = VideoUrlDetector.firstVideoUrl(text)
        if (url == null) {
            _state.value = AddLinkState.InvalidLink
            return
        }
        resolveJob?.cancel()
        _state.value = AddLinkState.Resolving
        resolveJob = viewModelScope.launch {
            _state.value = try {
                AddLinkState.Found(trackRepository.resolve(url))
            } catch (e: ResolveException) {
                AddLinkState.Failed(e.error)
            }
        }
    }

    fun download(audio: ResolvedAudio) {
        viewModelScope.launch {
            trackRepository.startDownload(audio)
            _state.value = AddLinkState.Added
        }
    }
}
