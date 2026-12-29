package mm.za.narhtaung.ui.library

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mm.za.narhtaung.R
import mm.za.narhtaung.data.Playlist
import mm.za.narhtaung.data.PlaylistWithTracks
import mm.za.narhtaung.data.Track
import mm.za.narhtaung.data.TrackStatus
import mm.za.narhtaung.extract.ResolveError
import mm.za.narhtaung.ui.appContainer
import mm.za.narhtaung.ui.components.AddToPlaylistSheet
import mm.za.narhtaung.ui.components.AzChip
import mm.za.narhtaung.ui.components.IconAction
import mm.za.narhtaung.ui.components.IconTile
import mm.za.narhtaung.ui.components.MediaRow
import mm.za.narhtaung.ui.components.MenuAction
import mm.za.narhtaung.ui.components.OverflowMenu
import mm.za.narhtaung.ui.components.PlaylistCover
import mm.za.narhtaung.ui.components.PlaylistNameDialog
import mm.za.narhtaung.ui.components.TrackArtwork
import mm.za.narhtaung.ui.durationText
import mm.za.narhtaung.ui.resolveErrorText
import mm.za.narhtaung.ui.sizeText
import mm.za.narhtaung.ui.trackCountText
import mm.za.narhtaung.ui.trackSubtitle

@Composable
fun LibraryScreen(onOpenPlaylist: (Long) -> Unit) {
    val container = appContainer()
    val viewModel = viewModel {
        LibraryViewModel(container.trackRepository, container.playlistRepository, container.playbackController)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var isAddMenuOpen by remember { mutableStateOf(false) }
    var isCreatingPlaylist by remember { mutableStateOf(false) }
    var isAddingLink by remember { mutableStateOf(false) }
    var playlistToRename by remember { mutableStateOf<Playlist?>(null) }
    var trackToAdd by remember { mutableStateOf<Track?>(null) }
    val allDownloadsTitle = stringResource(R.string.playlist_all_downloads)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 20.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.library_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Box {
                    IconAction(R.drawable.ic_add, stringResource(R.string.library_add), { isAddMenuOpen = true })
                    DropdownMenu(expanded = isAddMenuOpen, onDismissRequest = { isAddMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.playlist_new)) },
                            onClick = {
                                isAddMenuOpen = false
                                isCreatingPlaylist = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.library_paste_link)) },
                            onClick = {
                                isAddMenuOpen = false
                                isAddingLink = true
                            },
                        )
                    }
                }
            }
        }
        item {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LibraryTab.entries.forEach { tab ->
                    AzChip(tabLabel(tab, state.downloading.size), state.tab == tab, { viewModel.selectTab(tab) })
                }
            }
        }
        item {
            Text(
                stringResource(
                    R.string.library_summary,
                    trackCountText(state.downloadedCount),
                    sizeText(state.downloadedBytes),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
        when (state.tab) {
            LibraryTab.PLAYLISTS -> playlistRows(
                state = state,
                onOpenPlaylist = onOpenPlaylist,
                onRename = { playlistToRename = it },
                onDelete = { viewModel.deletePlaylist(it.id) },
                onCreate = { isCreatingPlaylist = true },
            )
            LibraryTab.TRACKS -> trackRows(
                state = state,
                onPlay = { viewModel.play(it.id, allDownloadsTitle) },
                onAddToPlaylist = { trackToAdd = it },
                onDownload = { viewModel.download(it.id) },
                onDelete = { viewModel.deleteTrack(it.id) },
            )
            LibraryTab.DOWNLOADING -> downloadRows(
                downloads = state.downloading,
                onRetry = { viewModel.download(it.id) },
                onCancel = { viewModel.deleteTrack(it.id) },
            )
        }
    }

    if (isCreatingPlaylist) {
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_new),
            confirmLabel = stringResource(R.string.playlist_create),
            onConfirm = {
                isCreatingPlaylist = false
                viewModel.createPlaylist(it)
            },
            onDismiss = { isCreatingPlaylist = false },
        )
    }
    playlistToRename?.let { playlist ->
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_rename),
            confirmLabel = stringResource(R.string.playlist_save),
            initialName = playlist.name,
            onConfirm = {
                playlistToRename = null
                viewModel.renamePlaylist(playlist.id, it)
            },
            onDismiss = { playlistToRename = null },
        )
    }
    trackToAdd?.let { track ->
        AddToPlaylistSheet(
            playlists = state.playlists,
            onPick = {
                trackToAdd = null
                viewModel.addToPlaylist(it, track.id)
            },
            onCreate = {
                trackToAdd = null
                viewModel.addToNewPlaylist(it, track.id)
            },
            onDismiss = { trackToAdd = null },
        )
    }
    if (isAddingLink) AddLinkDialog(onDismiss = { isAddingLink = false })
}

@Composable
private fun tabLabel(tab: LibraryTab, downloadingCount: Int): String = when (tab) {
    LibraryTab.PLAYLISTS -> stringResource(R.string.library_tab_playlists)
    LibraryTab.TRACKS -> stringResource(R.string.library_tab_tracks)
    LibraryTab.DOWNLOADING ->
        if (downloadingCount > 0) {
            stringResource(R.string.library_tab_downloading_count, downloadingCount)
        } else {
            stringResource(R.string.library_tab_downloading)
        }
}

