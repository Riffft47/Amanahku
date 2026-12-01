package com.harian.app.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode { SYSTEM, LIGHT, DARK }

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = Color(0xFF2C2447),
    onPrimaryContainer = Color(0xFFE9E2FF),
    secondary = DarkSecondary,
    onSecondary = DarkTextPrimary,
    secondaryContainer = Color(0xFF2A2340),
    onSecondaryContainer = Color(0xFFE7E0FF),
    tertiary = Color(0xFF8FD3C7),
    onTertiary = Color(0xFF0B2B27),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSecondarySurface,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainer = DarkSurface,
    surfaceContainerLow = Color(0xFF15171E),
    surfaceContainerHigh = DarkSecondarySurface,
    surfaceContainerHighest = DarkSurfaceHigh,
    surfaceTint = DarkPrimary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF232633),
    error = Danger,
    onError = Color.White,
    inverseSurface = DarkTextPrimary,
    inverseOnSurface = DarkBackground,
    scrim = Color.Black
)

private val LightColors = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = Color(0xFFEDE7FF),
    onPrimaryContainer = Color(0xFF2A1B57),
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0EAFE),
    onSecondaryContainer = Color(0xFF32235E),
    tertiary = Color(0xFF2E7D6F),
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSecondarySurface,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainer = LightSurface,
    surfaceContainerLow = LightSurfaceHigh,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightSecondarySurface,
    surfaceTint = LightPrimary,
    outline = LightOutline,
    outlineVariant = Color(0xFFEDECF3),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    inverseSurface = LightTextPrimary,
    inverseOnSurface = LightBackground,
    scrim = Color.Black
)

val HarianShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun HarianTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = HarianTypography,
        shapes = HarianShapes,
        content = content
    )
}
