package com.example.tudasudamaps.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = TsuBlue,
    onPrimary = LightOnPrimary,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = TsuBlue,

    secondary = TsuGold,
    onSecondary = LightOnPrimary,
    secondaryContainer = Color(0xFFFFF3DC),
    onSecondaryContainer = TsuGoldDark,

    background = LightBackground,
    onBackground = LightOnBackground,

    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,

    outline = LightOutline,
    error = ErrorRed,
    onError = LightOnPrimary
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7FA8D9),
    onPrimary = DarkBackground,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = Color(0xFFB8D4F0),

    secondary = TsuGold,
    onSecondary = DarkBackground,
    secondaryContainer = Color(0xFF3D2E00),
    onSecondaryContainer = TsuGold,

    background = DarkBackground,
    onBackground = DarkOnBackground,

    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,

    outline = DarkOutline,
    error = Color(0xFFFF6B6B),
    onError = DarkBackground
)

@Composable
fun TudaSudaMapsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}