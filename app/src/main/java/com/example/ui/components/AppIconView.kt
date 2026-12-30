package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AppItem
import com.example.data.IconShapeOption
import com.example.ui.theme.AetherColors

val LocalIconPackVersion = staticCompositionLocalOf { 0 }
val LocalIconPackActive = staticCompositionLocalOf { false }

private val DesaturatedColorFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply { setToSaturation(0f) }
)

fun IconShapeOption.toComposeShape(): Shape = when (this) {
    IconShapeOption.CIRCLE -> CircleShape
    IconShapeOption.SQUIRCLE -> RoundedCornerShape(percent = 28)
    IconShapeOption.ROUNDED -> RoundedCornerShape(percent = 22)
    IconShapeOption.TEARDROP -> RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomEndPercent = 14,
        bottomStartPercent = 50,
    )
}

/**
 * High-performance app icon renderer:
 * - Zero Crossfade layers and zero per-icon GPU shadows for silky 60/120fps scrolling
 * - Reuses pre-warmed LRU ImageBitmap cache immediately on first composition
 * - Automatically refreshes when an icon pack is applied or removed
 */
@Composable
fun AppIconView(
    app: AppItem,
    iconShape: IconShapeOption,
    monochrome: Boolean,
    size: Dp,
    loadIcon: suspend (String) -> ImageBitmap?,
    getCachedIcon: (String) -> ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    val palette = AetherColors.palette
    val packVersion = LocalIconPackVersion.current
    val packActive = LocalIconPackActive.current
    val shape = remember(iconShape) { iconShape.toComposeShape() }
    var bitmap by remember(app.packageName, packVersion) {
        mutableStateOf(getCachedIcon(app.packageName))
    }

    if (bitmap == null) {
        LaunchedEffect(app.packageName, packVersion) {
            bitmap = loadIcon(app.packageName)
        }
    }

    val usePackStyle = packActive && !monochrome
    val containerBg = when {
        usePackStyle -> Color.Transparent
        monochrome -> palette.accentSoft
        else -> Color.White.copy(alpha = 0.94f)
    }
    val icon = bitmap

    Box(
        modifier = modifier
            .size(size)
            .then(if (usePackStyle) Modifier else Modifier.clip(shape).background(containerBg)),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = app.displayLabel,
                contentScale = if (usePackStyle) ContentScale.Fit else ContentScale.Crop,
                colorFilter = if (monochrome) DesaturatedColorFilter else null,
                alpha = if (monochrome) 0.85f else 1f,
                modifier = if (monochrome) {
                    Modifier.fillMaxSize().padding(2.dp).clip(shape)
                } else {
                    Modifier.fillMaxSize()
                }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = app.displayLabel.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accent
                )
            }
        }
    }
}
