package mm.za.narhtaung.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import mm.za.narhtaung.R
import mm.za.narhtaung.data.Track
import mm.za.narhtaung.ui.appContainer
import mm.za.narhtaung.ui.theme.ArtworkPalette

private fun placeholderColor(trackId: String): Color =
    ArtworkPalette[Math.floorMod(trackId.hashCode(), ArtworkPalette.size)]

/** The track's thumbnail, or a coloured waveform tile when there is none. Size it with [modifier]. */
@Composable
fun TrackArtwork(
    track: Track?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
    showsWaveform: Boolean = true,
) {
    val thumbnail = track?.let { appContainer().audioFiles.thumbOf(it) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(track?.let { placeholderColor(it.id) } ?: MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (thumbnail != null) {
            AsyncImage(
                model = thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (showsWaveform) {
            Icon(
                painterResource(R.drawable.ic_waveform),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxSize(0.4f),
            )
        }
    }
}

/** A 2×2 mosaic of the playlist's first four tracks. */
@Composable
fun PlaylistCover(tracks: List<Track>, modifier: Modifier = Modifier, cornerRadius: Dp = 8.dp) {
    Column(modifier.clip(RoundedCornerShape(cornerRadius))) {
        for (row in 0..1) {
            Row(Modifier.weight(1f).fillMaxWidth()) {
                for (column in 0..1) {
                    TrackArtwork(
                        track = tracks.getOrNull(row * 2 + column),
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        cornerRadius = 0.dp,
                        showsWaveform = false,
                    )
                }
            }
        }
    }
}

/** The square icon tile used for the auto playlists (All downloads, Favourites). */
@Composable
fun IconTile(iconRes: Int, isAccent: Boolean, modifier: Modifier = Modifier, cornerRadius: Dp = 8.dp) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                if (isAccent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = if (isAccent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxSize(0.42f),
        )
    }
}
