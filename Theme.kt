package com.ridesync.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RideDarkColors = darkColorScheme(
    primary = Color(0xFFFF6D00),      // High-visibility safety orange
    onPrimary = Color(0xFF000000),
    secondary = Color(0xFF00E676),    // Active mic / connected green
    onSecondary = Color(0xFF000000),
    background = Color(0xFF0F1115),
    surface = Color(0xFF1A1D24),
    onBackground = Color(0xFFF5F7FA),
    onSurface = Color(0xFFF5F7FA),
    error = Color(0xFFFF5252)
)

@Composable
fun RideSyncTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RideDarkColors,
        content = content
    )
}
