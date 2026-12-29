package mm.za.narhtaung.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mm.za.narhtaung.browse.WebSession
import mm.za.narhtaung.data.Settings
import mm.za.narhtaung.data.SettingsStore
import mm.za.narhtaung.data.TrackRepository

data class SettingsUiState(
    val settings: Settings = Settings(),
    val isSignedIn: Boolean = false,
    val trackCount: Int = 0,
    val storageBytes: Long = 0,
)

class SettingsViewModel(
    private val settingsStore: SettingsStore,
    trackRepository: TrackRepository,
) : ViewModel() {
    private val isSignedIn = MutableStateFlow(WebSession.isSignedIn())

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsStore.settings,
        isSignedIn,
        trackRepository.readyTracks,
    ) { settings, isSignedIn, tracks ->
        SettingsUiState(settings, isSignedIn, tracks.size, tracks.sumOf { it.sizeBytes })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun signOut() {
        WebSession.signOut()
        isSignedIn.value = false
    }

    fun setWifiOnly(isWifiOnly: Boolean) {
        viewModelScope.launch { settingsStore.setWifiOnly(isWifiOnly) }
    }

    fun setSkipBack(seconds: Int) {
        viewModelScope.launch { settingsStore.setSkipSeconds(seconds, uiState.value.settings.skipForwardSec) }
    }

    fun setSkipForward(seconds: Int) {
        viewModelScope.launch { settingsStore.setSkipSeconds(uiState.value.settings.skipBackSec, seconds) }
    }

    fun setDefaultSpeed(speed: Float) {
        viewModelScope.launch { settingsStore.setPlaybackSpeed(speed) }
    }
}
