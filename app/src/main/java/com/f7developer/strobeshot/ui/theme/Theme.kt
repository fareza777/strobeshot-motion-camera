package com.f7developer.strobeshot.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.f7developer.strobeshot.data.ThemeMode

private val LightColors = lightColorScheme(
    primary = StrobeCyan,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC9EDF5),
    onPrimaryContainer = Color(0xFF062C36),
    secondary = StrobeAmberDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE1A8),
    onSecondaryContainer = Color(0xFF3F2600),
    tertiary = Color(0xFF5D6B7A),
    background = StrobeIvory,
    onBackground = StrobeInk,
    surface = StrobePaper,
    onSurface = StrobeInk,
    surfaceVariant = Color(0xFFEAE2D2),
    onSurfaceVariant = StrobeInkSoft,
    outline = StrobeLine,
)

private val DarkColors = darkColorScheme(
    primary = StrobeCyanBright,
    onPrimary = Color(0xFF001E28),
    primaryContainer = Color(0xFF004C61),
    onPrimaryContainer = Color(0xFFBDEFFF),
    secondary = StrobeAmber,
    onSecondary = Color(0xFF321E00),
    secondaryContainer = Color(0xFF6B4300),
    onSecondaryContainer = Color(0xFFFFE1A8),
    tertiary = Color(0xFFA9B6C8),
    background = StrobeNight,
    onBackground = Color(0xFFF1F4FA),
    surface = StrobeNightPanel,
    onSurface = Color(0xFFF1F4FA),
    surfaceVariant = StrobeNightPanelSoft,
    onSurfaceVariant = Color(0xFFB7C1D2),
    outline = Color(0xFF394155),
)

@Composable
fun StrobeShotTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = StrobeTypography,
        content = content,
    )
}
