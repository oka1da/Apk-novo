package com.oka1da.songsuite.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Background = Color(0xFF0A0A0C)
private val Surface = Color(0xFF18181C)
private val Muted = Color(0xFF9A9AA2)

private val Colors = darkColorScheme(
    primary = Color.White,
    onPrimary = Color(0xFF09090B),
    secondaryContainer = Color(0xFF242429),
    onSecondaryContainer = Color.White,
    background = Background,
    onBackground = Color.White,
    surface = Background,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF222227),
    onSurfaceVariant = Muted,
    surfaceContainerLowest = Color(0xFF070709),
    surfaceContainerLow = Color(0xFF121216),
    surfaceContainer = Surface,
    surfaceContainerHigh = Color(0xFF222227),
    surfaceContainerHighest = Surface,
    outline = Color(0xFF3E3E46),
    outlineVariant = Color(0xFF2C2C33),
)

private val GraphiteColors = darkColorScheme(
    primary = Color.White,
    onPrimary = Color(0xFF1B1B1B),
    secondaryContainer = Color(0xFF2B2B2B),
    onSecondaryContainer = Color(0xFFF5F5F5),
    background = Color(0xFF1B1B1B),
    onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF1B1B1B),
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF272727),
    onSurfaceVariant = Color(0xFFA8A8AE),
    surfaceContainerLowest = Color(0xFF161616),
    surfaceContainerLow = Color(0xFF1F1F1F),
    surfaceContainer = Color(0xFF232323),
    surfaceContainerHigh = Color(0xFF272727),
    surfaceContainerHighest = Color(0xFF232323),
    outline = Color(0xFF424246),
    outlineVariant = Color(0xFF333337),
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

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun CifraMasterTheme(theme: String = "dark", content: @Composable () -> Unit) {
    val scheme = when (theme) {
        "graphite" -> GraphiteColors
        "light" -> LightColors
        "dark" -> Colors
        else -> if (isSystemInDarkTheme()) Colors else LightColors
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = AppTypography,
        content = content,
    )
}
