package mm.za.narhtaung.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mm.za.narhtaung.R
import mm.za.narhtaung.data.PlaylistWithTracks
import mm.za.narhtaung.ui.trackCountText

/** Asks for a playlist name; used for both New playlist and Rename. */
@Composable
fun PlaylistNameDialog(
    title: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    initialName: String = "",
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.playlist_name_hint)) },
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name.trim()) }, enabled = name.isNotBlank()) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetScaffold(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            content()
        }
    }
}

/** Bottom sheet listing the user's playlists, with a New playlist row on top. */
@Composable
fun AddToPlaylistSheet(
    playlists: List<PlaylistWithTracks>,
    onPick: (playlistId: Long) -> Unit,
    onCreate: (name: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var isNaming by remember { mutableStateOf(false) }
    SheetScaffold(stringResource(R.string.track_add_to_playlist), onDismiss) {
        LazyColumn {
            item {
                MediaRow(
                    title = stringResource(R.string.playlist_new),
                    subtitle = if (playlists.isEmpty()) stringResource(R.string.add_to_playlist_empty) else "",
                    onClick = { isNaming = true },
                    leading = { IconTile(R.drawable.ic_add, isAccent = false, modifier = Modifier.size(44.dp)) },
                )
            }
            items(playlists, key = { it.playlist.id }) { item ->
                MediaRow(
                    title = item.playlist.name,
                    subtitle = trackCountText(item.tracks.size),
                    onClick = { onPick(item.playlist.id) },
                    leading = { PlaylistCover(item.tracks, Modifier.size(44.dp)) },
                )
            }
        }
    }
    if (isNaming) {
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_new),
            confirmLabel = stringResource(R.string.playlist_create),
            onConfirm = {
                isNaming = false
                onCreate(it)
            },
            onDismiss = { isNaming = false },
        )
    }
}
