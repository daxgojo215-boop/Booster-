package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ApexDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnCyan,
    primaryContainer = CyanGlow,
    onPrimaryContainer = ElectricCyan,
    secondary = HyperLime,
    onSecondary = OnLime,
    secondaryContainer = LimeGlow,
    onSecondaryContainer = HyperLime,
    tertiary = PlasmaAmber,
    onTertiary = ObsidianVoid,
    tertiaryContainer = AmberGlow,
    onTertiaryContainer = PlasmaAmber,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = GunmetalCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = GunmetalCard,
    surfaceContainerHigh = GunmetalElevated,
    surfaceContainerHighest = SteelBorder,
    outline = SteelBorder,
    outlineVariant = SteelBorderBright,
    error = CrimsonAlert,
    onError = TextPrimary,
    errorContainer = CrimsonGlow,
    onErrorContainer = CrimsonAlert,
)

private val ApexShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ApexGpuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ApexDarkColorScheme,
        typography = ApexTypography,
        shapes = ApexShapes,
        content = content,
    )
}
