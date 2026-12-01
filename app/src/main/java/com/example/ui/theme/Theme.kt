package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NeonDarkColorScheme = darkColorScheme(
    primary = NeonPurple,
    onPrimary = Color.White,
    primaryContainer = GlassCardElevatedDark,
    onPrimaryContainer = NeonViolet,
    secondary = ElectricCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = Color(0xFF0A3338),
    onSecondaryContainer = ElectricCyan,
    tertiary = NeonBlue,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF15254F),
    onTertiaryContainer = Color(0xFF93C5FD),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = DeepSpaceSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = GlassCardDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = DeepSpaceSurface,
    surfaceContainer = GlassCardDark,
    surfaceContainerHigh = GlassCardElevatedDark,
    outline = OutlineDark,
    error = CrimsonNeon,
    onError = Color.White,
)

private val CyberLightColorScheme = lightColorScheme(
    primary = DeepPurpleLight,
    onPrimary = Color.White,
    primaryContainer = FrostCard,
    onPrimaryContainer = DeepPurpleLight,
    secondary = DeepCyanLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF115E59),
    tertiary = DeepBlueLight,
    onTertiary = Color.White,
    tertiaryContainer = FrostCardElevated,
    onTertiaryContainer = DeepBlueLight,
    background = FrostBg,
    onBackground = TextPrimaryLight,
    surface = FrostSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = FrostCard,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = FrostSurface,
    surfaceContainer = FrostCard,
    surfaceContainerHigh = FrostCardElevated,
    outline = OutlineLight,
    error = Color(0xFFE11D48),
    onError = Color.White,
)

val NeonShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NeonPuzzleTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) NeonDarkColorScheme else CyberLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = NeonTypography,
        shapes = NeonShapes,
        content = content
    )
}
