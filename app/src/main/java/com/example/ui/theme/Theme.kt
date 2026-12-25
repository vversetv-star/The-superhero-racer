package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val JnspDarkColorScheme = darkColorScheme(
    primary = ReactorCyan,
    onPrimary = ObsidianBg,
    primaryContainer = ObsidianSurfaceElevated,
    onPrimaryContainer = ReactorCyanGlow,
    secondary = HeroCrimson,
    onSecondary = TextPrimary,
    secondaryContainer = HeroCrimsonDark,
    onSecondaryContainer = TextPrimary,
    tertiary = ShieldGold,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianBorder,
)

private val JnspShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun JnspGameTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JnspDarkColorScheme,
        typography = AppTypography,
        shapes = JnspShapes,
        content = content,
    )
}
