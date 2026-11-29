package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ReSelfDarkColorScheme = darkColorScheme(
    primary = NothingRed,
    onPrimary = TextPrimary,
    primaryContainer = NothingRedMuted,
    onPrimaryContainer = TextPrimary,
    secondary = TextPrimary,
    onSecondary = PureBlack,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = TextSecondary,
    onTertiary = PureBlack,
    background = PureBlack,
    onBackground = TextPrimary,
    surface = PureBlack,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceDark,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = PureBlack,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceElevated,
    outline = OutlineSubtle,
    outlineVariant = OutlineSubtle,
    error = NothingRed,
    onError = TextPrimary
)

private val ReSelfShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ReSelfTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ReSelfDarkColorScheme,
        typography = ReSelfTypography,
        shapes = ReSelfShapes,
        content = content
    )
}
