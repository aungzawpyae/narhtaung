package mm.za.narhtaung.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mm.za.narhtaung.R
import mm.za.narhtaung.extract.ResolvedAudio
import mm.za.narhtaung.ui.appContainer
import mm.za.narhtaung.ui.clockText
import mm.za.narhtaung.ui.resolveErrorText
import mm.za.narhtaung.ui.sizeText

/** Paste a link (or receive one from Share) → look it up → download. */
@Composable
fun AddLinkDialog(onDismiss: () -> Unit, sharedText: String? = null) {
    val container = appContainer()
    val viewModel = viewModel { AddLinkViewModel(container.trackRepository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var link by remember(sharedText) { mutableStateOf(sharedText.orEmpty()) }

    LaunchedEffect(sharedText) {
        viewModel.reset()
        if (sharedText != null) viewModel.resolve(sharedText)
    }

    val found = (state as? AddLinkState.Found)?.audio
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_link_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = link,
                    onValueChange = {
                        link = it
                        viewModel.reset()
                    },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.add_link_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                when (val current = state) {
                    AddLinkState.Editing -> Unit
                    AddLinkState.InvalidLink -> Message(stringResource(R.string.add_link_invalid), isError = true)
                    AddLinkState.Resolving -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    is AddLinkState.Found -> FoundAudio(current.audio)
                    is AddLinkState.Failed -> Message(resolveErrorText(current.error), isError = true)
                    AddLinkState.Added -> Message(stringResource(R.string.add_link_added), isError = false)
                }
            }
        },
        confirmButton = {
            when {
                found != null -> TextButton(onClick = { viewModel.download(found) }) {
                    Text(stringResource(R.string.browse_download_audio))
                }
                state == AddLinkState.Added -> TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.add_link_close))
                }
                else -> TextButton(
                    onClick = { viewModel.resolve(link) },
                    enabled = link.isNotBlank() && state != AddLinkState.Resolving,
                ) { Text(stringResource(R.string.add_link_find)) }
            }
        },
        dismissButton = {
            if (state != AddLinkState.Added) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            }
        },
    )
}

@Composable
private fun Message(text: String, isError: Boolean) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun FoundAudio(audio: ResolvedAudio) {
    Column {
        Text(audio.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        Text(
            videoDetails(audio),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** "Channel · 1:03:27 · about 58 MB". */
@Composable
fun videoDetails(audio: ResolvedAudio): String = if (audio.sizeBytes > 0) {
    stringResource(
        R.string.browse_video_details,
        audio.channel,
        clockText(audio.durationMs),
        sizeText(audio.sizeBytes),
    )
} else {
    stringResource(R.string.browse_video_details_no_size, audio.channel, clockText(audio.durationMs))
}
