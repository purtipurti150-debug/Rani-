package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Comprehensive Material 3 Dark Color Scheme
// Featuring a cosmic dark background with neon purple, electric blue, and cyber pink accents.
private val RaniFuturisticDarkColorScheme = darkColorScheme(
    // Primary: Neon Purple
    primary = RaniNeonViolet,
    onPrimary = RaniDarkBackground,
    primaryContainer = RaniPurpleContainer,
    onPrimaryContainer = RaniOnPurpleContainer,
    inversePrimary = RaniDeepPurple,

    // Secondary: Cyber Pink
    secondary = RaniNeonPink,
    onSecondary = RaniDarkBackground,
    secondaryContainer = RaniPinkContainer,
    onSecondaryContainer = RaniOnPinkContainer,

    // Tertiary: Electric Blue / Cyan
    tertiary = RaniCyberBlue,
    onTertiary = RaniDarkBackground,
    tertiaryContainer = RaniBlueContainer,
    onTertiaryContainer = RaniOnBlueContainer,

    // Background & Surfaces: Cosmic Deep Space
    background = RaniDarkBackground,
    onBackground = RaniTextPrimary,
    surface = RaniDeepSurface,
    onSurface = RaniTextPrimary,
    surfaceVariant = RaniCardSurface,
    onSurfaceVariant = RaniTextSecondary,
    surfaceTint = RaniNeonViolet,

    // Borders & Dividers
    outline = RaniCardBorder,
    outlineVariant = RaniCardBorderSubtle,

    // Inverses & Errors
    inverseSurface = RaniTextPrimary,
    inverseOnSurface = RaniDeepSurface,
    error = RaniError,
    onError = RaniTextPrimary
)

@Composable
fun RaniAiTheme(
    content: @Composable () -> Unit
) {
    val colorScheme = RaniFuturisticDarkColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

// Backward-compatible alias for any template references
@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    RaniAiTheme(content = content)
}
