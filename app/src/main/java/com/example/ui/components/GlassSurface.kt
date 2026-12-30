package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AetherColors

/**
 * Clean Material You tonal surface used across Pixel Launcher sheets, widgets, and modals.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    strong: Boolean = false,
    borderWidth: Dp = 0.dp,
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = AetherColors.palette
    val baseColor = if (strong) palette.glassStrong else palette.glass
    val effectiveBorder = borderColor ?: Color.Transparent

    Column(
        modifier = modifier
            .then(
                if (strong && !palette.isDark) {
                    Modifier.shadow(4.dp, shape, ambientColor = Color.Black.copy(alpha = 0.08f), spotColor = Color.Black.copy(alpha = 0.08f))
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(baseColor)
            .then(
                if (borderWidth > 0.dp && borderColor != null) {
                    Modifier.border(BorderStroke(borderWidth, effectiveBorder), shape)
                } else {
                    Modifier
                }
            ),
        content = content
    )
}

@Composable
fun GlassPill(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(100.dp),
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = AetherColors.palette
    val bg = backgroundColor ?: palette.glassStrong
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .then(
                if (borderColor != null) {
                    Modifier.border(BorderStroke(1.dp, borderColor), shape)
                } else {
                    Modifier
                }
            ),
        content = content
    )
}
