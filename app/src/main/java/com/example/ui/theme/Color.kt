package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Pixel Material You Dark Surfaces
val PixelDarkCanvas = Color(0xFF131314)
val PixelDarkSurface = Color(0xFF1E1F20)
val PixelDarkSurfaceContainer = Color(0xFF282A2C)
val PixelDarkSurfaceHigh = Color(0xFF333537)
val PixelDarkOutline = Color(0xFF444746)
val PixelDarkTextPrimary = Color(0xFFE3E3E3)
val PixelDarkTextSecondary = Color(0xFFC4C7C5)
val PixelDarkTextMuted = Color(0xFF8E918F)

// Pixel Material You Light Surfaces
val PixelLightCanvas = Color(0xFFF8F9FA)
val PixelLightSurface = Color(0xFFFFFFFF)
val PixelLightSurfaceContainer = Color(0xFFF0F4F9)
val PixelLightSurfaceHigh = Color(0xFFE9EEF6)
val PixelLightOutline = Color(0xFFDDE3EA)
val PixelLightTextPrimary = Color(0xFF1F1F1F)
val PixelLightTextSecondary = Color(0xFF444746)
val PixelLightTextMuted = Color(0xFF747775)

// Folder indicator colors (soft Material You tones)
val FolderSwatches = listOf(
    Color(0xFF8AB4F8), // Pixel Blue
    Color(0xFF81C995), // Sage Green
    Color(0xFFFDD663), // Soft Amber
    Color(0xFFF28B82), // Warm Coral
    Color(0xFFC58AF9), // Lavender
    Color(0xFF78D9EC), // Sky Cyan
)

enum class AccentOption(
    val key: String,
    val label: String,
    val primaryDark: Color,
    val primaryLight: Color,
    val softDark: Color,
    val softLight: Color,
    val onAccentDark: Color,
    val onAccentLight: Color,
) {
    PIXEL_BLUE(
        key = "blue",
        label = "Blue",
        primaryDark = Color(0xFFA8C7FA),
        primaryLight = Color(0xFF0B57D0),
        softDark = Color(0xFF0842A0),
        softLight = Color(0xFFD3E3FD),
        onAccentDark = Color(0xFF062E6F),
        onAccentLight = Color.White,
    ),
    SAGE(
        key = "sage",
        label = "Sage",
        primaryDark = Color(0xFF9DD6B2),
        primaryLight = Color(0xFF1E6C41),
        softDark = Color(0xFF164D2F),
        softLight = Color(0xFFCFEFD9),
        onAccentDark = Color(0xFF07381F),
        onAccentLight = Color.White,
    ),
    CLAY(
        key = "clay",
        label = "Clay",
        primaryDark = Color(0xFFF2B8A2),
        primaryLight = Color(0xFF9A4528),
        softDark = Color(0xFF5D2918),
        softLight = Color(0xFFFFDBD0),
        onAccentDark = Color(0xFF3E180B),
        onAccentLight = Color.White,
    ),
    LAVENDER(
        key = "lavender",
        label = "Iris",
        primaryDark = Color(0xFFD0BCFF),
        primaryLight = Color(0xFF6750A4),
        softDark = Color(0xFF4F378B),
        softLight = Color(0xFFEADDFF),
        onAccentDark = Color(0xFF381E72),
        onAccentLight = Color.White,
    ),
    OCEAN(
        key = "ocean",
        label = "Teal",
        primaryDark = Color(0xFF7AD5DF),
        primaryLight = Color(0xFF006874),
        softDark = Color(0xFF004F58),
        softLight = Color(0xFFBCEBF0),
        onAccentDark = Color(0xFF00363D),
        onAccentLight = Color.White,
    );

    companion object {
        fun fromKey(key: String?): AccentOption = when (key) {
            "mint" -> SAGE
            "coral" -> CLAY
            "violet" -> LAVENDER
            "glacier", "blue" -> PIXEL_BLUE
            "amber" -> CLAY
            else -> entries.firstOrNull { it.key == key } ?: PIXEL_BLUE
        }
    }
}
