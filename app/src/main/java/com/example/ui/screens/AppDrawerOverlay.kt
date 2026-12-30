package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.data.AppItem
import com.example.data.DrawerFilterTab
import com.example.data.DrawerSortOption
import com.example.ui.LauncherUiState
import com.example.ui.components.AppIconView
import com.example.ui.theme.AetherColors
import kotlin.math.abs

/**
 * Authentic Google Pixel App Drawer with real 1:1 swipe-down-to-close:
 * - Drag down from the handle, search pill, OR top of the grid to interactively pull the drawer closed
 * - Tonal Material You background with subtle rounded top corners while dragging
 * - Suggested apps row separated by subtle divider
 * - Clean 4/5 column circular app icon grid with Pixel press bounce
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerOverlay(
    state: LauncherUiState,
    isFullyOpen: Boolean,
    loadIcon: suspend (String) -> ImageBitmap?,
    getCachedIcon: (String) -> ImageBitmap?,
    onQueryChange: (String) -> Unit,
    onFilterChange: (DrawerFilterTab) -> Unit,
    onSortChange: (DrawerSortOption) -> Unit,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onOpenSettings: () -> Unit,
    onDragCloseDelta: (Float) -> Unit,
    onDragCloseEnd: (Float) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherColors.palette
    val cols = state.settings.gridColumns.coerceIn(4, 5)
    val gridState = rememberLazyGridState()
    var showOverflow by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isFullyOpen, state.settings.autoFocusDrawerSearch) {
        if (isFullyOpen && state.settings.autoFocusDrawerSearch) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    // Allows seamless swipe-down-to-close when the app grid is scrolled to the very top
    val drawerNestedScroll = remember(gridState) {
        var draggingDownToClose = false
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    val atTop = gridState.firstVisibleItemIndex == 0 &&
                        gridState.firstVisibleItemScrollOffset == 0
                    if (draggingDownToClose || (atTop && available.y > 0f)) {
                        draggingDownToClose = true
                        onDragCloseDelta(available.y)
                        return Offset(0f, available.y)
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (draggingDownToClose) {
                    draggingDownToClose = false
                    onDragCloseEnd(available.y.coerceIn(-1000f, 1800f))
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (draggingDownToClose) {
                    draggingDownToClose = false
                    onDragCloseEnd(available.y.coerceIn(-1000f, 1800f))
                }
                return Velocity.Zero
            }
        }
    }

    val headerSwipeModifier = Modifier.pointerInput(Unit) {
        val touchSlop = viewConfiguration.touchSlop
        val velocityTracker = VelocityTracker()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            velocityTracker.resetTracking()
            velocityTracker.addPosition(down.uptimeMillis, down.position)
            val pointerId = down.id
            var lastY = down.position.y
            var totalDy = 0f
            var dragging = false

            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (!change.pressed) {
                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                    if (dragging) {
                        onDragCloseEnd(velocityTracker.calculateVelocity().y)
                    }
                    break
                }
                velocityTracker.addPosition(change.uptimeMillis, change.position)
                val dy = change.position.y - lastY
                lastY = change.position.y
                totalDy += dy

                if (!dragging) {
                    if (abs(totalDy) > touchSlop && totalDy > 0f) {
                        dragging = true
                        change.consume()
                        onDragCloseDelta(totalDy)
                    }
                } else {
                    change.consume()
                    onDragCloseDelta(dy)
                }
            }
        }
    }

    val apps = remember(
        state.allApps,
        state.drawerQuery,
        state.drawerFilter,
        state.settings.drawerSort,
    ) {
        state.filteredDrawerApps
    }
    val suggestedApps = remember(state.frequentApps, state.allApps, cols) {
        val freqPkgs = state.frequentApps.mapTo(HashSet()) { it.packageName }
        val extras = state.allApps.filter { !it.isHidden && it.packageName !in freqPkgs }
        (state.frequentApps + extras).take(cols)
    }
    val showSuggestions = state.drawerQuery.isBlank() &&
        state.drawerFilter == DrawerFilterTab.ALL &&
        suggestedApps.isNotEmpty()
    val drawerTopShape = remember { RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                color = palette.backdrop,
                shape = if (!isFullyOpen) drawerTopShape else androidx.compose.ui.graphics.RectangleShape,
            )
            .nestedScroll(drawerNestedScroll)
            .statusBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Draggable header: handle + search pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(headerSwipeModifier)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onClose)
                        .padding(top = 12.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 38.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(palette.textMuted.copy(alpha = 0.55f))
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(palette.glassStrong),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (state.drawerQuery.isEmpty()) {
                                Text(
                                    text = "Search your phone and more",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = state.drawerQuery,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(searchFocusRequester)
                                    .testTag("drawer_search_input"),
                            )
                        }
                        if (state.drawerQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            Box {
                                IconButton(
                                    onClick = { showOverflow = true },
                                    modifier = Modifier.size(48.dp).testTag("drawer_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MoreVert,
                                        contentDescription = "Drawer options",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                DropdownMenu(
                                    expanded = showOverflow,
                                    onDismissRequest = { showOverflow = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Wallpaper & style") },
                                        onClick = {
                                            showOverflow = false
                                            onOpenSettings()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Sort: A–Z") },
                                        onClick = {
                                            showOverflow = false
                                            onFilterChange(DrawerFilterTab.ALL)
                                            onSortChange(DrawerSortOption.ALPHABETICAL)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Sort: Most used") },
                                        onClick = {
                                            showOverflow = false
                                            onFilterChange(DrawerFilterTab.ALL)
                                            onSortChange(DrawerSortOption.FREQUENT)
                                        }
                                    )
                                    if (state.hiddenApps.isNotEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("Hidden apps (${state.hiddenApps.size})") },
                                            onClick = {
                                                showOverflow = false
                                                onFilterChange(DrawerFilterTab.HIDDEN)
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Close drawer") },
                                        onClick = {
                                            showOverflow = false
                                            onClose()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.drawerFilter == DrawerFilterTab.HIDDEN) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Hidden apps (${apps.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.accent,
                    )
                    Text(
                        text = "Show all",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .clickable { onFilterChange(DrawerFilterTab.ALL) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            if (apps.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = if (state.drawerFilter == DrawerFilterTab.HIDDEN) "No hidden apps" else "No matching apps",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (state.drawerFilter == DrawerFilterTab.HIDDEN) {
                            "Long-press an app to hide it from the drawer."
                        } else {
                            "Try a different search term."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(cols),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 12.dp,
                        bottom = 28.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (showSuggestions) {
                        items(
                            items = suggestedApps,
                            key = { "suggested_${it.packageName}" },
                            contentType = { "app_cell" },
                        ) { app ->
                            DrawerAppCell(
                                app = app,
                                iconShape = state.settings.iconShape,
                                iconScale = state.settings.iconScale,
                                monochrome = state.settings.monochromeIcons,
                                loadIcon = loadIcon,
                                getCachedIcon = getCachedIcon,
                                onClick = { onAppClick(app) },
                                onLongClick = { onAppLongClick(app) },
                                testTag = "suggested_app_${app.packageName}",
                            )
                        }
                        item(key = "suggestions_divider", span = { GridItemSpan(cols) }) {
                            HorizontalDivider(
                                color = palette.glassBorder,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                            )
                        }
                    }

                    items(
                        items = apps,
                        key = { it.packageName },
                        contentType = { "app_cell" },
                    ) { app ->
                        DrawerAppCell(
                            app = app,
                            iconShape = state.settings.iconShape,
                            iconScale = state.settings.iconScale,
                            monochrome = state.settings.monochromeIcons,
                            loadIcon = loadIcon,
                            getCachedIcon = getCachedIcon,
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongClick(app) },
                            testTag = "drawer_app_${app.packageName}",
                        )
                    }

                    item(key = "drawer_bottom_pad", span = { GridItemSpan(cols) }) {
                        Spacer(modifier = Modifier.navigationBarsPadding().height(8.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppCell(
    app: AppItem,
    iconShape: com.example.data.IconShapeOption,
    iconScale: Float,
    monochrome: Boolean,
    loadIcon: suspend (String) -> ImageBitmap?,
    getCachedIcon: (String) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    testTag: String,
) {
    val palette = AetherColors.palette
    val iconSize = (54f * iconScale).dp
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 4.dp, horizontal = 4.dp)
            .testTag(testTag),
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
