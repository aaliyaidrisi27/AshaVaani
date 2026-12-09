package com.example.ashavaani.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Fixed brand palette. Dynamic color and dark mode are intentionally off so the
 * app looks the same on every device (docs/DESIGN.md).
 */
private val LightColorScheme = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = Color.White,
    primaryContainer = BrandPrimaryContainer,
    onPrimaryContainer = BrandOnBackground,
    secondary = BrandPrimary,
    onSecondary = Color.White,
    secondaryContainer = BrandPrimaryContainer,
    onSecondaryContainer = BrandOnBackground,
    tertiary = BrandPrimary,
    onTertiary = Color.White,
    background = BrandBackground,
    onBackground = BrandOnBackground,
    surface = BrandSurface,
    onSurface = BrandOnBackground,
    surfaceVariant = BrandPrimaryContainer,
    onSurfaceVariant = BrandOnBackground,
    error = RiskRed,
    onError = Color.White
)

@Composable
fun ASHAVaaniTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = AppTypography,
        content = content
    )
}
