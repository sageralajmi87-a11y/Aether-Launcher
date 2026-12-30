package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppItem
import com.example.data.IconShapeOption
import com.example.data.SmartFolder
import com.example.ui.theme.AetherColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppActionSheet(
    app: AppItem,
    folders: List<SmartFolder>,
    iconShape: IconShapeOption,
    monochrome: Boolean,
    loadIcon: suspend (String) -> ImageBitmap?,
    getCachedIcon: (String) -> ImageBitmap?,
    onDismiss: () -> Unit,
    onLaunch: (AppItem) -> Unit,
    onToggleFavorite: (AppItem) -> Unit,
    onToggleDock: (AppItem) -> Unit,
    onMoveToFolder: (AppItem, Long?) -> Unit,
    onRename: (AppItem, String?) -> Unit,
    onToggleHidden: (AppItem) -> Unit,
    onAppInfo: (AppItem) -> Unit,
    onUninstall: (AppItem) -> Unit,
) {
    val palette = AetherColors.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showRenameDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.glassStrong.copy(alpha = 0.98f),
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            // App header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIconView(
                    app = app,
                    iconShape = iconShape,
                    monochrome = monochrome,
                    size = 52.dp,
                    loadIcon = loadIcon,
                    getCachedIcon = getCachedIcon,
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.displayLabel,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                    )
                    Text(
                        text = buildString {
                            if (app.versionName.isNotBlank()) append("v${app.versionName} · ")
                            append("${app.launchCount} launches")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = palette.glassBorder)
            Spacer(modifier = Modifier.height(8.dp))

            ActionRow(
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                label = "Open app",
                accent = true,
                onClick = { onLaunch(app) },
                testTag = "action_launch",
            )
            ActionRow(
                icon = if (app.isFavorite) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                label = if (app.isFavorite) "Remove from Home favorites" else "Pin to Home favorites",
                onClick = { onToggleFavorite(app) },
                testTag = "action_favorite",
            )
            ActionRow(
                icon = Icons.Rounded.Dock,
                label = if (app.isInDock) "Remove from Dock" else "Add to Dock",
                onClick = { onToggleDock(app) },
                testTag = "action_dock",
            )
            ActionRow(
                icon = Icons.Outlined.Edit,
                label = if (app.customLabel != null) "Rename (custom: ${app.customLabel})" else "Rename label",
                onClick = { showRenameDialog = true },
                testTag = "action_rename",
            )
            ActionRow(
                icon = if (app.isHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                label = if (app.isHidden) "Unhide from drawer" else "Hide from drawer",
                onClick = { onToggleHidden(app) },
                testTag = "action_hide",
            )

            if (folders.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "FOLDER",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilterChip(
                        selected = app.folderId == null,
                        onClick = { onMoveToFolder(app, null) },
                        label = { Text("None", style = MaterialTheme.typography.bodySmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accentSoft,
                            selectedLabelColor = palette.accent,
                        )
                    )
                    folders.forEach { folder ->
                        FilterChip(
                            selected = app.folderId == folder.id,
                            onClick = { onMoveToFolder(app, folder.id) },
                            label = { Text(folder.name, style = MaterialTheme.typography.bodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentSoft,
                                selectedLabelColor = palette.accent,
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = palette.glassBorder)
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionRow(
                    icon = Icons.Outlined.Info,
                    label = "App info",
                    onClick = { onAppInfo(app) },
                    modifier = Modifier.weight(1f),
                    testTag = "action_info",
                )
                if (!app.isSystemApp) {
                    ActionRow(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "Uninstall",
                        tint = palette.danger,
                        onClick = { onUninstall(app) },
                        modifier = Modifier.weight(1f),
                        testTag = "action_uninstall",
                    )
                }
            }
        }
    }

    if (showRenameDialog) {
        var text by remember(app.packageName) { mutableStateOf(app.displayLabel) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Rename App", style = MaterialTheme.typography.headlineMedium) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text("Custom label") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        cursorColor = palette.accent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_input")
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onRename(app, null)
                        showRenameDialog = false
                    }
                ) {
                    Text("Reset")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRename(app, text)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                    modifier = Modifier.testTag("rename_save_button")
                ) {
                    Text("Save")
                }
            }
        )
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    tint: Color? = null,
    testTag: String = "",
) {
    val palette = AetherColors.palette
    val effectiveTint = tint ?: if (accent) palette.accent else palette.textPrimary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (accent) palette.accentSoft.copy(alpha = 0.5f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = effectiveTint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = effectiveTint,
            maxLines = 1,
        )
    }
}
