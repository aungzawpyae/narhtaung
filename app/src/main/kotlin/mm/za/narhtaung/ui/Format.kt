package mm.za.narhtaung.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import mm.za.narhtaung.AppContainer
import mm.za.narhtaung.NarHtaungApp
import mm.za.narhtaung.R
import mm.za.narhtaung.data.Track
import mm.za.narhtaung.extract.ResolveError
import java.util.Locale

@Composable
fun appContainer(): AppContainer = (LocalContext.current.applicationContext as NarHtaungApp).container

/** "54 min" or "1 h 12 m". */
@Composable
fun durationText(durationMs: Long): String {
    val totalMinutes = (durationMs / 60_000).toInt()
    return if (totalMinutes >= 60) {
        stringResource(R.string.duration_hours_minutes, totalMinutes / 60, totalMinutes % 60)
    } else {
        stringResource(R.string.duration_minutes, totalMinutes.coerceAtLeast(1))
    }
}

/** "32:28" or "1:03:27". */
fun clockText(positionMs: Long): String {
    val totalSeconds = positionMs.coerceAtLeast(0) / 1000
    val hours = totalSeconds / 3600
    val minutes = totalSeconds % 3600 / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

@Composable
fun sizeText(bytes: Long): String {
    val megabytes = bytes / (1024.0 * 1024.0)
    return if (megabytes >= 1024) {
        stringResource(R.string.size_gb, megabytes / 1024)
    } else {
        stringResource(R.string.size_mb, megabytes.toInt())
    }
}

@Composable
fun trackCountText(count: Int): String = pluralStringResource(R.plurals.track_count, count, count)

/** "Channel · 54 min", plus "· Not downloaded" or "· Downloading" until the track is on the phone. */
@Composable
fun trackSubtitle(track: Track): String {
    val details = stringResource(R.string.dot_separated, track.channel, durationText(track.durationMs))
    val downloadNote = when {
        track.isDownloaded -> return details
        track.isDownloading -> R.string.track_downloading
        else -> R.string.track_not_downloaded
    }
    return stringResource(R.string.dot_separated, details, stringResource(downloadNote))
}

@Composable
fun resolveErrorText(error: ResolveError): String = stringResource(
    when (error) {
        ResolveError.NETWORK -> R.string.error_network
        ResolveError.MEMBERS_ONLY -> R.string.error_members_only
        ResolveError.SIGN_IN_REQUIRED -> R.string.error_sign_in_required
        ResolveError.UNAVAILABLE -> R.string.error_unavailable
        ResolveError.NO_AUDIO -> R.string.error_no_audio
    },
)

fun speedLabel(speed: Float): String =
    if (speed * 100 % 50 == 0f) String.format(Locale.US, "%.1f", speed) else String.format(Locale.US, "%.2f", speed)
