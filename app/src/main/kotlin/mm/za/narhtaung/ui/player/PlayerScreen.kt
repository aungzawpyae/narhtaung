package mm.za.narhtaung.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import mm.za.narhtaung.R
import mm.za.narhtaung.data.Track
import mm.za.narhtaung.playback.PlaybackState
import mm.za.narhtaung.ui.clockText
import mm.za.narhtaung.ui.components.AddToPlaylistSheet
import mm.za.narhtaung.ui.components.DownloadButton
import mm.za.narhtaung.ui.components.FavouriteButton
import mm.za.narhtaung.ui.components.IconAction
import mm.za.narhtaung.ui.components.MediaRow
import mm.za.narhtaung.ui.components.SheetScaffold
import mm.za.narhtaung.ui.components.TrackArtwork
import mm.za.narhtaung.ui.speedLabel
import mm.za.narhtaung.ui.trackSubtitle

private val speedOptions = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
private val sleepOptionsMinutes = listOf(15, 30, 45, 60)

private enum class PlayerSheet { SPEED, SLEEP, QUEUE, ADD_TO_PLAYLIST }

@Composable
fun PlayerScreen(viewModel: PlayerViewModel, onClose: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    var openSheet by remember { mutableStateOf<PlayerSheet?>(null) }
    val track = state.track

    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(R.drawable.ic_chevron_down, stringResource(R.string.player_collapse), onClose)
            Text(
                state.queueTitle?.let { stringResource(R.string.player_playing_from, it) }.orEmpty(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.size(48.dp))
        }
        if (track == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(R.string.player_nothing_playing),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Column
        }

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            TrackArtwork(track, Modifier.fillMaxSize().aspectRatio(1f, matchHeightConstraintsFirst = true), 20.dp)
        }
        Row(Modifier.padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track.channel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FavouriteButton(track.isFavourite, { viewModel.toggleFavourite(track.id) })
            DownloadButton(track, { viewModel.download(track.id) })
            Surface(
                onClick = { openSheet = PlayerSheet.ADD_TO_PLAYLIST },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Icon(
                    painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.track_add_to_playlist),
                    modifier = Modifier.padding(10.dp).size(20.dp),
                )
            }
        }

        Scrubber(state.playback, viewModel::seekTo)

        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(R.drawable.ic_skip_previous, stringResource(R.string.player_previous), viewModel::previous)
            IconAction(R.drawable.ic_replay, stringResource(R.string.player_skip_back), viewModel::skipBack)
            Box(
                Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(onClick = viewModel::togglePlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(if (state.playback.isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                    contentDescription = stringResource(
                        if (state.playback.isPlaying) R.string.action_pause else R.string.action_play,
                    ),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(32.dp),
                )
            }
            IconAction(R.drawable.ic_forward, stringResource(R.string.player_skip_forward), viewModel::skipForward)
            IconButton(onClick = viewModel::next, enabled = state.playback.hasNext) {
                Icon(
                    painterResource(R.drawable.ic_skip_next),
                    contentDescription = stringResource(R.string.player_next),
                )
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PlayerOption(
                R.drawable.ic_speed,
                stringResource(R.string.player_speed_value, speedLabel(state.playback.speed)),
                isActive = state.playback.speed != 1f,
                onClick = { openSheet = PlayerSheet.SPEED },
                modifier = Modifier.weight(1f),
            )
            PlayerOption(
                R.drawable.ic_moon,
                stringResource(R.string.player_sleep),
                isActive = state.sleepTimerEndsAt != null,
                onClick = { openSheet = PlayerSheet.SLEEP },
                modifier = Modifier.weight(1f),
            )
            PlayerOption(
                R.drawable.ic_queue,
                stringResource(R.string.player_queue),
                isActive = false,
                onClick = { openSheet = PlayerSheet.QUEUE },
                modifier = Modifier.weight(1f),
            )
        }
    }

    val closeSheet = { openSheet = null }
    when (openSheet) {
        PlayerSheet.SPEED -> SheetScaffold(stringResource(R.string.player_speed_title), closeSheet) {
            speedOptions.forEach { speed ->
                OptionRow(
                    label = stringResource(R.string.player_speed_value, speedLabel(speed)),
                    isSelected = speed == state.playback.speed,
                    onClick = {
                        viewModel.setSpeed(speed)
                        closeSheet()
                    },
                )
            }
        }
        PlayerSheet.SLEEP -> SheetScaffold(stringResource(R.string.player_sleep_title), closeSheet) {
            OptionRow(
                label = stringResource(R.string.player_sleep_off),
                isSelected = state.sleepTimerEndsAt == null,
                onClick = {
                    viewModel.setSleepTimer(null)
                    closeSheet()
                },
            )
            sleepOptionsMinutes.forEach { minutes ->
                OptionRow(
                    label = stringResource(R.string.duration_minutes, minutes),
                    isSelected = false,
                    onClick = {
                        viewModel.setSleepTimer(minutes)
                        closeSheet()
                    },
                )
            }
        }
        PlayerSheet.QUEUE -> SheetScaffold(stringResource(R.string.player_queue), closeSheet) {
            QueueList(state.queue, state.track?.id) {
                viewModel.jumpTo(it)
                closeSheet()
            }
        }
        PlayerSheet.ADD_TO_PLAYLIST -> state.track?.let { current ->
            AddToPlaylistSheet(
                playlists = playlists,
                onPick = {
                    viewModel.addToPlaylist(it, current.id)
                    closeSheet()
                },
                onCreate = {
                    viewModel.addToNewPlaylist(it, current.id)
                    closeSheet()
                },
                onDismiss = closeSheet,
            )
        }
        null -> Unit
    }
}

@Composable
private fun Scrubber(playback: PlaybackState, onSeek: (Long) -> Unit) {
    // While the thumb is being dragged, show the drag position instead of the player's.
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val fraction = dragFraction ?: playback.progress
    val shownPositionMs = (fraction * playback.durationMs).toLong()
    Column(Modifier.padding(top = 12.dp)) {
        Slider(
            value = fraction,
            onValueChange = { dragFraction = it },
            onValueChangeFinished = {
                dragFraction?.let { onSeek((it * playback.durationMs).toLong()) }
                dragFraction = null
            },
            enabled = playback.durationMs > 0,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                clockText(shownPositionMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "-" + clockText(playback.durationMs - shownPositionMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlayerOption(
    iconRes: Int,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            Modifier.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(iconRes), contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = tint)
        }
    }
}

@Composable
private fun OptionRow(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (isSelected) {
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun QueueList(queue: List<Track>, currentTrackId: String?, onJump: (String) -> Unit) {
    LazyColumn {
        items(queue, key = { it.id }) { track ->
            MediaRow(
                title = track.title,
                subtitle = trackSubtitle(track),
                onClick = { onJump(track.id) },
                isCurrent = track.id == currentTrackId,
                leading = { TrackArtwork(track, Modifier.size(44.dp)) },
            )
        }
    }
}
