package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
    val shape = remember(iconShape) { iconShape.toComposeShape() }
    var bitmap by remember(app.packageName) { mutableStateOf(getCachedIcon(app.packageName)) }

    LaunchedEffect(app.packageName) {
        if (bitmap == null) {
            bitmap = loadIcon(app.packageName)
        }
    }

    // Authentic Pixel Material You Themed Icon filter (desaturates inside tonal primaryContainer disc)
    val themedFilter = remember(monochrome) {
        if (monochrome) {
            val matrix = ColorMatrix().apply { setToSaturation(0f) }
            ColorFilter.colorMatrix(matrix)
        } else {
            null
        }
    }

    val containerBg = if (monochrome) palette.accentSoft else Color.White.copy(alpha = 0.96f)

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = if (monochrome) 0.dp else 1.5.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = 0.14f),
            )
            .clip(shape)
            .background(containerBg),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(targetState = bitmap, label = "app_icon_fade") { icon ->
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = app.displayLabel,
                    contentScale = ContentScale.Crop,
                    colorFilter = themedFilter,
                    alpha = if (monochrome) 0.85f else 1f,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (monochrome) Modifier.padding(2.dp).clip(shape) else Modifier)
                )
            } else {
                Surface(
                    shape = shape,
                    color = palette.accentSoft,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = app.displayLabel.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accent
                        )
                    }
                }
            }
        }
    }
}
