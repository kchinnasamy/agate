package com.lazydevs.gravel.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Gravel's own palette: slate blue (the icon), warm sand, and moss. Hand-tuned Material 3 tones so
// the app looks the same on every phone instead of inheriting wallpaper colours.
private val Light = lightColorScheme(
    primary = Color(0xFF3B5B7A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3E4F8),
    onPrimaryContainer = Color(0xFF0B1D30),
    secondary = Color(0xFF6E5B4C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF4E1D1),
    onSecondaryContainer = Color(0xFF26190D),
    tertiary = Color(0xFF4F6B45),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD1EAC3),
    onTertiaryContainer = Color(0xFF0D2007),
    background = Color(0xFFF8F9FB),
    onBackground = Color(0xFF191C20),
    surface = Color(0xFFF8F9FB),
    onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFDEE3EA),
    onSurfaceVariant = Color(0xFF434750),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F4F7),
    surfaceContainer = Color(0xFFECEEF2),
    surfaceContainerHigh = Color(0xFFE6E9EE),
    surfaceContainerHighest = Color(0xFFE0E3E9),
    outline = Color(0xFF737780),
    outlineVariant = Color(0xFFC3C7D0),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFA6C8EC),
    onPrimary = Color(0xFF0A3350),
    primaryContainer = Color(0xFF244A69),
    onPrimaryContainer = Color(0xFFD3E4F8),
    secondary = Color(0xFFD9C3B0),
    onSecondary = Color(0xFF3C2D1F),
    secondaryContainer = Color(0xFF554434),
    onSecondaryContainer = Color(0xFFF4E1D1),
    tertiary = Color(0xFFB5D4A6),
    onTertiary = Color(0xFF223B1A),
    tertiaryContainer = Color(0xFF37522F),
    onTertiaryContainer = Color(0xFFD1EAC3),
    background = Color(0xFF111418),
    onBackground = Color(0xFFE1E2E8),
    surface = Color(0xFF111418),
    onSurface = Color(0xFFE1E2E8),
    surfaceVariant = Color(0xFF434750),
    onSurfaceVariant = Color(0xFFC3C7D0),
    surfaceContainerLowest = Color(0xFF0C0F12),
    surfaceContainerLow = Color(0xFF191C20),
    surfaceContainer = Color(0xFF1D2024),
    surfaceContainerHigh = Color(0xFF272A2F),
    surfaceContainerHighest = Color(0xFF32353A),
    outline = Color(0xFF8D9199),
    outlineVariant = Color(0xFF434750),
)

/** Semantic colours that Material 3 does not name. */
object GravelColors {
    val connected: Color @Composable get() = if (isSystemInDarkTheme()) Color(0xFF8BD17C) else Color(0xFF2E7D32)
    val attention: Color @Composable get() = if (isSystemInDarkTheme()) Color(0xFFFFC46B) else Color(0xFFB26A00)
}

@Composable
fun GravelTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
