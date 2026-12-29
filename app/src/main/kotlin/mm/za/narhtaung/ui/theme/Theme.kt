package mm.za.narhtaung.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// NarHtaung is dark-only: it is used for listening, often at night or on the move.
private val NarHtaungColors = darkColorScheme(
    primary = Amber,
    onPrimary = OnAmber,
    secondaryContainer = AmberDim,
    tertiary = Success,
    onSecondaryContainer = Amber,
    background = Ink,
    onBackground = TextPrimary,
    surface = Ink,
    onSurface = TextPrimary,
    surfaceVariant = Surface1,
    onSurfaceVariant = TextMuted,
    surfaceContainer = Surface1,
    surfaceContainerHigh = Surface2,
    outline = Line,
    outlineVariant = Line,
    error = Danger,
)

@Composable
fun NarHtaungTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NarHtaungColors, content = content)
}
