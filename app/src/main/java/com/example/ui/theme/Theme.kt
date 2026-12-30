package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AetherPalette(
    val isDark: Boolean,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val backdrop: Color,
    val glass: Color,
    val glassStrong: Color,
    val glassChip: Color,
    val glassBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val scrimTop: Color,
    val scrimBottom: Color,
    val heroText: Color,
    val heroSubText: Color,
    val danger: Color,
    val folderDisc: Color,
    val searchPillBg: Color,
)

val LocalAetherPalette = staticCompositionLocalOf {
    AetherPalette(
        isDark = false,
        accent = AccentOption.PIXEL_BLUE.primaryLight,
        onAccent = Color.White,
        accentSoft = AccentOption.PIXEL_BLUE.softLight,
        backdrop = PixelLightCanvas,
        glass = PixelLightSurfaceContainer,
        glassStrong = PixelLightSurface,
        glassChip = PixelLightSurfaceHigh,
        glassBorder = PixelLightOutline,
        textPrimary = PixelLightTextPrimary,
        textSecondary = PixelLightTextSecondary,
        textMuted = PixelLightTextMuted,
        scrimTop = Color(0x18FFFFFF),
        scrimBottom = Color(0x33FFFFFF),
        heroText = Color(0xFF1F1F1F),
        heroSubText = Color(0xCC3C4043),
        danger = Color(0xFFB3261E),
        folderDisc = Color(0xCCFFFFFF),
        searchPillBg = Color(0xF5F0F4F9),
    )
}

private val PixelShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun AetherTheme(
    darkTheme: Boolean = false,
    accentOption: AccentOption = AccentOption.PIXEL_BLUE,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) {
        AetherPalette(
            isDark = true,
            accent = accentOption.primaryDark,
            onAccent = accentOption.onAccentDark,
            accentSoft = accentOption.softDark,
            backdrop = PixelDarkCanvas,
            glass = PixelDarkSurface,
            glassStrong = PixelDarkSurfaceContainer,
            glassChip = PixelDarkSurfaceHigh,
            glassBorder = Color(0x28FFFFFF),
            textPrimary = PixelDarkTextPrimary,
            textSecondary = PixelDarkTextSecondary,
            textMuted = PixelDarkTextMuted,
            scrimTop = Color(0x40000000),
            scrimBottom = Color(0x66000000),
            heroText = Color(0xFFF3F4F6),
            heroSubText = Color(0xCCE0E2E7),
            danger = Color(0xFFF2B8B5),
            folderDisc = Color(0xCC282A2C),
            searchPillBg = Color(0xF2282A2C),
        )
    } else {
        AetherPalette(
            isDark = false,
            accent = accentOption.primaryLight,
            onAccent = accentOption.onAccentLight,
            accentSoft = accentOption.softLight,
            backdrop = PixelLightCanvas,
            glass = PixelLightSurfaceContainer.copy(alpha = 0.94f),
            glassStrong = PixelLightSurface,
            glassChip = PixelLightSurfaceHigh,
            glassBorder = PixelLightOutline,
            textPrimary = PixelLightTextPrimary,
            textSecondary = PixelLightTextSecondary,
            textMuted = PixelLightTextMuted,
            scrimTop = Color(0x22FFFFFF),
            scrimBottom = Color(0x38FFFFFF),
            heroText = Color(0xFF1F1F1F),
            heroSubText = Color(0xD93C4043),
            danger = Color(0xFFB3261E),
            folderDisc = Color(0xD9F0F4F9),
            searchPillBg = Color(0xF7FFFFFF),
        )
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.accent,
            secondary = palette.textSecondary,
            background = palette.backdrop,
            onBackground = palette.textPrimary,
            surface = PixelDarkSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = PixelDarkSurfaceContainer,
            onSurfaceVariant = palette.textSecondary,
            outline = PixelDarkOutline,
            error = palette.danger,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.accent,
            secondary = palette.textSecondary,
            background = palette.backdrop,
            onBackground = palette.textPrimary,
            surface = PixelLightSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = PixelLightSurfaceContainer,
            onSurfaceVariant = palette.textSecondary,
            outline = PixelLightOutline,
            error = palette.danger,
        )
    }

    CompositionLocalProvider(LocalAetherPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AetherTypography,
            shapes = PixelShapes,
            content = content
        )
    }
}

object AetherColors {
    val palette: AetherPalette
        @Composable get() = LocalAetherPalette.current
}
