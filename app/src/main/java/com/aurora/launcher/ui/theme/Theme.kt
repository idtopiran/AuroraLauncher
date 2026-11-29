package com.aurora.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Palette tuned to sit on top of a wallpaper (light text, glassy surfaces).
private val Ink = Color(0xFF0B0B0F)
private val Accent = Color(0xFF4C8DFF)
private val AccentSoft = Color(0xFF9CC0FF)
private val OnWallpaper = Color(0xFFFFFFFF)

private val AuroraColors = darkColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    secondary = AccentSoft,
    background = Ink,
    onBackground = OnWallpaper,
    surface = Ink,
    onSurface = OnWallpaper
)

private val AuroraTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Light,
        fontSize = 64.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp
    )
)

/**
 * A launcher is always rendered over the wallpaper, so we force the dark scheme
 * regardless of the system setting for consistent, readable contrast.
 */
@Composable
fun AuroraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AuroraColors,
        typography = AuroraTypography,
        content = content
    )
}
