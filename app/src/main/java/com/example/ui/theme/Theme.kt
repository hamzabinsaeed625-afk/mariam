package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = HighDensityPrimaryDark,
    onPrimary = HighDensityDarkBackground,
    primaryContainer = HighDensityPrimaryContainerDark,
    onPrimaryContainer = HighDensityOnPrimaryContainerDark,
    secondary = CyanSecondaryDark,
    onSecondary = HighDensityDarkBackground,
    secondaryContainer = CyanContainerDark,
    onSecondaryContainer = OnCyanContainerDark,
    background = HighDensityDarkBackground,
    onBackground = HighDensityDarkTextPrimary,
    surface = HighDensityDarkSurface,
    onSurface = HighDensityDarkTextPrimary,
    surfaceVariant = HighDensityDarkSurfaceVariant,
    onSurfaceVariant = HighDensityDarkTextSecondary,
    outline = HighDensityDarkBorder,
    error = CallRedDark
)

private val LightColorScheme = lightColorScheme(
    primary = HighDensityPrimary,
    onPrimary = HighDensityLightSurface,
    primaryContainer = HighDensityPrimaryContainer,
    onPrimaryContainer = HighDensityOnPrimaryContainer,
    secondary = CyanSecondary,
    onSecondary = HighDensityLightSurface,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = OnCyanContainer,
    background = HighDensityLightBackground,
    onBackground = HighDensityLightTextPrimary,
    surface = HighDensityLightSurface,
    onSurface = HighDensityLightTextPrimary,
    surfaceVariant = HighDensityLightSurfaceVariant,
    onSurfaceVariant = HighDensityLightTextSecondary,
    outline = HighDensityLightBorder,
    error = CallRed
)

@Composable
fun PrivateChatTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
