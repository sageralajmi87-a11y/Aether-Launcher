package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.foundation.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppItem
import com.example.data.ClockStyle
import com.example.data.IconShapeOption
import com.example.data.SwipeDownAction
import com.example.data.ThemeMode
import com.example.data.WallpaperOption
import com.example.data.WallpaperTarget
import com.example.ui.LauncherUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.toComposeShape
import com.example.ui.theme.AccentOption
import com.example.ui.theme.AetherColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsOverlay(
    state: LauncherUiState,
    onClose: () -> Unit,
    onSelectWallpaper: (WallpaperOption) -> Unit,
    onApplySystemWallpaper: (WallpaperOption, WallpaperTarget) -> Unit,
    onCustomWallpaperPicked: (android.net.Uri) -> Unit,
    onWallpaperDimChange: (Float) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (AccentOption) -> Unit,
    onClockStyleChange: (ClockStyle) -> Unit,
    onUse24HourChange: (Boolean) -> Unit,
    onGridColumnsChange: (Int) -> Unit,
    onIconShapeChange: (IconShapeOption) -> Unit,
    onIconScaleChange: (Float) -> Unit,
    onIconPackChange: (String?) -> Unit,
    onMonochromeChange: (Boolean) -> Unit,
    onShowLabelsChange: (Boolean) -> Unit,
    onSwipeDownActionChange: (SwipeDownAction) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onAutoFocusDrawerChange: (Boolean) -> Unit,
    onUnhideApp: (AppItem) -> Unit,
    onOpenDefaultHome: () -> Unit,
    onResetLauncher: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherColors.palette
    val s = state.settings
    var showResetConfirm by remember { mutableStateOf(false) }
    var showWallpaperTargetDialog by remember { mutableStateOf(false) }
    var showIconPackDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) onCustomWallpaperPicked(uri) }
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.backdrop)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Wallpaper & style",
                        style = MaterialTheme.typography.displaySmall,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Home settings & appearance",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.content_desc_close),
                        tint = palette.textPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Live Mini Pixel Home Screen Preview Card
                item(key = "live_preview") {
                    PixelHomePreviewCard(
                        state = state,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Wallpaper picker + Set real device wallpaper button
                item(key = "wallpaper_section") {
                    SectionCard(title = "WALLPAPER") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            items(WallpaperOption.entries) { option ->
                                val selected = s.wallpaper == option
                                val previewRes = option.resId
                                val previewPainter = if (LocalInspectionMode.current && previewRes != null) {
                                    painterResource(previewRes)
                                } else null

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(80.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            if (option == WallpaperOption.CUSTOM) {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            } else {
                                                onSelectWallpaper(option)
                                            }
                                        }
                                        .testTag("wallpaper_${option.key}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(9f / 14f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(palette.glassChip)
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) palette.accent else palette.glassBorder,
                                                shape = RoundedCornerShape(14.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        when {
                                            previewRes != null -> {
                                                AsyncImage(
                                                    model = previewRes,
                                                    contentDescription = option.label,
                                                    placeholder = previewPainter,
                                                    error = previewPainter,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                            option == WallpaperOption.CUSTOM -> {
                                                val file = s.customWallpaperPath?.let { File(it) }?.takeIf { it.exists() }
                                                if (file != null) {
                                                    AsyncImage(
                                                        model = file,
                                                        contentDescription = option.label,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Outlined.PhotoLibrary,
                                                        contentDescription = option.label,
                                                        tint = palette.accent,
                                                        modifier = Modifier.size(24.dp),
                                                    )
                                                }
                                            }
                                            else -> {
                                                Icon(
                                                    imageVector = Icons.Outlined.Wallpaper,
                                                    contentDescription = option.label,
                                                    tint = palette.textSecondary,
                                                    modifier = Modifier.size(24.dp),
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) palette.accent else palette.textSecondary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        if (s.wallpaper != WallpaperOption.SYSTEM) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { showWallpaperTargetDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent,
                                ),
                                shape = RoundedCornerShape(100.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("set_device_wallpaper_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Wallpaper,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Set as device wallpaper")
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Backdrop dim",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = "${(s.wallpaperDim * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                            )
                        }
                        Slider(
                            value = s.wallpaperDim,
                            onValueChange = onWallpaperDimChange,
                            valueRange = 0f..0.7f,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.accent,
                                activeTrackColor = palette.accent,
                                inactiveTrackColor = palette.glassChip,
                            ),
                        )
                    }
                }

                // Color & Theme
                item(key = "theme_section") {
                    SectionCard(title = "COLOR & THEME") {
                        Text(
                            text = "Theme mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = when (s.themeMode) {
                                ThemeMode.SYSTEM -> "Use device theme (follows phone setting)"
                                ThemeMode.LIGHT -> "Always use light mode"
                                ThemeMode.DARK -> "Always use dark mode"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SegmentedOptionRow(
                            options = ThemeMode.entries,
                            selected = s.themeMode,
                            labelFor = { it.label },
                            onSelect = onThemeModeChange,
                            testTagFor = { "theme_mode_${it.key}" },
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AccentOption.entries.forEach { accent ->
                                val selected = s.accent == accent
                                val color = if (palette.isDark) accent.primaryDark else accent.primaryLight
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .border(
                                                width = if (selected) 3.dp else 0.dp,
                                                color = if (selected) palette.textPrimary else Color.Transparent,
                                                shape = CircleShape,
                                            )
                                            .clickable { onAccentChange(accent) }
                                            .testTag("accent_${accent.key}")
                                    )
                                    Text(
                                        text = accent.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) palette.accent else palette.textMuted,
                                    )
                                }
                            }
                        }
                    }
                }

                // App grid & Icons
                item(key = "layout_section") {
                    SectionCard(title = "APP GRID & ICONS") {
                        SegmentedOptionRow(
                            options = listOf(4, 5),
                            selected = s.gridColumns,
                            labelFor = { "$it × 5 Grid" },
                            onSelect = onGridColumnsChange,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Icon size",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = when {
                                    s.iconScale < 0.94f -> "Small"
                                    s.iconScale > 1.06f -> "Large"
                                    else -> "Default"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                            )
                        }
                        Slider(
                            value = s.iconScale,
                            onValueChange = onIconScaleChange,
                            valueRange = 0.85f..1.15f,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.accent,
                                activeTrackColor = palette.accent,
                                inactiveTrackColor = palette.glassChip,
                            ),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Icon shape",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SegmentedOptionRow(
                            options = IconShapeOption.entries,
                            selected = s.iconShape,
                            labelFor = { it.label },
                            onSelect = onIconShapeChange,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val activePackLabel = state.installedIconPacks
                            .firstOrNull { it.packageName == s.iconPackPackage }
                            ?.label ?: if (s.iconPackPackage == null) "System default" else "Custom pack"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showIconPackDialog = true }
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("icon_pack_picker_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GridView,
                                    contentDescription = "Icon pack",
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column {
                                    Text(
                                        text = "Icon pack",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = activePackLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        SwitchRow(
                            title = "Themed icons",
                            subtitle = "Style home icons with Material You tint",
                            checked = s.monochromeIcons,
                            onCheckedChange = onMonochromeChange,
                            testTag = "monochrome_switch",
                        )
                        SwitchRow(
                            title = "Show app labels",
                            subtitle = "Display titles below home screen icons",
                            checked = s.showAppLabels,
                            onCheckedChange = onShowLabelsChange,
                            testTag = "show_labels_switch",
                        )
                    }
                }

                // At a Glance
                item(key = "clock_section") {
                    SectionCard(title = "AT A GLANCE") {
                        SegmentedOptionRow(
                            options = ClockStyle.entries,
                            selected = s.clockStyle,
                            labelFor = { it.label },
                            onSelect = onClockStyleChange,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SwitchRow(
                            title = "24-hour format",
                            subtitle = "Use 24-hour time display",
                            checked = s.use24HourClock,
                            onCheckedChange = onUse24HourChange,
                            testTag = "clock_24h_switch",
                        )
                    }
                }

                // Gestures & Drawer
                item(key = "gestures_section") {
                    SectionCard(title = "GESTURES & DRAWER") {
                        Text(
                            text = "Swipe down on Home",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SegmentedOptionRow(
                            options = SwipeDownAction.entries,
                            selected = s.swipeDownAction,
                            labelFor = { it.label },
                            onSelect = onSwipeDownActionChange,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SwitchRow(
                            title = "Open keyboard in drawer",
                            subtitle = "Auto-focus search when swiping up",
                            checked = s.autoFocusDrawerSearch,
                            onCheckedChange = onAutoFocusDrawerChange,
                            testTag = "drawer_autofocus_switch",
                        )
                        SwitchRow(
                            title = "Haptic feedback",
                            subtitle = "Subtle bounce vibration on touch",
                            checked = s.hapticsEnabled,
                            onCheckedChange = onHapticsChange,
                            testTag = "haptics_switch",
                        )
                    }
                }

                if (state.hiddenApps.isNotEmpty()) {
                    item(key = "hidden_section") {
                        SectionCard(title = "HIDDEN APPS (${state.hiddenApps.size})") {
                            state.hiddenApps.forEach { app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = app.displayLabel,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.textPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = { onUnhideApp(app) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Visibility,
                                            contentDescription = "Unhide ${app.displayLabel}",
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Unhide")
                                    }
                                }
                            }
                        }
                    }
                }

                // System & Reset
                item(key = "system_section") {
                    SectionCard(title = "SYSTEM") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenDefaultHome)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Outlined.Home, null, tint = palette.accent, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (state.isDefaultLauncher) "Aether is your default home" else "Set as default home app",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = "Open Android Home role picker",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showResetConfirm = true }
                                .padding(horizontal = 4.dp)
                                .testTag("reset_launcher_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Outlined.RestartAlt, null, tint = palette.danger, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Reset layout & preferences",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.danger,
                                )
                                Text(
                                    text = "Restores default folders, 4-icon dock, and theme",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }

                item(key = "settings_bottom_pad") {
                    Spacer(modifier = Modifier.navigationBarsPadding().height(20.dp))
                }
            }
        }
    }

    if (showWallpaperTargetDialog) {
        AlertDialog(
            onDismissRequest = { showWallpaperTargetDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Set wallpaper on", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WallpaperTarget.entries.forEach { target ->
                        val icon = when (target) {
                            WallpaperTarget.HOME -> Icons.Outlined.Home
                            WallpaperTarget.LOCK -> Icons.Outlined.Lock
                            WallpaperTarget.BOTH -> Icons.Outlined.Smartphone
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    showWallpaperTargetDialog = false
                                    onApplySystemWallpaper(s.wallpaper, target)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                            Text(
                                text = target.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWallpaperTargetDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Reset Aether?", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Text(
                    "Your custom folders, 4-icon dock, renamed labels, and theme choices will be restored to defaults.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetLauncher()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.danger,
                        contentColor = Color.White,
                    ),
                ) {
                    Text("Reset")
                }
            }
        )
    }

    if (showIconPackDialog) {
        AlertDialog(
            onDismissRequest = { showIconPackDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Icon pack", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val isDefaultSelected = s.iconPackPackage == null
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isDefaultSelected) palette.accentSoft else Color.Transparent)
                            .clickable {
                                showIconPackDialog = false
                                onIconPackChange(null)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("icon_pack_default"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(palette.glassChip),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GridView,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = "System default",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )
                        }
                        if (isDefaultSelected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Selected",
                                tint = palette.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    state.installedIconPacks.forEach { pack ->
                        val selected = s.iconPackPackage == pack.packageName
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) palette.accentSoft else Color.Transparent)
                                .clickable {
                                    showIconPackDialog = false
                                    onIconPackChange(pack.packageName)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("icon_pack_${pack.packageName}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                if (pack.previewIcon != null) {
                                    Image(
                                        bitmap = pack.previewIcon,
                                        contentDescription = pack.label,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(palette.glassChip),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = pack.label.take(1).uppercase(),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.accent,
                                        )
                                    }
                                }
                                Text(
                                    text = pack.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Selected",
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    if (state.installedIconPacks.isEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "No icon packs installed yet. Install any ADW, Nova, or Lawnchair icon pack from the Play Store and it will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showIconPackDialog = false }) {
                    Text("Close")
                }
            },
        )
    }
}

@Composable
private fun PixelHomePreviewCard(
    state: LauncherUiState,
    modifier: Modifier = Modifier,
) {
    val palette = AetherColors.palette
    val s = state.settings
    val iconShape = remember(s.iconShape) { s.iconShape.toComposeShape() }
    val dateLabel = remember(state.timeTickMillis) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(state.timeTickMillis))
    }
    val model: Any? = when {
        s.wallpaper == WallpaperOption.SYSTEM -> null
        s.wallpaper == WallpaperOption.CUSTOM && !s.customWallpaperPath.isNullOrBlank() -> File(s.customWallpaperPath).takeIf { it.exists() }
        else -> s.wallpaper.resId
    }
    val previewPainter = if (LocalInspectionMode.current && model is Int) painterResource(model) else null

    Box(
        modifier = modifier
            .height(210.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(palette.glassChip)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(28.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = "Home preview",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (palette.isDark) Color.Black.copy(alpha = s.wallpaperDim.coerceIn(0f, 0.7f))
                    else Color.White.copy(alpha = (s.wallpaperDim * 0.55f).coerceIn(0f, 0.45f))
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Mini At a Glance preview
            Column {
                Text(
                    text = dateLabel,
                    color = palette.heroText,
                    fontSize = 15.sp,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "${state.pulse.batteryPercent}%",
                    color = palette.heroSubText,
                    fontSize = 11.sp,
                    style = MaterialTheme.typography.labelSmall,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Mini 4-icon Pixel dock preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    val iconColor = if (s.monochromeIcons) palette.accentSoft else palette.accent
                    repeat(4) {
                        Box(
                            modifier = Modifier
                                .size((28f * s.iconScale).dp)
                                .clip(iconShape)
                                .background(iconColor.copy(alpha = if (s.monochromeIcons) 0.95f else 0.85f))
                        )
                    }
                }
                // Mini Pixel bottom search pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(palette.searchPillBg)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val palette = AetherColors.palette
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary,
            modifier = Modifier.padding(start = 4.dp),
        )
        GlassCard(
            shape = RoundedCornerShape(24.dp),
            strong = true,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val palette = AetherColors.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onCheckedChange(!checked) }
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
            ),
        )
    }
}

@Composable
private fun <T> SegmentedOptionRow(
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    testTagFor: ((T) -> String)? = null,
) {
    val palette = AetherColors.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.glassChip)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            val isActive = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isActive) palette.accent else Color.Transparent)
                    .clickable { onSelect(option) }
                    .then(if (testTagFor != null) Modifier.testTag(testTagFor(option)) else Modifier)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = labelFor(option),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActive) palette.onAccent else palette.textPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}
