package mm.za.narhtaung.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mm.za.narhtaung.R
import mm.za.narhtaung.ui.appContainer
import mm.za.narhtaung.ui.components.IconAction
import mm.za.narhtaung.ui.sizeText
import mm.za.narhtaung.ui.speedLabel
import mm.za.narhtaung.ui.trackCountText

private val skipBackOptions = listOf(5, 10, 15, 30)
private val skipForwardOptions = listOf(10, 15, 30, 60)
private val speedOptions = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val container = appContainer()
    val viewModel = viewModel { SettingsViewModel(container.settingsStore, container.trackRepository) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Row(Modifier.padding(start = 8.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(R.drawable.ic_back, stringResource(R.string.action_back), onBack)
            Text(
                stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp),
            )
        }

        Section(stringResource(R.string.settings_section_account)) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    stringResource(if (state.isSignedIn) R.string.settings_signed_in else R.string.settings_signed_out),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.isSignedIn) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                )
                if (state.isSignedIn) {
                    OutlinedButton(
                        onClick = viewModel::signOut,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    ) {
                        Text(stringResource(R.string.settings_sign_out), color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    Text(
                        stringResource(R.string.settings_sign_in_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Text(
            stringResource(R.string.settings_account_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        )

        Section(stringResource(R.string.settings_section_downloads)) {
            SettingRow(stringResource(R.string.settings_wifi_only)) {
                Switch(checked = settings.wifiOnly, onCheckedChange = viewModel::setWifiOnly)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            SettingRow(stringResource(R.string.settings_storage_used)) {
                ValueText(
                    stringResource(
                        R.string.dot_separated,
                        sizeText(state.storageBytes),
                        trackCountText(state.trackCount),
                    ),
                )
            }
        }

        Section(stringResource(R.string.settings_section_playback)) {
            ChoiceRow(
                label = stringResource(R.string.settings_skip_back),
                value = stringResource(R.string.settings_seconds, settings.skipBackSec),
                options = skipBackOptions.map { stringResource(R.string.settings_seconds, it) },
                onPick = { viewModel.setSkipBack(skipBackOptions[it]) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            ChoiceRow(
                label = stringResource(R.string.settings_skip_forward),
                value = stringResource(R.string.settings_seconds, settings.skipForwardSec),
                options = skipForwardOptions.map { stringResource(R.string.settings_seconds, it) },
                onPick = { viewModel.setSkipForward(skipForwardOptions[it]) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            ChoiceRow(
                label = stringResource(R.string.settings_default_speed),
                value = stringResource(R.string.player_speed_value, speedLabel(settings.playbackSpeed)),
                options = speedOptions.map { stringResource(R.string.player_speed_value, speedLabel(it)) },
                onPick = { viewModel.setDefaultSpeed(speedOptions[it]) },
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
    )
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer),
        content = content,
    )
}

@Composable
private fun SettingRow(label: String, modifier: Modifier = Modifier, value: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        value()
    }
}

@Composable
private fun ValueText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** A row whose value opens a dropdown of [options]; [onPick] receives the chosen index. */
@Composable
private fun ChoiceRow(label: String, value: String, options: List<String>, onPick: (Int) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    SettingRow(label, Modifier.clickable { isOpen = true }) {
        Box {
            ValueText(value)
            DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
                options.forEachIndexed { index, option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            isOpen = false
                            onPick(index)
                        },
                    )
                }
            }
        }
    }
}
