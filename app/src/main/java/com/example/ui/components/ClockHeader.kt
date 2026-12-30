package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClockStyle
import com.example.data.DevicePulse
import com.example.ui.theme.AetherColors
import com.example.ui.theme.DmSans
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Iconic Google Pixel "At a Glance" header widget floating cleanly over the wallpaper.
 */
@Composable
fun ClockHeader(
    timeTickMillis: Long,
    clockStyle: ClockStyle,
    use24Hour: Boolean,
    pulse: DevicePulse,
    onClockClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherColors.palette
    val textShadow = remember(palette.isDark) {
        if (palette.isDark) {
            Shadow(color = Color.Black.copy(alpha = 0.45f), offset = Offset(0f, 1.5f), blurRadius = 6f)
        } else {
            Shadow(color = Color.White.copy(alpha = 0.4f), offset = Offset(0f, 1f), blurRadius = 4f)
        }
    }

    val formatted = remember(timeTickMillis, use24Hour) {
        val date = Date(timeTickMillis)
        val atAGlanceDate = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(date)
        val hourPattern = if (use24Hour) "HH" else "h"
        val timeText = SimpleDateFormat("$hourPattern:mm", Locale.getDefault()).format(date)
        val amPm = if (use24Hour) "" else SimpleDateFormat("a", Locale.getDefault()).format(date)
        val fullDay = SimpleDateFormat("EEEE", Locale.getDefault()).format(date)
        PixelClockParts(atAGlanceDate, timeText, amPm, fullDay)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClockClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag("home_clock"),
    ) {
        // Primary Pixel At a Glance date line
        if (clockStyle == ClockStyle.STACKED) {
            Text(
                text = formatted.timeText + if (formatted.amPm.isNotEmpty()) " ${formatted.amPm}" else "",
                fontFamily = DmSans,
                fontWeight = FontWeight.Normal,
                fontSize = 54.sp,
                lineHeight = 56.sp,
                letterSpacing = (-1.2).sp,
                color = palette.heroText,
                style = MaterialTheme.typography.displayLarge.copy(shadow = textShadow),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = formatted.atAGlanceDate,
                    style = MaterialTheme.typography.titleMedium.copy(shadow = textShadow),
                    color = palette.heroText,
                )
                Text(
                    text = "·",
                    color = palette.heroSubText,
                )
                BatteryStatusInline(pulse = pulse, textShadow = textShadow)
            }
        } else {
            Text(
                text = formatted.atAGlanceDate,
                fontFamily = DmSans,
                fontWeight = FontWeight.Normal,
                fontSize = 23.sp,
                lineHeight = 28.sp,
                color = palette.heroText,
                style = MaterialTheme.typography.headlineLarge.copy(shadow = textShadow),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BatteryStatusInline(pulse = pulse, textShadow = textShadow)
                if (clockStyle == ClockStyle.EDITORIAL) {
                    Text(
                        text = "·  ${formatted.timeText}",
                        style = MaterialTheme.typography.bodyMedium.copy(shadow = textShadow),
                        color = palette.heroSubText,
                    )
                }
            }
        }
    }
}

@Composable
private fun BatteryStatusInline(
    pulse: DevicePulse,
    textShadow: Shadow,
) {
    val palette = AetherColors.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (pulse.isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
            contentDescription = if (pulse.isCharging) "Charging" else "Battery",
            tint = palette.heroSubText,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = if (pulse.isCharging) "Charging · ${pulse.batteryPercent}%" else "${pulse.batteryPercent}%",
            style = MaterialTheme.typography.bodyMedium.copy(shadow = textShadow),
            color = palette.heroSubText,
        )
    }
}

private data class PixelClockParts(
    val atAGlanceDate: String,
    val timeText: String,
    val amPm: String,
    val fullDay: String,
)
