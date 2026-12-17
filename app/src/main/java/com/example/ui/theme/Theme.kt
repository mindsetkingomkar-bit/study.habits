package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val ObsidianColorScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = ObsidianBackground,
    primaryContainer = RoyalGoldDim,
    onPrimaryContainer = RoyalGoldSoft,
    secondary = ElectricEmerald,
    onSecondary = ObsidianBackground,
    secondaryContainer = DeepEmeraldPower,
    onSecondaryContainer = TextPrimary,
    tertiary = BorderGold,
    onTertiary = ObsidianBackground,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = GlassCardBackground,
    onSurfaceVariant = TextSecondary,
    outline = BorderSlate,
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = CrimsonDark,
    onErrorContainer = TextPrimary
)

private val SupremeObsidianColorScheme = ObsidianColorScheme.copy(
    primary = NeonGoldSupreme,
    tertiary = NeonGoldSupreme
)

val SankalpShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SankalpFocusTheme(
    supremeGoldUnlocked: Boolean = false,
    content: @Composable () -> Unit
) {
    val scheme = if (supremeGoldUnlocked) SupremeObsidianColorScheme else ObsidianColorScheme
    MaterialTheme(
        colorScheme = scheme,
        typography = SankalpTypography,
        shapes = SankalpShapes,
        content = content
    )
}
