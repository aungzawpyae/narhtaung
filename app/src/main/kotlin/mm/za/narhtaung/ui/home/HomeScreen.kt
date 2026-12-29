package mm.za.narhtaung.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mm.za.narhtaung.R
import mm.za.narhtaung.data.Playlist
import mm.za.narhtaung.data.Track
import mm.za.narhtaung.ui.appContainer
import mm.za.narhtaung.ui.components.AzChip
import mm.za.narhtaung.ui.components.FavouriteButton
import mm.za.narhtaung.ui.components.IconAction
import mm.za.narhtaung.ui.components.IconTile
import mm.za.narhtaung.ui.components.MediaRow
import mm.za.narhtaung.ui.components.PlaylistCover
import mm.za.narhtaung.ui.components.TrackArtwork
import mm.za.narhtaung.ui.durationText
import mm.za.narhtaung.ui.trackSubtitle
import java.time.LocalTime

@Composable
fun HomeScreen(onOpenPlaylist: (Long) -> Unit, onOpenSettings: () -> Unit) {
    val container = appContainer()
    val viewModel = viewModel {
        HomeViewModel(container.trackRepository, container.playlistRepository, container.playbackController)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val continueTitle = stringResource(R.string.home_continue_listening)
    val filterTitle = filterLabel(state.filter)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 20.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    greeting(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconAction(R.drawable.ic_settings, stringResource(R.string.settings_open), onOpenSettings)
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShortcutTile(
                        label = stringResource(R.string.playlist_favourites),
                        onClick = { onOpenPlaylist(Playlist.FAVOURITES_ID) },
                        modifier = Modifier.weight(1f),
                    ) { IconTile(R.drawable.ic_heart, isAccent = true, modifier = it, cornerRadius = 0.dp) }
                    ShortcutTile(
                        label = stringResource(R.string.playlist_all_downloads),
                        onClick = { onOpenPlaylist(Playlist.ALL_DOWNLOADS_ID) },
                        modifier = Modifier.weight(1f),
                    ) { IconTile(R.drawable.ic_download, isAccent = false, modifier = it, cornerRadius = 0.dp) }
                }
                if (state.shortcutPlaylists.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.shortcutPlaylists.forEach { item ->
                            ShortcutTile(
                                label = item.playlist.name,
                                onClick = { onOpenPlaylist(item.playlist.id) },
                                modifier = Modifier.weight(1f),
                            ) { PlaylistCover(item.tracks, it, cornerRadius = 0.dp) }
                        }
                        if (state.shortcutPlaylists.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        if (state.continueListening.isNotEmpty()) {
            item { SectionTitle(continueTitle) }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.continueListening, key = { it.id }) { track ->
                        ContinueCard(track) { viewModel.play(state.continueListening, track.id, continueTitle) }
                    }
                }
            }
        }
        item {
            Row(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HomeFilter.entries.forEach { filter ->
                    AzChip(filterLabel(filter), state.filter == filter, { viewModel.selectFilter(filter) })
                }
            }
        }
        if (state.tracks.isEmpty()) {
            item {
                Text(
                    emptyMessage(state),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
        }
        items(state.tracks, key = { it.id }) { track ->
            MediaRow(
                title = track.title,
                subtitle = trackSubtitle(track),
                onClick = { viewModel.play(state.tracks, track.id, filterTitle) },
                isCurrent = track.id == state.currentTrackId,
                leading = { TrackArtwork(track, Modifier.size(44.dp)) },
                trailing = { FavouriteButton(track.isFavourite, { viewModel.toggleFavourite(track.id) }) },
            )
        }
    }
}

@Composable
private fun greeting(): String {
    val hour = remember { LocalTime.now().hour }
    return stringResource(
        when (hour) {
            in 5..11 -> R.string.home_greeting_morning
            in 12..17 -> R.string.home_greeting_afternoon
            else -> R.string.home_greeting_evening
        },
    )
}

@Composable
private fun filterLabel(filter: HomeFilter): String = stringResource(
    when (filter) {
        HomeFilter.FAVOURITES -> R.string.home_filter_favourites
        HomeFilter.MOST_PLAYED -> R.string.home_filter_most_played
        HomeFilter.RECENT -> R.string.home_filter_recent
    },
)

@Composable
private fun emptyMessage(state: HomeUiState): String = stringResource(
    when {
        state.isLibraryEmpty -> R.string.home_empty_library
        state.filter == HomeFilter.FAVOURITES -> R.string.home_empty_favourites
        else -> R.string.home_empty_most_played
    },
)

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp),
    )
}

@Composable
private fun ShortcutTile(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cover: @Composable (Modifier) -> Unit,
) {
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cover(Modifier.size(52.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
    }
}

@Composable
private fun ContinueCard(track: Track, onClick: () -> Unit) {
    Column(Modifier.width(104.dp).clickable(onClick = onClick)) {
        TrackArtwork(track, Modifier.size(104.dp), cornerRadius = 12.dp)
        LinearProgressIndicator(
            progress = { if (track.durationMs > 0) track.positionMs.toFloat() / track.durationMs else 0f },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.outline,
            drawStopIndicator = {},
        )
        Text(
            track.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            stringResource(R.string.time_left, durationText(track.remainingMs)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
