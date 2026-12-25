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

@Composable
fun CifraMasterTheme(theme: String = "dark", content: @Composable () -> Unit) {
    val dark = theme == "dark" || (theme == "system" && isSystemInDarkTheme())
    MaterialTheme(colorScheme = if (dark) Colors else lightColorScheme(), content = content)
}
