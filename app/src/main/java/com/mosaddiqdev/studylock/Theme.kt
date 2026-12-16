package com.mosaddiqdev.studylock

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Charcoal neutrals only. Screens use the role names, never these hex values.
private val Colors = darkColorScheme(
    primary = Color(0xFFEDEDEC),
    onPrimary = Color(0xFF0E0E0F),
    background = Color(0xFF0E0E0F),
    onBackground = Color(0xFFEDEDEC),
    surface = Color(0xFF0E0E0F),
    onSurface = Color(0xFFEDEDEC),
    onSurfaceVariant = Color(0xFFA3A3A6),
    outline = Color(0xFF6E6E73),
    outlineVariant = Color(0xFF2A2A2E),
)

@Composable
fun StudyLockTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
