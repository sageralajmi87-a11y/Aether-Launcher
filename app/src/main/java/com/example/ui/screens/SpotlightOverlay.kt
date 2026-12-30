package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppItem
import com.example.ui.LauncherUiState
import com.example.ui.components.AppIconView
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.folderIconForKey
import com.example.ui.theme.AetherColors
import com.example.ui.theme.FolderSwatches

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SpotlightOverlay(
    state: LauncherUiState,
    loadIcon: suspend (String) -> ImageBitmap?,
    getCachedIcon: (String) -> ImageBitmap?,
    onQueryChange: (String) -> Unit,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onFolderClick: (Long) -> Unit,
    onWebSearch: (String) -> Unit,
    onPlayStoreSearch: (String) -> Unit,
    onCopyToast: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherColors.palette
    val focusRequester = remember { FocusRequester() }
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val matchingApps = state.spotlightApps
    val matchingFolders = state.spotlightFolders
    val mathResult = state.mathResult

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.backdrop.copy(alpha = if (palette.isDark) 0.90f else 0.93f))
            .clickable(onClick = onClose)
            .statusBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clickable(enabled = false) {}
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Search input header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GlassPill(
                    backgroundColor = palette.glassStrong,
                    borderColor = palette.accent.copy(alpha = 0.45f),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 54.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(21.dp),
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (state.searchQuery.isEmpty()) {
                                Text(
                                    text = "Search apps, folders, or 24*7…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textMuted,
                                )
                            }
                            BasicTextField(
                                value = state.searchQuery,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                                cursorBrush = SolidColor(palette.accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        if (matchingApps.isNotEmpty() && mathResult == null) {
                                            onAppClick(matchingApps.first())
                                        } else if (state.searchQuery.isNotBlank() && mathResult == null) {
                                            onWebSearch(state.searchQuery)
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .testTag("spotlight_search_input"),
                            )
                        }
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_spotlight_button")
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
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                // Live Math Result Card
                if (mathResult != null) {
                    item(key = "math_result") {
                        GlassCard(
                            shape = RoundedCornerShape(22.dp),
                            strong = true,
                            borderColor = palette.accent.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    clipboardManager.setText(AnnotatedString(mathResult.formatted))
                                    onCopyToast("Copied ${mathResult.formatted}")
                                }
                                .testTag("math_result_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.accentSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Calculate,
                                        contentDescription = "Calculator result",
                                        tint = palette.accent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mathResult.expression,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textSecondary,
                                    )
                                    Text(
                                        text = "= ${mathResult.formatted}",
                                        style = MaterialTheme.typography.displaySmall,
                                        color = palette.textPrimary,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy result",
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                // Matching Folders
                if (matchingFolders.isNotEmpty()) {
                    item(key = "folders_label") {
                        Text(
                            text = "FOLDERS",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                        )
                    }
                    items(matchingFolders, key = { "folder_${it.id}" }) { folder ->
                        val tint = FolderSwatches.getOrElse(folder.colorIndex) { palette.accent }
                        GlassCard(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onClose()
                                    onFolderClick(folder.id)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tint.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = folderIconForKey(folder.iconKey),
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${folder.apps.size} apps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }

                // Matching / Suggested Apps
                if (matchingApps.isNotEmpty()) {
                    item(key = "apps_label") {
                        Text(
                            text = if (state.searchQuery.isBlank()) "QUICK ACCESS" else "APPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                        )
                    }
                    item(key = "apps_card") {
                        GlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                matchingApps.forEach { app ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp)
                                            .combinedClickable(
                                                onClick = { onAppClick(app) },
                                                onLongClick = { onAppLongClick(app) },
                                            )
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        AppIconView(
                                            app = app,
                                            iconShape = state.settings.iconShape,
                                            monochrome = state.settings.monochromeIcons,
                                            size = 38.dp,
                                            loadIcon = loadIcon,
                                            getCachedIcon = getCachedIcon,
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = app.displayLabel,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = app.packageName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Web / Play Store quick actions when typing
                if (state.searchQuery.isNotBlank() && mathResult == null) {
                    item(key = "external_actions") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "SEARCH ELSEWHERE",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                            )
                            GlassCard(shape = RoundedCornerShape(20.dp)) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clickable { onWebSearch(state.searchQuery) }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(Icons.Outlined.Public, null, tint = palette.accent, modifier = Modifier.size(20.dp))
                                        Text(
                                            text = "Search web for \"${state.searchQuery.trim()}\"",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clickable { onPlayStoreSearch(state.searchQuery) }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(Icons.Outlined.Shop, null, tint = palette.accent, modifier = Modifier.size(20.dp))
                                        Text(
                                            text = "Find \"${state.searchQuery.trim()}\" on Play Store",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "spotlight_bottom_spacer") {
                    Spacer(modifier = Modifier.navigationBarsPadding())
                }
            }
        }
    }
}
