package com.mosaddiqdev.studylock.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Warm charcoal neutrals plus three colours that only ever carry a meaning. */
@Immutable
class Palette(
    val background: Color,
    val tray: Color,
    val sheet: Color,
    val tile: Color,
    val well: Color,
    val text: Color,
    val muted: Color,
    val faint: Color,
    val line: Color,
    val ok: Color,
    val wait: Color,
    val stop: Color,
)

private val Dark = Palette(
    background = Color(0xFF0F0F10),
    tray = Color(0xFF19191B),
    sheet = Color(0xFF1C1C1F),
    tile = Color(0xFF242427),
    well = Color(0xFF151517),
    text = Color(0xFFEFEEEB),
    muted = Color(0xFF9C9B97),
    faint = Color(0xFF6D6C69),
    line = Color(0xFF242427),
    ok = Color(0xFF7BD39A),
    wait = Color(0xFFE8B95C),
    stop = Color(0xFFEE7B72),
)

private val LocalPalette = staticCompositionLocalOf { Dark }

/** Screens ask for roles from here, never for hex values. */
object Studio {
    val palette: Palette
        @Composable @ReadOnlyComposable get() = LocalPalette.current
}

/** What a coloured touch means. Neutral stays grey. */
enum class Tone { Neutral, Ok, Wait, Stop }

@Composable
@ReadOnlyComposable
fun Tone.color(): Color = when (this) {
    Tone.Neutral -> Studio.palette.text
    Tone.Ok -> Studio.palette.ok
    Tone.Wait -> Studio.palette.wait
    Tone.Stop -> Studio.palette.stop
}

/** A faint wash of the tone, for tiles and pills. */
@Composable
@ReadOnlyComposable
fun Tone.wash(): Color = when (this) {
    Tone.Neutral -> Studio.palette.tile
    else -> color().copy(alpha = 0.15f)
}

private val Scheme = darkColorScheme(
    primary = Dark.text,
    onPrimary = Color(0xFF121213),
    background = Dark.background,
    onBackground = Dark.text,
    surface = Dark.background,
    onSurface = Dark.text,
    surfaceContainerHigh = Dark.sheet,
    surfaceContainerHighest = Dark.sheet,
    onSurfaceVariant = Dark.muted,
    outline = Dark.faint,
    outlineVariant = Dark.line,
)

private val Base = Typography(
    bodyLarge = StudioType.body,
    bodyMedium = StudioType.detail,
    titleMedium = StudioType.row,
    labelLarge = StudioType.label,
)

@Composable
fun StudyLockTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPalette provides Dark) {
        MaterialTheme(colorScheme = Scheme, typography = Base, content = content)
    }
}
