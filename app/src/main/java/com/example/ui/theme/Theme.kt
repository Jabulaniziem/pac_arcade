package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ArcadeColorScheme = darkColorScheme(
    primary = NeonYellow,
    onPrimary = ArcadeBlack,
    secondary = NeonCyan,
    onSecondary = ArcadeBlack,
    tertiary = NeonPink,
    onTertiary = ArcadeBlack,
    background = ArcadeBlack,
    onBackground = TextPrimary,
    surface = ArcadeDarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = ArcadeCardSurface,
    onSurfaceVariant = TextSecondary,
    outline = ArcadeBorderGlow
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ArcadeColorScheme,
        typography = Typography,
        content = content
    )
}

