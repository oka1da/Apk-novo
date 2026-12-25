package com.oka1da.songsuite.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Background = Color(0xFF080809)
private val Surface = Color(0xFF1B1B1F)
private val Muted = Color(0xFF9A9AA2)

private val Colors = darkColorScheme(
    primary = Color.White,
    onPrimary = Color(0xFF09090B),
    secondaryContainer = Surface,
    onSecondaryContainer = Color.White,
    background = Background,
    onBackground = Color.White,
    surface = Background,
    onSurface = Color.White,
    surfaceVariant = Surface,
    onSurfaceVariant = Muted,
    surfaceContainer = Surface,
    surfaceContainerHigh = Surface,
    surfaceContainerHighest = Surface,
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF111111),
    onPrimary = Color.White,
    background = Color(0xFFE8E8ED),
    onBackground = Color(0xFF09090B),
    surface = Color(0xFFE8E8ED),
    onSurface = Color(0xFF09090B),
    surfaceVariant = Color.White,
    onSurfaceVariant = Color(0xFF5E5E66),
    secondaryContainer = Color.White,
    onSecondaryContainer = Color(0xFF09090B),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF3F3F6),
    surfaceContainerHighest = Color(0xFFDFE0E6),
)

@Composable
fun CifraMasterTheme(theme: String = "dark", content: @Composable () -> Unit) {
    val dark = theme == "dark" || (theme == "system" && isSystemInDarkTheme())
    MaterialTheme(colorScheme = if (dark) Colors else LightColors, content = content)
}
