package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppItem
import com.example.data.IconShapeOption
import com.example.data.SmartFolder
import com.example.ui.LauncherUiState
import com.example.ui.components.AppIconView
import com.example.ui.components.ClockHeader
import com.example.ui.components.QuickDock
import com.example.ui.components.folderIconForKey
import com.example.ui.components.pixelPressScale
import com.example.ui.theme.AetherColors

private sealed interface HomeSlot {
    data class FolderSlot(val folder: SmartFolder) : HomeSlot
    data class AppSlot(val app: AppItem) : HomeSlot
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: LauncherUiState,
    loadIcon: suspend (String) -> ImageBitmap?,
    getCachedIcon: (String) -> ImageBitmap?,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onFolderClick: (Long) -> Unit,
    onCreateFolderClick: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHub: () -> Unit,
    onClockClick: () -> Unit,
    onOpenCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherColors.palette
    val settings = state.settings
    var showHomeMenu by remember { mutableStateOf(false) }

    val labelShadow = remember(palette.isDark) {
        if (palette.isDark) {
            Shadow(color = Color.Black.copy(alpha = 0.65f), offset = Offset(0f, 1.5f), blurRadius = 5f)
        } else {
            Shadow(color = Color.White.copy(alpha = 0.55f), offset = Offset(0f, 1f), blurRadius = 4f)
        }
    }