private fun LazyListScope.playlistRows(
    state: LibraryUiState,
    onOpenPlaylist: (Long) -> Unit,
    onRename: (Playlist) -> Unit,
    onDelete: (Playlist) -> Unit,
    onCreate: () -> Unit,
) {
    item {
        MediaRow(
            title = stringResource(R.string.playlist_all_downloads),
            subtitle = stringResource(R.string.playlist_auto_summary, trackCountText(state.downloadedCount)),
            onClick = { onOpenPlaylist(Playlist.ALL_DOWNLOADS_ID) },
            leading = { IconTile(R.drawable.ic_download, isAccent = true, modifier = Modifier.size(60.dp)) },
        )
    }
    item {
        MediaRow(
            title = stringResource(R.string.playlist_favourites),
            subtitle = stringResource(R.string.playlist_auto_summary, trackCountText(state.favouriteCount)),
            onClick = { onOpenPlaylist(Playlist.FAVOURITES_ID) },
            leading = { IconTile(R.drawable.ic_heart, isAccent = false, modifier = Modifier.size(60.dp)) },
        )
    }
    items(state.playlists, key = { it.playlist.id }) { item ->
        PlaylistRow(
            item = item,
            isPlaying = state.currentTrackId != null && item.tracks.any { it.id == state.currentTrackId },
            onOpen = { onOpenPlaylist(item.playlist.id) },
            onRename = { onRename(item.playlist) },
            onDelete = { onDelete(item.playlist) },
        )
    }
    item {
        MediaRow(
            title = stringResource(R.string.playlist_new),
            subtitle = "",
            onClick = onCreate,
            leading = {
                Box(
                    Modifier
                        .size(60.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }
}

@Composable
private fun PlaylistRow(
    item: PlaylistWithTracks,
    isPlaying: Boolean,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    Box {
        MediaRow(
            title = item.playlist.name,
            subtitle = stringResource(
                R.string.playlist_summary,
                trackCountText(item.tracks.size),
                durationText(item.totalDurationMs),
            ),
            onClick = onOpen,
            onLongClick = { isMenuOpen = true },
            isCurrent = isPlaying,
            leading = { PlaylistCover(item.tracks, Modifier.size(60.dp)) },
            trailing = {
                if (isPlaying) {
                    Icon(
                        painterResource(R.drawable.ic_waveform),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            },
        )
        DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.playlist_rename)) },
                onClick = {
                    isMenuOpen = false
                    onRename()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.playlist_delete)) },
                onClick = {
                    isMenuOpen = false
                    onDelete()
                },
            )
        }
    }
}

private fun LazyListScope.trackRows(
    state: LibraryUiState,
    onPlay: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onDelete: (Track) -> Unit,
) {
    if (state.tracks.isEmpty()) {
        item { EmptyMessage(stringResource(R.string.library_tracks_empty)) }
    }
    items(state.tracks, key = { it.id }) { track ->
        MediaRow(
            title = track.title,
            subtitle = trackSubtitle(track),
            onClick = { onPlay(track) },
            isCurrent = track.id == state.currentTrackId,
            leading = { TrackArtwork(track, Modifier.size(44.dp)) },
            trailing = {
                OverflowMenu(
                    buildList {
                        if (!track.isDownloaded) {
                            add(MenuAction(stringResource(R.string.track_download)) { onDownload(track) })
                        }
                        add(MenuAction(stringResource(R.string.track_add_to_playlist)) { onAddToPlaylist(track) })
                        add(
                            MenuAction(
                                stringResource(
                                    if (track.isDownloaded) {
                                        R.string.track_delete_download
                                    } else {
                                        R.string.track_remove_from_library
                                    },
                                ),
                            ) { onDelete(track) },
                        )
                    },
                )
            },
        )
    }
}

private fun LazyListScope.downloadRows(
    downloads: List<Track>,
    onRetry: (Track) -> Unit,
    onCancel: (Track) -> Unit,
) {
    if (downloads.isEmpty()) {
        item { EmptyMessage(stringResource(R.string.library_downloading_empty)) }
    }
    items(downloads, key = { it.id }) { track ->
        Column {
            MediaRow(
                title = track.title,
                subtitle = downloadStatus(track),
                onClick = {},
                leading = { TrackArtwork(track, Modifier.size(44.dp)) },
                trailing = {
                    if (track.status == TrackStatus.FAILED) {
                        IconAction(R.drawable.ic_forward, stringResource(R.string.action_retry), { onRetry(track) })
                    }
                    IconAction(R.drawable.ic_close, stringResource(R.string.download_cancel), { onCancel(track) })
                },
            )
            if (track.status == TrackStatus.DOWNLOADING && track.sizeBytes > 0) {
                LinearProgressIndicator(
                    progress = { track.downloadedBytes.toFloat() / track.sizeBytes },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outline,
                    drawStopIndicator = {},
                )
            }
        }
    }
}

@Composable
private fun downloadStatus(track: Track): String = when {
    track.status == TrackStatus.FAILED -> {
        val error = ResolveError.entries.firstOrNull { it.name == track.error } ?: ResolveError.NETWORK
        stringResource(R.string.download_failed, resolveErrorText(error))
    }
    track.status == TrackStatus.DOWNLOADING && track.sizeBytes > 0 -> stringResource(
        R.string.download_progress,
        (track.downloadedBytes * 100 / track.sizeBytes).toInt(),
        sizeText(track.downloadedBytes),
        sizeText(track.sizeBytes),
    )
    else -> stringResource(R.string.download_waiting)
}

@Composable
private fun EmptyMessage(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
    )
}
