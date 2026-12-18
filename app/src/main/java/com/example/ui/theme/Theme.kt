package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = PureWhiteSurface,
    primaryContainer = SoftSageContainer,
    onPrimaryContainer = OnSoftSage,
    secondary = SolarAmber,
    onSecondary = PureWhiteSurface,
    secondaryContainer = SolarAmberContainer,
    onSecondaryContainer = OnSolarAmber,
    tertiary = SkyCleanTeal,
    onTertiary = PureWhiteSurface,
    tertiaryContainer = SkyTealContainer,
    onTertiaryContainer = OnSkyTeal,
    background = CreamCanvas,
    onBackground = DeepForestText,
    surface = PureWhiteSurface,
    onSurface = DeepForestText,
    surfaceVariant = SageSurfaceVariant,
    onSurfaceVariant = MutedPineText,
    outline = OutlineSage,
    error = DangerRed,
    onError = PureWhiteSurface,
    errorContainer = DangerRedBg
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkOnEmerald,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = SoftSageContainer,
    secondary = SolarAmber,
    onSecondary = OnSolarAmber,
    secondaryContainer = Color(0xFF452704),
    onSecondaryContainer = SolarAmberContainer,
    tertiary = SkyTealContainer,
    onTertiary = OnSkyTeal,
    background = DarkSageCanvas,
    onBackground = DarkLightText,
    surface = DarkPineSurface,
    onSurface = DarkLightText,
    surfaceVariant = DarkPineSurfaceHigh,
    onSurfaceVariant = DarkMutedText,
    outline = Color(0xFF314940),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun GreenCollarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
