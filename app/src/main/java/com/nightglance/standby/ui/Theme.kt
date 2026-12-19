package com.nightglance.standby.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Night friendly palette: deep blue-black paper, warm amber and muted teal accents. */
object Palette {
    val Background = Color(0xFF05070A)
    val Surface = Color(0xFF0B1016)
    val SurfaceHigh = Color(0xFF121A22)
    val Outline = Color(0xFF1E2A35)
    val Text = Color(0xFFDCE3EA)
    val TextDim = Color(0xFF7D8A97)
    val Amber = Color(0xFFE3B27A)
    val Teal = Color(0xFF6FA8A4)
    val Rose = Color(0xFFC98C90)
}

private val Scheme = darkColorScheme(
    primary = Palette.Amber,
    onPrimary = Palette.Background,
    secondary = Palette.Teal,
    background = Palette.Background,
    onBackground = Palette.Text,
    surface = Palette.Surface,
    onSurface = Palette.Text,
    surfaceVariant = Palette.SurfaceHigh,
    onSurfaceVariant = Palette.TextDim,
    outline = Palette.Outline
)

@Composable
fun StandbyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
