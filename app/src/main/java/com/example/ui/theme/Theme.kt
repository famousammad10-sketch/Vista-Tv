package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class VistaTokens(
    val preset: TvThemePreset,
    val glassSurface: Color,
    val glassBorder: Color,
    val focusRing: Color,
    val heroScrimStart: Color,
    val heroScrimEnd: Color,
    val successAccent: Color,
    val warningAccent: Color
)

val LocalVistaTokens = staticCompositionLocalOf {
    VistaTokens(
        preset = TvThemePreset.OBSIDIAN,
        glassSurface = Color(0xCC121A2B),
        glassBorder = Color(0x33FFFFFF),
        focusRing = Color(0xFFF59E0B),
        heroScrimStart = Color(0xEB080C16),
        heroScrimEnd = Color(0x40080C16),
        successAccent = Color(0xFF34D399),
        warningAccent = Color(0xFFFBBF24)
    )
}

private val VistaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VistaTvTheme(
    themePreset: TvThemePreset = TvThemePreset.OBSIDIAN,
    content: @Composable () -> Unit
) {
    val colorScheme = themePreset.toColorScheme()
    val tokens = when (themePreset) {
        TvThemePreset.LIQUID_GLASS -> VistaTokens(
            preset = themePreset,
            glassSurface = Color(0x881C1C22),
            glassBorder = Color.White.copy(alpha = 0.22f),
            focusRing = Color.White,
            heroScrimStart = Color(0xF00C0C0E),
            heroScrimEnd = Color(0x1F0C0C0E),
            successAccent = Color(0xFF30D158),
            warningAccent = Color(0xFFFFD60A)
        )
        TvThemePreset.FROST_LIGHT -> VistaTokens(
            preset = themePreset,
            glassSurface = Color(0xCCFFFFFF),
            glassBorder = Color.Black.copy(alpha = 0.08f),
            focusRing = colorScheme.primary,
            heroScrimStart = Color(0xF0F5F5F7),
            heroScrimEnd = Color(0x26F5F5F7),
            successAccent = Color(0xFF28CD41),
            warningAccent = Color(0xFFFF9500)
        )
        TvThemePreset.OLED_PURE -> VistaTokens(
            preset = themePreset,
            glassSurface = Color(0xD90E0E0E),
            glassBorder = Color.White.copy(alpha = 0.16f),
            focusRing = colorScheme.primary,
            heroScrimStart = Color(0xFA000000),
            heroScrimEnd = Color(0x22000000),
            successAccent = Color(0xFF34D399),
            warningAccent = Color(0xFFFBBF24)
        )
        else -> if (themePreset.isLight) {
            VistaTokens(
                preset = themePreset,
                glassSurface = colorScheme.surface.copy(alpha = 0.88f),
                glassBorder = colorScheme.outlineVariant.copy(alpha = 0.9f),
                focusRing = colorScheme.primary,
                heroScrimStart = colorScheme.background.copy(alpha = 0.92f),
                heroScrimEnd = colorScheme.background.copy(alpha = 0.25f),
                successAccent = Color(0xFF059669),
                warningAccent = Color(0xFFD97706)
            )
        } else {
            VistaTokens(
                preset = themePreset,
                glassSurface = colorScheme.surfaceContainer.copy(alpha = 0.82f),
                glassBorder = Color.White.copy(alpha = 0.14f),
                focusRing = colorScheme.primary,
                heroScrimStart = colorScheme.background.copy(alpha = 0.94f),
                heroScrimEnd = colorScheme.background.copy(alpha = 0.18f),
                successAccent = Color(0xFF34D399),
                warningAccent = Color(0xFFFBBF24)
            )
        }
    }

    CompositionLocalProvider(LocalVistaTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = VistaShapes,
            content = content
        )
    }
}