    val cols = settings.gridColumns.coerceIn(4, 5)
    val homeSlots = remember(state.folders, state.favoriteApps) {
        buildList {
            state.folders.forEach { add(HomeSlot.FolderSlot(it)) }
            state.favoriteApps.forEach { add(HomeSlot.AppSlot(it)) }
        }
    }
    val gridRows = remember(homeSlots, cols) {
        homeSlots.take(cols * 3).chunked(cols)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .combinedClickable(
                interactionSource = null,
                indication = null,
                onClick = {},
                onLongClick = { showHomeMenu = true },
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            // Iconic Pixel "At a Glance" widget (unboxed, top-left)
            ClockHeader(
                timeTickMillis = state.timeTickMillis,
                clockStyle = settings.clockStyle,
                use24Hour = settings.use24HourClock,
                pulse = state.pulse,
                onClockClick = onClockClick,
                modifier = Modifier
                    .padding(start = 24.dp, end = 24.dp, top = 28.dp)
                    .pixelPressScale(pressedScale = 0.98f, hapticsEnabled = settings.hapticsEnabled),
            )

            // Generous open Pixel wallpaper canvas
            Spacer(modifier = Modifier.weight(1f))

            // Standard Pixel Home Grid (Folders + Favorite Apps directly on wallpaper)
            if (gridRows.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    gridRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            row.forEach { slot ->
                                when (slot) {
                                    is HomeSlot.FolderSlot -> PixelFolderTile(
                                        folder = slot.folder,
                                        iconShape = settings.iconShape,
                                        iconScale = settings.iconScale,
                                        monochrome = settings.monochromeIcons,
                                        hapticsEnabled = settings.hapticsEnabled,
                                        showLabel = settings.showAppLabels,
                                        labelShadow = labelShadow,
                                        loadIcon = loadIcon,
                                        getCachedIcon = getCachedIcon,
                                        onClick = { onFolderClick(slot.folder.id) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    is HomeSlot.AppSlot -> PixelAppTile(
                                        app = slot.app,
                                        iconShape = settings.iconShape,
                                        iconScale = settings.iconScale,
                                        monochrome = settings.monochromeIcons,
                                        hapticsEnabled = settings.hapticsEnabled,
                                        showLabel = settings.showAppLabels,
                                        labelShadow = labelShadow,
                                        loadIcon = loadIcon,
                                        getCachedIcon = getCachedIcon,
                                        onClick = { onAppClick(slot.app) },
                                        onLongClick = { onAppLongClick(slot.app) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            repeat(cols - row.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (showHomeMenu) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHomeMenu = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = palette.textPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                HomeMenuRow(
                    icon = Icons.Outlined.Wallpaper,
                    label = "Wallpaper & style",
                    onClick = {
                        showHomeMenu = false
                        onOpenSettings()
                    },
                    testTag = "menu_wallpaper_style",
                )
                HomeMenuRow(
                    icon = Icons.Outlined.CreateNewFolder,
                    label = "Create folder",
                    onClick = {
                        showHomeMenu = false
                        onCreateFolderClick()
                    },
                    testTag = "menu_new_folder",
                )
                HomeMenuRow(
                    icon = Icons.Outlined.Settings,
                    label = "Home settings",
                    onClick = {
                        showHomeMenu = false
                        onOpenSettings()
                    },
                    testTag = "menu_home_settings",
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PixelAppTile(
    app: AppItem,
    iconShape: IconShapeOption,
    iconScale: Float,
    monochrome: Boolean,
    hapticsEnabled: Boolean,
    showLabel: Boolean,
    labelShadow: Shadow,
    loadIcon: suspend (String) -> ImageBitmap?,
    getCachedIcon: (String) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherColors.palette
    val iconSize = (54f * iconScale).dp
    Column(
        modifier = modifier
            .pixelPressScale(hapticsEnabled = hapticsEnabled)
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 4.dp, horizontal = 4.dp)
            .testTag("fav_item_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIconView(
            app = app,
            iconShape = iconShape,
            monochrome = monochrome,
            size = iconSize,
            loadIcon = loadIcon,
            getCachedIcon = getCachedIcon,
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.displayLabel,
                style = MaterialTheme.typography.bodySmall.copy(shadow = labelShadow),
                color = palette.heroText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PixelFolderTile(
    folder: SmartFolder,
    iconShape: IconShapeOption,
    iconScale: Float,
    monochrome: Boolean,
    hapticsEnabled: Boolean,
    showLabel: Boolean,
    labelShadow: Shadow,
    loadIcon: suspend (String) -> ImageBitmap?,
    getCachedIcon: (String) -> ImageBitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherColors.palette
    val discSize = (54f * iconScale).dp
    val miniSize = (18f * iconScale).dp
    Column(
        modifier = modifier
            .pixelPressScale(hapticsEnabled = hapticsEnabled)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp)
            .testTag("folder_card_${folder.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(discSize)
                .clip(CircleShape)
                .background(palette.folderDisc),
            contentAlignment = Alignment.Center,
        ) {
            if (folder.apps.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        MiniCircleApp(folder.apps.getOrNull(0), iconShape, monochrome, miniSize, loadIcon, getCachedIcon)
                        MiniCircleApp(folder.apps.getOrNull(1), iconShape, monochrome, miniSize, loadIcon, getCachedIcon)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        MiniCircleApp(folder.apps.getOrNull(2), iconShape, monochrome, miniSize, loadIcon, getCachedIcon)
                        MiniCircleApp(folder.apps.getOrNull(3), iconShape, monochrome, miniSize, loadIcon, getCachedIcon)
                    }
                }
            } else {
                Icon(
                    imageVector = folderIconForKey(folder.iconKey),
                    contentDescription = folder.name,
                    tint = palette.accent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.bodySmall.copy(shadow = labelShadow),
                color = palette.heroText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun MiniCircleApp(
    app: AppItem?,
    iconShape: IconShapeOption,
    monochrome: Boolean,
    size: androidx.compose.ui.unit.Dp,
    loadIcon: suspend (String) -> ImageBitmap?,
    getCachedIcon: (String) -> ImageBitmap?,
) {
    if (app != null) {
        AppIconView(
            app = app,
            iconShape = iconShape,
            monochrome = monochrome,
            size = size,
            loadIcon = loadIcon,
            getCachedIcon = getCachedIcon,
        )
    } else {
        Spacer(modifier = Modifier.size(size))
    }
}

@Composable
private fun HomeMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = AetherColors.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = palette.textPrimary,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
        )
    }
}
