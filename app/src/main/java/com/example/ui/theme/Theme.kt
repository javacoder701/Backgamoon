package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LuxuryDarkColorScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = ObsidianWalnut,
    primaryContainer = MahoganyContainer,
    onPrimaryContainer = WarmGoldLight,
    secondary = EmeraldBaize,
    onSecondary = IvoryText,
    secondaryContainer = Color(0xFF144230),
    onSecondaryContainer = Color(0xFFA8E6CE),
    tertiary = AmberGlow,
    onTertiary = ObsidianWalnut,
    background = ObsidianWalnut,
    onBackground = IvoryText,
    surface = EspressoSurface,
    onSurface = IvoryText,
    surfaceVariant = MahoganyContainer,
    onSurfaceVariant = WarmSandText,
    surfaceContainerLowest = Color(0xFF0B0908),
    surfaceContainerLow = EspressoSurface,
    surfaceContainer = MahoganyContainer,
    surfaceContainerHigh = ElevatedBronze,
    outline = HairlineGold,
    outlineVariant = HairlineWarm,
    error = RubyCrimson,
    onError = IvoryText
)

private val LuxuryLightColorScheme = lightColorScheme(
    primary = DeepGoldDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3E4BA),
    onPrimaryContainer = Color(0xFF2B1E05),
    secondary = EmeraldBaize,
    onSecondary = Color.White,
    background = Color(0xFFF7F2EA),
    onBackground = Color(0xFF1E1712),
    surface = Color(0xFFFAF6F0),
    onSurface = Color(0xFF1E1712),
    surfaceVariant = Color(0xFFEBE1D3),
    onSurfaceVariant = Color(0xFF54463A),
    outline = Color(0xFFD0C2AF),
    error = RubyCrimson,
    onError = Color.White
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BackgammonTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) LuxuryDarkColorScheme else LuxuryLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
