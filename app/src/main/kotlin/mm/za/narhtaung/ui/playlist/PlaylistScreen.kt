package mm.za.narhtaung.ui.playlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mm.za.narhtaung.R
import mm.za.narhtaung.data.Playlist
import mm.za.narhtaung.data.Track
import mm.za.narhtaung.ui.appContainer
import mm.za.narhtaung.ui.components.AddToPlaylistSheet
import mm.za.narhtaung.ui.components.IconAction
import mm.za.narhtaung.ui.components.IconTile
import mm.za.narhtaung.ui.components.MediaRow
import mm.za.narhtaung.ui.components.MenuAction
import mm.za.narhtaung.ui.components.OverflowMenu
import mm.za.narhtaung.ui.components.PlaylistCover
import mm.za.narhtaung.ui.components.PlaylistNameDialog
import mm.za.narhtaung.ui.components.SheetScaffold
import mm.za.narhtaung.ui.components.TrackArtwork
import mm.za.narhtaung.ui.durationText
import mm.za.narhtaung.ui.theme.PlaylistGlow
import mm.za.narhtaung.ui.trackCountText
import mm.za.narhtaung.ui.trackSubtitle

@Composable
fun PlaylistScreen(playlistId: Long, onBack: () -> Unit) {
    val container = appContainer()
    val viewModel = viewModel(key = "playlist-$playlistId") {
        PlaylistViewModel(
            playlistId,
            container.trackRepository,
            container.playlistRepository,
            container.playbackController,
        )
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val title = when (playlistId) {
        Playlist.ALL_DOWNLOADS_ID -> stringResource(R.string.playlist_all_downloads)
        Playlist.FAVOURITES_ID -> stringResource(R.string.playlist_favourites)
        else -> state.playlist?.name.orEmpty()
    }

    var isRenaming by remember { mutableStateOf(false) }
    var isAddingTracks by remember { mutableStateOf(false) }
    var trackForOtherPlaylist by remember { mutableStateOf<Track?>(null) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(PlaylistGlow, MaterialTheme.colorScheme.background)))
                    .padding(bottom = 12.dp),
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp)) {
                    IconAction(R.drawable.ic_back, stringResource(R.string.action_back), onBack)
                    Spacer(Modifier.weight(1f))
                    if (viewModel.isEditable) {
                        OverflowMenu(
                            listOf(
                                MenuAction(stringResource(R.string.playlist_rename)) { isRenaming = true },
                                MenuAction(stringResource(R.string.playlist_delete)) {
                                    viewModel.delete()
                                    onBack()
                                },
                            ),
                        )
                    }
                }
                Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.Bottom) {
                    when (playlistId) {
                        Playlist.ALL_DOWNLOADS_ID ->
                            IconTile(R.drawable.ic_download, isAccent = true, modifier = Modifier.size(120.dp))
                        Playlist.FAVOURITES_ID ->
                            IconTile(R.drawable.ic_heart, isAccent = false, modifier = Modifier.size(120.dp))
                        else -> PlaylistCover(state.tracks, Modifier.size(120.dp), cornerRadius = 12.dp)
                    }
                    Column(Modifier.padding(start = 16.dp)) {
                        Text(
                            stringResource(R.string.playlist_label).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            stringResource(
                                R.string.dot_separated,
                                trackCountText(state.tracks.size),
                                durationText(state.totalDurationMs),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (state.isAllOffline) Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                stringResource(R.string.playlist_all_offline),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { viewModel.play(title) },
                        enabled = state.tracks.isNotEmpty(),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(painterResource(R.drawable.ic_play), contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_play), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { viewModel.play(title, isShuffled = true) },
                        enabled = state.tracks.isNotEmpty(),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_shuffle),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.playlist_shuffle),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
        if (state.tracks.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.playlist_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
        }
        itemsIndexed(state.tracks, key = { _, track -> track.id }) { index, track ->
            val isCurrent = track.id == state.currentTrackId
            MediaRow(
                title = track.title,
                subtitle = trackSubtitle(track),
                onClick = { viewModel.play(title, track.id) },
                isCurrent = isCurrent,
                leading = { TrackNumber(index + 1, isCurrent) },
                trailing = {
                    OverflowMenu(
                        trackActions(
                            isEditable = viewModel.isEditable,
                            index = index,
                            lastIndex = state.tracks.lastIndex,
                            onMove = { to -> viewModel.moveTrack(index, to) },
                            onRemove = { viewModel.removeTrack(track.id) },
                            onAddToOther = { trackForOtherPlaylist = track },
                            onDeleteDownload = { viewModel.deleteDownload(track.id) },
                            isDownloaded = track.isDownloaded,
                        ),
                    )
                },
            )
        }
        if (viewModel.isEditable) {
            item {
                TextButton(onClick = { isAddingTracks = true }, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        stringResource(R.string.playlist_add_tracks),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    if (isRenaming) {
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_rename),
            confirmLabel = stringResource(R.string.playlist_save),
            initialName = title,
            onConfirm = {
                isRenaming = false
                viewModel.rename(it)
            },
            onDismiss = { isRenaming = false },
        )
    }
    if (isAddingTracks) {
        SheetScaffold(stringResource(R.string.playlist_add_tracks), onDismiss = { isAddingTracks = false }) {
            if (state.addableTracks.isEmpty()) {
                Text(
                    stringResource(R.string.playlist_add_tracks_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
            // Tapping a row adds it; the row then leaves the list because it is no longer addable.
            LazyColumn {
                items(state.addableTracks, key = { it.id }) { track ->
                    MediaRow(
                        title = track.title,
                        subtitle = trackSubtitle(track),
                        onClick = { viewModel.addTrack(track.id) },
                        leading = { TrackArtwork(track, Modifier.size(44.dp)) },
                        trailing = {
                            Icon(
                                painterResource(R.drawable.ic_add),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                    )
                }
            }
        }
    }
    trackForOtherPlaylist?.let { track ->
        AddToPlaylistSheet(
            playlists = state.otherPlaylists,
            onPick = {
                trackForOtherPlaylist = null
                viewModel.addToPlaylist(it, track.id)
            },
            onCreate = {
                trackForOtherPlaylist = null
                viewModel.addToNewPlaylist(it, track.id)
            },
            onDismiss = { trackForOtherPlaylist = null },
        )
    }
}

@Composable
private fun TrackNumber(number: Int, isCurrent: Boolean) {
    Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
        if (isCurrent) {
            Icon(
                painterResource(R.drawable.ic_waveform),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        } else {
            Text(
                number.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun trackActions(
    isEditable: Boolean,
    index: Int,
    lastIndex: Int,
    onMove: (to: Int) -> Unit,
    onRemove: () -> Unit,
    onAddToOther: () -> Unit,
    onDeleteDownload: () -> Unit,
    isDownloaded: Boolean,
): List<MenuAction> = buildList {
    if (isEditable) {
        if (index > 0) add(MenuAction(stringResource(R.string.track_move_up)) { onMove(index - 1) })
        if (index < lastIndex) add(MenuAction(stringResource(R.string.track_move_down)) { onMove(index + 1) })
        add(MenuAction(stringResource(R.string.track_remove_from_playlist), onRemove))
    }
    add(
        MenuAction(
            stringResource(if (isEditable) R.string.track_add_to_another_playlist else R.string.track_add_to_playlist),
            onAddToOther,
        ),
    )
    add(
        MenuAction(
            stringResource(if (isDownloaded) R.string.track_delete_download else R.string.track_remove_from_library),
            onDeleteDownload,
        ),
    )
}
