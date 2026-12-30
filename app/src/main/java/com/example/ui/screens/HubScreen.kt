package com.example.ui.screens

import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppItem
import com.example.ui.LauncherUiState
import com.example.ui.components.AppIconView
import com.example.ui.components.GlassCard
import com.example.ui.components.QuickDock
import com.example.ui.theme.AetherColors
import com.example.ui.theme.DmSans
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Clean Google Pixel secondary Home page featuring Material You widgets:
 * - Material You Digital Clock widget
 * - Pixel-style Battery & Device Status pill widgets
 * - Quick System Toggles widget
 * - Most Used circular apps widget
 * - Shared Pixel Dock & bottom Search pill
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HubScreen(
    state: LauncherUiState,
    loadIcon: suspend (String) -> ImageBitmap?,
    getCachedIcon: (String) -> ImageBitmap?,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onBackToHome: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCamera: () -> Unit,
    onClockClick: () -> Unit,
    onOpenSystemSetting: (String) -> Unit,
    onOpenDefaultHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherColors.palette
    val pulse = state.pulse
    val timeParts = remember(state.timeTickMillis, state.settings.use24HourClock) {
        val date = Date(state.timeTickMillis)
        val hourPattern = if (state.settings.use24HourClock) "HH:mm" else "h:mm"
        val time = SimpleDateFormat(hourPattern, Locale.getDefault()).format(date)
        val fullDate = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(date)
        time to fullDate
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Iconic Pixel Material You Clock Widget (large pill card)
            item(key = "pixel_clock_widget") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(36.dp))
                        .background(palette.accentSoft)
                        .clickable(onClick = onClockClick)
                        .padding(horizontal = 26.dp, vertical = 24.dp),
                ) {
                    Column {
                        Text(
                            text = timeParts.first,
                            fontFamily = DmSans,
                            fontWeight = FontWeight.Medium,
                            fontSize = 56.sp,
                            lineHeight = 58.sp,
                            letterSpacing = (-1.5).sp,
                            color = if (palette.isDark) palette.accent else palette.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = timeParts.second,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textSecondary,
                        )
                    }
                }
            }

            // Default home shortcut banner if not yet set
            if (!state.isDefaultLauncher) {
                item(key = "default_home_widget") {
                    GlassCard(
                        shape = RoundedCornerShape(24.dp),
                        strong = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenDefaultHome)
                            .testTag("set_default_home_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Home,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Set as default home app",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = "Tap to open Home role settings",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }
            }

            // Pixel Battery Widget
            item(key = "battery_widget") {
                GlassCard(
                    shape = RoundedCornerShape(28.dp),
                    strong = true,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = if (pulse.isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                                    contentDescription = "Battery",
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = if (pulse.isCharging) "This phone · Charging" else "This phone",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                )
                            }
                            Text(
                                text = "${pulse.batteryPercent}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accent,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(palette.glassChip)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((pulse.batteryPercent / 100f).coerceIn(0.03f, 1f))
                                    .clip(CircleShape)
                                    .background(palette.accent)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CompactMetricPill(
                                icon = Icons.Outlined.Memory,
                                label = "RAM",
                                value = "${formatGb(pulse.ramUsedBytes)} / ${formatGb(pulse.ramTotalBytes)}",
                                modifier = Modifier.weight(1f),
                            )
                            CompactMetricPill(
                                icon = Icons.Outlined.Storage,
                                label = "Storage",
                                value = "${formatGb(pulse.storageUsedBytes)} used",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Quick Settings shortcuts row
            item(key = "quick_settings_widget") {
                GlassCard(
                    shape = RoundedCornerShape(28.dp),
                    strong = true,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        QuickSettingDot(Icons.Outlined.Wifi, "Wi-Fi") { onOpenSystemSetting(Settings.ACTION_WIFI_SETTINGS) }
                        QuickSettingDot(Icons.Outlined.Bluetooth, "Bluetooth") { onOpenSystemSetting(Settings.ACTION_BLUETOOTH_SETTINGS) }
                        QuickSettingDot(Icons.Outlined.Brightness6, "Display") { onOpenSystemSetting(Settings.ACTION_DISPLAY_SETTINGS) }
                        QuickSettingDot(Icons.Outlined.VolumeUp, "Sound") { onOpenSystemSetting(Settings.ACTION_SOUND_SETTINGS) }
                    }
                }
            }

            // Most Used / Recent Apps Widget
            val displayApps = if (state.frequentApps.isNotEmpty()) state.frequentApps.take(4) else state.recentApps.take(4)
            if (displayApps.isNotEmpty()) {
                item(key = "frequent_widget") {
                    GlassCard(
                        shape = RoundedCornerShape(28.dp),
                        strong = true,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = if (state.frequentApps.isNotEmpty()) "Most used" else "Recently installed",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                displayApps.forEach { app ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .combinedClickable(
                                                onClick = { onAppClick(app) },
                                                onLongClick = { onAppLongClick(app) },
                                            )
                                            .padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        AppIconView(
                                            app = app,
                                            iconShape = state.settings.iconShape,
                                            monochrome = state.settings.monochromeIcons,
                                            size = 48.dp,
                                            loadIcon = loadIcon,
                                            getCachedIcon = getCachedIcon,
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = app.displayLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactMetricPill(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val palette = AetherColors.palette
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.glassChip)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = label, tint = palette.accent, modifier = Modifier.size(16.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            Text(value, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun QuickSettingDot(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val palette = AetherColors.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = palette.accent, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            maxLines = 1,
        )
    }
}

private fun formatGb(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
    return String.format(Locale.getDefault(), "%.1fG", gb)
}
