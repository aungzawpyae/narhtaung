package mm.za.narhtaung.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class Settings(
    val wifiOnly: Boolean = false,
    val playbackSpeed: Float = 1f,
    val skipBackSec: Int = 15,
    val skipForwardSec: Int = 30,
)

private val Context.settingsDataStore by preferencesDataStore("settings")

class SettingsStore(private val context: Context) {
    val settings: Flow<Settings> = context.settingsDataStore.data.map { prefs ->
        val defaults = Settings()
        Settings(
            wifiOnly = prefs[WIFI_ONLY] ?: defaults.wifiOnly,
            playbackSpeed = prefs[PLAYBACK_SPEED] ?: defaults.playbackSpeed,
            skipBackSec = prefs[SKIP_BACK_SEC] ?: defaults.skipBackSec,
            skipForwardSec = prefs[SKIP_FORWARD_SEC] ?: defaults.skipForwardSec,
        )
    }

    suspend fun setWifiOnly(isWifiOnly: Boolean) {
        context.settingsDataStore.edit { it[WIFI_ONLY] = isWifiOnly }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.settingsDataStore.edit { it[PLAYBACK_SPEED] = speed }
    }

    suspend fun setSkipSeconds(backSec: Int, forwardSec: Int) {
        context.settingsDataStore.edit {
            it[SKIP_BACK_SEC] = backSec
            it[SKIP_FORWARD_SEC] = forwardSec
        }
    }

    private companion object {
        val WIFI_ONLY = booleanPreferencesKey("wifiOnly")
        val PLAYBACK_SPEED = floatPreferencesKey("playbackSpeed")
        val SKIP_BACK_SEC = intPreferencesKey("skipBackSec")
        val SKIP_FORWARD_SEC = intPreferencesKey("skipForwardSec")
    }
}
