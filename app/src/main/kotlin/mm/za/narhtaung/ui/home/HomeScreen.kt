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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import mm.za.narhtaung.data.PlaylistWithTracks
import mm.za.narhtaung.data.Track
import mm.za.narhtaung.ui.appContainer
import mm.za.narhtaung.ui.components.IconAction
import mm.za.narhtaung.ui.components.IconTile
import mm.za.narhtaung.ui.components.PlaylistCover
import mm.za.narhtaung.ui.components.TrackArtwork
import mm.za.narhtaung.ui.durationText
import mm.za.narhtaung.ui.trackCountText
import java.time.LocalTime

private val screenPadding = 20.dp
private val shelfCardWidth = 136.dp

/**
 * The landing screen: quick-access tiles on top, then one horizontal shelf per way of getting back
 * into listening. A shelf is left out entirely while it has nothing to show.
 */
@Composable
fun HomeScreen(onOpenPlaylist: (Long) -> Unit, onOpenSettings: () -> Unit, onOpenBrowse: () -> Unit) {
    val container = appContainer()
    val viewModel = viewModel {
        HomeViewModel(container.trackRepository, container.playlistRepository, container.playbackController)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val continueTitle = stringResource(R.string.home_continue_listening)
    val recentTitle = stringResource(R.string.home_recently_added)
    val mostPlayedTitle = stringResource(R.string.home_most_played)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = screenPadding, end = 8.dp, top = 20.dp, bottom = 12.dp),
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
        item { QuickAccess(state.quickPlaylists, onOpenPlaylist) }

        if (state.isLoaded && state.isLibraryEmpty) {
            item { EmptyLibrary(onOpenBrowse) }
        }
        if (state.continueListening.isNotEmpty()) {
            item {
                Shelf(continueTitle) {
                    items(state.continueListening, key = { it.id }) { track ->
                        TrackCard(
                            track = track,
                            caption = stringResource(R.string.time_left, durationText(track.remainingMs)),
                            isCurrent = track.id == state.currentTrackId,
                            showsProgress = true,
                            onClick = { viewModel.play(state.continueListening, track.id, continueTitle) },
                        )
                    }
                }
            }
        }
        if (state.recentlyAdded.isNotEmpty()) {
            item {
                Shelf(recentTitle) {
                    items(state.recentlyAdded, key = { it.id }) { track ->
                        TrackCard(
                            track = track,
                            caption = track.channel,
                            isCurrent = track.id == state.currentTrackId,
                            onClick = { viewModel.play(state.recentlyAdded, track.id, recentTitle) },
                        )
                    }
                }
            }
        }
        if (state.playlists.isNotEmpty()) {
            item {
                Shelf(stringResource(R.string.home_your_playlists)) {
                    items(state.playlists, key = { it.playlist.id }) { item ->
                        PlaylistCard(item) { onOpenPlaylist(item.playlist.id) }
                    }
                }
            }
        }
        if (state.mostPlayed.isNotEmpty()) {
            item {
                Shelf(mostPlayedTitle) {
                    items(state.mostPlayed, key = { it.id }) { track ->
                        TrackCard(
                            track = track,
                            caption = track.channel,
                            isCurrent = track.id == state.currentTrackId,
                            onClick = { viewModel.play(state.mostPlayed, track.id, mostPlayedTitle) },
                        )
                    }
                }
            }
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

/** Two-column grid of shortcuts: the two auto playlists, then the playlists played most recently. */
@Composable
private fun QuickAccess(playlists: List<PlaylistWithTracks>, onOpenPlaylist: (Long) -> Unit) {
    Column(Modifier.padding(horizontal = screenPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickTile(
                label = stringResource(R.string.playlist_favourites),
                onClick = { onOpenPlaylist(Playlist.FAVOURITES_ID) },
                modifier = Modifier.weight(1f),
            ) { IconTile(R.drawable.ic_heart, isAccent = true, modifier = it, cornerRadius = 0.dp) }
            QuickTile(
                label = stringResource(R.string.playlist_all_downloads),
                onClick = { onOpenPlaylist(Playlist.ALL_DOWNLOADS_ID) },
                modifier = Modifier.weight(1f),
            ) { IconTile(R.drawable.ic_download, isAccent = false, modifier = it, cornerRadius = 0.dp) }
        }
        playlists.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { item ->
                    QuickTile(
                        label = item.playlist.name,
                        onClick = { onOpenPlaylist(item.playlist.id) },
                        modifier = Modifier.weight(1f),
                    ) { PlaylistCover(item.tracks, it, cornerRadius = 0.dp) }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun QuickTile(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cover: @Composable (Modifier) -> Unit,
) {
    Row(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cover(Modifier.size(56.dp))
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

/** A titled row of cards that scrolls sideways. */
@Composable
private fun Shelf(title: String, cards: LazyListScope.() -> Unit) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = screenPadding, end = screenPadding, top = 28.dp, bottom = 14.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = screenPadding),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            content = cards,
        )
    }
}

@Composable
private fun TrackCard(
    track: Track,
    caption: String,
    isCurrent: Boolean,
    onClick: () -> Unit,
    showsProgress: Boolean = false,
) {
    Column(Modifier.width(shelfCardWidth).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)) {
        TrackArtwork(track, Modifier.size(shelfCardWidth), cornerRadius = 12.dp)
        if (showsProgress) {
            LinearProgressIndicator(
                progress = { if (track.durationMs > 0) track.positionMs.toFloat() / track.durationMs else 0f },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outline,
                drawStopIndicator = {},
            )
        }
        CardText(track.title, caption, isCurrent)
    }
}

@Composable
private fun PlaylistCard(item: PlaylistWithTracks, onClick: () -> Unit) {
    Column(Modifier.width(shelfCardWidth).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)) {
        PlaylistCover(item.tracks, Modifier.size(shelfCardWidth), cornerRadius = 12.dp)
        CardText(item.playlist.name, trackCountText(item.tracks.size), isCurrent = false)
    }
}

@Composable
private fun CardText(title: String, caption: String, isCurrent: Boolean) {
    Text(
        title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 8.dp),
    )
    Text(
        caption,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 2.dp),
    )
}

/** First-run state: says what the app is for and gives the one action that gets things started. */
@Composable
private fun EmptyLibrary(onOpenBrowse: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = screenPadding, end = screenPadding, top = 28.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painterResource(R.drawable.ic_waveform),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(40.dp),
        )
        Text(
            stringResource(R.string.home_empty_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 14.dp),
        )
        Text(
            stringResource(R.string.home_empty_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp, bottom = 18.dp),
        )
        Button(onClick = onOpenBrowse) {
            Text(stringResource(R.string.home_empty_action), fontWeight = FontWeight.Bold)
        }
    }
}
