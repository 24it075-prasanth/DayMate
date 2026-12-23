package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DayMateLightColorScheme = lightColorScheme(
    primary = ForestTeal,
    onPrimary = Color.White,
    primaryContainer = SageMist,
    onPrimaryContainer = ForestTealDark,
    secondary = SilentTeal,
    onSecondary = Color.White,
    secondaryContainer = SilentTealContainer,
    onSecondaryContainer = OnSilentTealContainer,
    tertiary = SunriseAmber,
    onTertiary = Color.White,
    tertiaryContainer = SunriseAmberContainer,
    onTertiaryContainer = OnSunriseAmberContainer,
    background = WarmSand,
    onBackground = DeepInk,
    surface = WarmSand,
    onSurface = DeepInk,
    surfaceVariant = SandSurface,
    onSurfaceVariant = MutedInk,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = SandSurface,
    surfaceContainer = SandSurface,
    surfaceContainerHigh = SandSurfaceHigh,
    surfaceContainerHighest = SandSurfaceHigh,
    outline = OutlineWarm,
    outlineVariant = OutlineSubtle,
    error = ErrorClay,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ErrorClay
)

private val DayMateDarkColorScheme = darkColorScheme(
    primary = MintGlow,
    onPrimary = OnMintDark,
    primaryContainer = PineContainer,
    onPrimaryContainer = PineOnContainer,
    secondary = SilentOnContainerDark,
    onSecondary = SilentContainerDark,
    secondaryContainer = SilentContainerDark,
    onSecondaryContainer = SilentOnContainerDark,
    tertiary = AmberGlowDark,
    onTertiary = AmberContainerDark,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = AmberOnContainerDark,
    background = PineNight,
    onBackground = DarkInk,
    surface = PineNight,
    onSurface = DarkInk,
    surfaceVariant = PineSurface,
    onSurfaceVariant = DarkMutedInk,
    surfaceContainerLowest = PineNight,
    surfaceContainerLow = PineSurface,
    surfaceContainer = PineSurface,
    surfaceContainerHigh = PineSurfaceHigh,
    surfaceContainerHighest = PineSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = PineSurfaceHighest,
    error = ErrorClayDark,
    onError = PineNight,
    errorContainer = Color(0xFF4A201B),
    onErrorContainer = ErrorClayDark
)

val DayMateShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DayMateTheme(
    themeMode: String = "SYSTEM",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DayMateDarkColorScheme else DayMateLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = DayMateShapes,
        content = content
    )
}
