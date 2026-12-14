package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val BlendyColorScheme = lightColorScheme(
    primary = BlendyBerryDeep,
    onPrimary = PureWhite,
    primaryContainer = BerryBackdrop,
    onPrimaryContainer = BlendyInk,
    secondary = BlendyKiwiDeep,
    onSecondary = PureWhite,
    secondaryContainer = KiwiBackdrop,
    onSecondaryContainer = BlendyInk,
    tertiary = BlendyStrawberryDeep,
    onTertiary = PureWhite,
    tertiaryContainer = StrawberryBackdrop,
    onTertiaryContainer = BlendyInk,
    background = BerryBackdrop,
    onBackground = PureWhite,
    surface = BlendySheetSurface,
    onSurface = BlendyInk,
    surfaceVariant = BlendySheetSurfaceVariant,
    onSurfaceVariant = BlendyInkMuted
)

@Composable
fun BlendyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BlendyColorScheme,
        typography = BlendyTypography,
        content = content
    )
}
