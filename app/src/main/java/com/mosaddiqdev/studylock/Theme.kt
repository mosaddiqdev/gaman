package com.mosaddiqdev.studylock

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.sp

// Warm charcoal neutrals. Screens use the role names, never these hex values.
private val Colors = darkColorScheme(
    primary = Color(0xFFEFEEEB),
    onPrimary = Color(0xFF0F0F10),
    background = Color(0xFF0F0F10),
    onBackground = Color(0xFFEFEEEB),
    surface = Color(0xFF0F0F10),
    onSurface = Color(0xFFEFEEEB),
    surfaceContainerHighest = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFFA09F9B),
    outline = Color(0xFF6E6E73),
    outlineVariant = Color(0xFF2A2A2D),
)

val PrimaryGradient = Brush.linearGradient(0.3f to Color.White, 1f to Color(0xFFD6D6DA))

private val Figtree = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_medium, FontWeight.Medium),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
    Font(R.font.figtree_bold, FontWeight.Bold),
)

// Headings wrap into even lines. Body text avoids leaving a lone word behind.
private fun heading(size: Int, weight: FontWeight) = TextStyle(
    fontFamily = Figtree,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = (size * 1.2f).sp,
    lineBreak = LineBreak.Heading.copy(strategy = LineBreak.Strategy.Balanced),
)

private fun body(size: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = Figtree,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = (size * 1.5f).sp,
    lineBreak = LineBreak.Paragraph,
)

private val Type = Typography(
    displayLarge = heading(72, FontWeight.Medium).copy(fontFeatureSettings = "tnum"),
    headlineLarge = heading(32, FontWeight.Bold),
    titleMedium = heading(17, FontWeight.SemiBold),
    bodyLarge = body(16),
    bodyMedium = body(14),
    labelLarge = body(14, FontWeight.Medium),
)

@Composable
fun StudyLockTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = Type, content = content)
}
