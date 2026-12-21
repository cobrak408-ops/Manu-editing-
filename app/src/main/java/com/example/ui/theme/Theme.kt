package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LumaDarkColorScheme = darkColorScheme(
    primary = AmberAccent,
    onPrimary = OnAmber,
    primaryContainer = AmberContainer,
    onPrimaryContainer = AmberBright,
    secondary = TealInfo,
    onSecondary = ObsidianBg,
    secondaryContainer = StudioCard,
    onSecondaryContainer = IvoryText,
    tertiary = SageSuccess,
    onTertiary = ObsidianBg,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = SageSuccess,
    background = ObsidianBg,
    onBackground = IvoryText,
    surface = StudioSurface,
    onSurface = IvoryText,
    surfaceVariant = StudioElevated,
    onSurfaceVariant = SoftText,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioElevated,
    surfaceContainerHigh = StudioCard,
    surfaceContainerHighest = StudioBorder,
    outline = StudioBorder,
    outlineVariant = ColorOutlineSubtle,
    error = CoralDanger,
    onError = ObsidianBg,
    errorContainer = CoralContainer,
    onErrorContainer = CoralDanger,
)

private val ColorOutlineSubtle get() = androidx.compose.ui.graphics.Color(0xFF252530)

private val LumaLightColorScheme = lightColorScheme(
    primary = AmberContainer,
    onPrimary = LightSurface,
    background = LightBg,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightVariant,
    onSurfaceVariant = LightInk,
)

private val LumaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun LumaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) LumaDarkColorScheme else LumaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = LumaShapes,
        content = content,
    )
}
