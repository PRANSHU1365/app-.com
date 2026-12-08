package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = RoyalIndigo,
    onPrimary = PureWhite,
    primaryContainer = SoftIndigoContainer,
    onPrimaryContainer = DeepIndigo,
    secondary = ElectricCobalt,
    onSecondary = PureWhite,
    secondaryContainer = SoftBlueContainer,
    onSecondaryContainer = ElectricCobalt,
    tertiary = DeepPlum,
    onTertiary = PureWhite,
    tertiaryContainer = SoftPlumContainer,
    onTertiaryContainer = DeepPlum,
    background = PureWhite,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SubtleSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = AlabasterSurface,
    surfaceContainer = SubtleSurfaceVariant,
    surfaceContainerHigh = Color(0xFFE8ECF7),
    outline = InkMuted,
    outlineVariant = CrispBorder,
    error = CrimsonError,
    onError = PureWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonError
)

private val DarkColorScheme = darkColorScheme(
    primary = LuminousIndigo,
    onPrimary = ObsidianBg,
    primaryContainer = Color(0xFF27265A),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = BrightSkyBlue,
    onSecondary = ObsidianBg,
    secondaryContainer = Color(0xFF172B4D),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = SoftViolet,
    onTertiary = ObsidianBg,
    tertiaryContainer = Color(0xFF3B1F6E),
    onTertiaryContainer = Color(0xFFEDE9FE),
    background = ObsidianBg,
    onBackground = DarkTextPrimary,
    surface = SlateSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = ElevatedSlate,
    surfaceContainerHigh = Color(0xFF232E4A),
    outline = Color(0xFF64748B),
    outlineVariant = DarkBorder,
    error = Color(0xFFF87171),
    onError = ObsidianBg,
    errorContainer = Color(0xFF451212),
    onErrorContainer = Color(0xFFFECACA)
)

@Composable
fun LocalProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = LocalProTypography,
        content = content
    )
}
