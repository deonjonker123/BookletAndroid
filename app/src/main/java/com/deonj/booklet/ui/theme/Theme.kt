package com.deonj.booklet.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val BookletColorScheme = darkColorScheme(
    primary = BookletColors.Accent,
    onPrimary = BookletColors.TextInverse,
    primaryContainer = BookletColors.AccentBg,
    onPrimaryContainer = BookletColors.Accent,
    secondary = BookletColors.AccentDim,
    onSecondary = BookletColors.TextInverse,
    background = BookletColors.Bg,
    onBackground = BookletColors.TextPrimary,
    surface = BookletColors.Bg,
    onSurface = BookletColors.TextPrimary,
    surfaceVariant = BookletColors.BgPanelAlt,
    onSurfaceVariant = BookletColors.TextSecondary,
    surfaceContainerLowest = BookletColors.Bg,
    surfaceContainerLow = BookletColors.BgSidebar,
    surfaceContainer = BookletColors.BgPanel,
    surfaceContainerHigh = BookletColors.BgPanelAlt,
    surfaceContainerHighest = BookletColors.BgInput,
    outline = BookletColors.BorderLight,
    outlineVariant = BookletColors.Border,
    error = BookletColors.Negative,
    onError = BookletColors.TextInverse,
    scrim = BookletColors.Scrim,
)

private val SquareShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookletTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BookletColorScheme,
        typography = BookletTypography,
        shapes = SquareShapes,
    ) {
        CompositionLocalProvider(LocalRippleConfiguration provides null, content = content)
    }
}