package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.SwipeDownAction
import com.example.data.WallpaperOption
import com.example.ui.components.AppActionSheet
import com.example.ui.components.CreateFolderDialog
import com.example.ui.components.FolderModal
import com.example.ui.components.LocalIconPackActive
import com.example.ui.components.LocalIconPackVersion
import com.example.ui.components.PixelMotion
import com.example.ui.components.QuickDock
import com.example.ui.screens.AppDrawerOverlay
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.SettingsOverlay
import com.example.ui.screens.SpotlightOverlay
import com.example.ui.theme.AetherColors
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

@Composable
fun LauncherRoot(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showCreateFolderDialog by remember { mutableStateOf(false) }

    // Continuous 1:1 Pixel App Drawer progress (0f = closed, 1f = fully open).
    // IMPORTANT: never read drawerProgress.value directly in composition body — only inside
    // derivedStateOf, graphicsLayer {}, and drawBehind {} so dragging causes ZERO recompositions!
    val drawerProgress = remember { Animatable(0f) }
    var isDraggingDrawer by remember { mutableStateOf(false) }
    var dragSnapProgress by remember { mutableFloatStateOf(0f) }
    val readDrawerProgress = remember { { if (isDraggingDrawer) dragSnapProgress else drawerProgress.value } }
    val showDrawer by remember { derivedStateOf { readDrawerProgress() > 0.005f } }
    val isDrawerFullyOpen by remember { derivedStateOf { readDrawerProgress() > 0.96f } }
    val canSwipePager by remember { derivedStateOf { readDrawerProgress() < 0.05f } }
    var lastTargetOpen by remember { mutableStateOf(state.isDrawerOpen) }
    var dockHeightPx by remember { mutableIntStateOf(0) }
    val currentSwipeDownAction by rememberUpdatedState(state.settings.swipeDownAction)
    val currentPageState by rememberUpdatedState(pagerState.currentPage)

    LaunchedEffect(state.isDrawerOpen) {
        if (state.isDrawerOpen != lastTargetOpen) {
            lastTargetOpen = state.isDrawerOpen
            val target = if (state.isDrawerOpen) 1f else 0f
            isDraggingDrawer = false
            drawerProgress.animateTo(target, animationSpec = PixelMotion.DrawerSpring)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.toastEvent.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.homeResetEvent.collect {
            pagerState.animateScrollToPage(0)
        }
    }

    BackHandler(
        enabled = state.selectedAppForAction != null ||
            state.activeFolderId != null ||
            showCreateFolderDialog ||
            state.isSettingsOpen ||
            state.isSearchOpen ||
            state.isDrawerOpen ||
            pagerState.currentPage != 0
    ) {
        when {
            state.selectedAppForAction != null -> viewModel.dismissAppActions()
            showCreateFolderDialog -> showCreateFolderDialog = false
            state.activeFolderId != null -> viewModel.closeFolder()
            state.isSettingsOpen -> viewModel.closeSettings()
            state.isSearchOpen -> viewModel.closeSearch()
            state.isDrawerOpen -> viewModel.closeDrawer()
            pagerState.currentPage != 0 -> coroutineScope.launch { pagerState.animateScrollToPage(0) }
        }
    }

    CompositionLocalProvider(
        LocalIconPackVersion provides state.iconPackVersion,
        LocalIconPackActive provides !state.settings.iconPackPackage.isNullOrBlank(),
    ) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val screenHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        // Natural Pixel throw distance (~42% of screen height) so normal & slow swipes feel effortless
        val dragRangePx = (screenHeightPx * 0.42f).coerceAtLeast(180f)
        val isHomeInteractive = !state.isDrawerOpen &&
            !state.isSearchOpen &&
            !state.isSettingsOpen &&
            state.activeFolderId == null &&
            state.selectedAppForAction == null &&
            !showCreateFolderDialog

        WallpaperBackdrop(
            wallpaper = state.settings.wallpaper,
            customPath = state.settings.customWallpaperPath,
            dim = state.settings.wallpaperDim,
            zoomProgressProvider = readDrawerProgress,
        )

        val homeSwipeModifier = Modifier.pointerInput(dragRangePx, isHomeInteractive) {
            if (!isHomeInteractive) return@pointerInput
            val touchSlop = viewConfiguration.touchSlop
            val downTriggerPx = 56.dp.toPx()
            val flingThresholdPx = 380f
            val velocityTracker = VelocityTracker()

            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                // On the Hub widgets page (page 1), let LazyColumn scroll normally above the dock
                val startedInDock = dockHeightPx <= 0 || down.position.y >= (size.height - dockHeightPx - 48.dp.toPx())
                if (currentPageState == 1 && !startedInDock) {
                    return@awaitEachGesture
                }

                velocityTracker.resetTracking()
                velocityTracker.addPosition(down.uptimeMillis, down.position)
                val pointerId = down.id
                val originX = down.position.x
                val originY = down.position.y
                var mode = 0 // 0 = undecided, 1 = drawer upward drag, 2 = swipe down action, -1 = horizontal
                var dragStartProgress = 0f
                var dragStartY = originY
                var localProgress = 0f
                var downAccum = 0f

                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break

                    if (!change.pressed) {
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val velocityY = velocityTracker.calculateVelocity().y
                        when (mode) {
                            1 -> {
                                val shouldOpen = velocityY < -flingThresholdPx ||
                                    (velocityY <= flingThresholdPx && localProgress > 0.20f)
                                val target = if (shouldOpen) 1f else 0f
                                val initialVel = (-velocityY / dragRangePx).coerceIn(-2.5f, 2.5f)
                                val endProgress = localProgress.coerceIn(0f, 1f)
                                lastTargetOpen = shouldOpen
                                if (shouldOpen) {
                                    viewModel.openDrawer()
                                } else {
                                    viewModel.closeDrawer()
                                }
                                coroutineScope.launch {
                                    drawerProgress.snapTo(endProgress)
                                    isDraggingDrawer = false
                                    drawerProgress.animateTo(
                                        targetValue = target,
                                        animationSpec = PixelMotion.DrawerSpring,
                                        initialVelocity = initialVel,
                                    )
                                }
                            }
                            2 -> {
                                val shouldTriggerDown = velocityY > flingThresholdPx || downAccum > downTriggerPx
                                if (shouldTriggerDown) {
                                    when (currentSwipeDownAction) {
                                        SwipeDownAction.SEARCH -> viewModel.openSearch()
                                        SwipeDownAction.SETTINGS -> viewModel.openSettings()
                                        SwipeDownAction.NONE -> {}
                                    }
                                }
                            }
                        }
                        break
                    }

                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                    val totalDx = change.position.x - originX
                    val totalDy = change.position.y - originY

                    if (mode == 0) {
                        if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy) * 1.1f) {
                            mode = -1
                            break
                        }
                        if (abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx) * 0.7f) {
                            if (totalDy < 0f) {
                                mode = 1
                                dragStartProgress = readDrawerProgress()
                                dragStartY = change.position.y
                                localProgress = dragStartProgress
                                dragSnapProgress = dragStartProgress
                                isDraggingDrawer = true
                                change.consume()
                            } else if (currentPageState == 0 && currentSwipeDownAction != SwipeDownAction.NONE) {
                                mode = 2
                                downAccum = totalDy
                                change.consume()
                            } else {
                                mode = -1
                                break
                            }
                        }
                    } else if (mode == 1) {
                        change.consume()
                        localProgress = (dragStartProgress - (change.position.y - dragStartY) / dragRangePx)
                            .coerceIn(0f, 1f)
                        dragSnapProgress = localProgress
                    } else if (mode == 2) {
                        change.consume()
                        downAccum = totalDy.coerceAtLeast(0f)
                    }
                }
            }
        }

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 140.dp),
                )
            },
        ) { innerPadding ->
            val _unused = innerPadding
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = readDrawerProgress().coerceIn(0f, 1f)
                        val homeScale = lerp(1f, 0.93f, p)
                        scaleX = homeScale
                        scaleY = homeScale
                        alpha = (1f - p * 1.18f).coerceIn(0f, 1f)
                        translationY = -p * screenHeightPx * 0.055f
                    }
                    .then(homeSwipeModifier)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    userScrollEnabled = canSwipePager && !state.isSearchOpen && !state.isSettingsOpen,
                ) { page ->
                    val pageModifier = Modifier.graphicsLayer {
                        val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        val clampedAbs = abs(pageOffset).coerceIn(0f, 1f)
                        val scale = lerp(1f, 0.94f, clampedAbs)
                        scaleX = scale
                        scaleY = scale
                        alpha = lerp(1f, 0.58f, clampedAbs)
                        translationX = pageOffset * 42f
                    }
                    when (page) {
                        0 -> HomeScreen(
                            state = state,
                            loadIcon = viewModel::loadIcon,
                            getCachedIcon = viewModel::getCachedIcon,
                            onAppClick = viewModel::launchApp,
                            onAppLongClick = viewModel::showAppActions,
                            onFolderClick = viewModel::openFolder,
                            onCreateFolderClick = { showCreateFolderDialog = true },
                            onOpenDrawer = viewModel::openDrawer,
                            onOpenSearch = viewModel::openSearch,
                            onOpenSettings = viewModel::openSettings,
                            onOpenHub = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                            onClockClick = viewModel::openClock,
                            onOpenCamera = viewModel::openCamera,
                            modifier = pageModifier,
                        )
                        1 -> HubScreen(
                            state = state,
                            loadIcon = viewModel::loadIcon,
                            getCachedIcon = viewModel::getCachedIcon,
                            onAppClick = viewModel::launchApp,
                            onAppLongClick = viewModel::showAppActions,
                            onBackToHome = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                            onOpenDrawer = viewModel::openDrawer,
                            onOpenSearch = viewModel::openSearch,
                            onOpenCamera = viewModel::openCamera,
                            onClockClick = viewModel::openClock,
                            onOpenSystemSetting = viewModel::openSystemSetting,
                            onOpenDefaultHome = viewModel::openDefaultHomeSettings,
                            modifier = pageModifier,
                        )
                    }
                }

                // Stationary Pixel 4-icon Dock & bottom search bar (never slides with pages)
                QuickDock(
                    dockApps = state.dockApps,
                    iconShape = state.settings.iconShape,
                    iconScale = state.settings.iconScale,
                    monochrome = state.settings.monochromeIcons,
                    hapticsEnabled = state.settings.hapticsEnabled,
                    loadIcon = viewModel::loadIcon,
                    getCachedIcon = viewModel::getCachedIcon,
                    onAppClick = viewModel::launchApp,
                    onAppLongClick = viewModel::showAppActions,
                    onOpenDrawer = viewModel::openDrawer,
                    onOpenSearch = viewModel::openSearch,
                    onOpenCamera = viewModel::openCamera,
                    currentPage = pagerState.currentPage,
                    pageCount = pagerState.pageCount,
                    onPageDotClick = { targetPage ->
                        coroutineScope.launch { pagerState.animateScrollToPage(targetPage) }
                    },
                    modifier = Modifier.onSizeChanged { dockHeightPx = it.height },
                )
            }
        }

        // Pre-warmed 1:1 Pixel App Drawer: stays mounted after apps finish loading for ZERO opening delay
        val isDrawerMounted = !state.isLoadingApps || showDrawer || state.isDrawerOpen
        val isDrawerInteractive = showDrawer || state.isDrawerOpen
        if (isDrawerMounted) {
            AppDrawerOverlay(
                state = state,
                isFullyOpen = isDrawerFullyOpen && state.isDrawerOpen,
                loadIcon = viewModel::loadIcon,
                getCachedIcon = viewModel::getCachedIcon,
                onQueryChange = viewModel::updateDrawerQuery,
                onFilterChange = viewModel::setDrawerFilter,
                onSortChange = viewModel::setDrawerSort,
                onAppClick = viewModel::launchApp,
                onAppLongClick = viewModel::showAppActions,
                onOpenSettings = viewModel::openSettings,
                onDragCloseDelta = { dy ->
                    val current = readDrawerProgress()
                    val next = (current - (dy / dragRangePx)).coerceIn(0f, 1f)
                    dragSnapProgress = next
                    isDraggingDrawer = true
                },
                onDragCloseEnd = { velocityY ->
                    val current = readDrawerProgress().coerceIn(0f, 1f)
                    val shouldClose = velocityY > 380f || (velocityY >= -380f && current < 0.78f)
                    val initialVel = (-velocityY / dragRangePx).coerceIn(-2.5f, 2.5f)
                    lastTargetOpen = !shouldClose
                    if (shouldClose) {
                        viewModel.closeDrawer()
                    } else {
                        viewModel.openDrawer()
                    }
                    coroutineScope.launch {
                        drawerProgress.snapTo(current)
                        isDraggingDrawer = false
                        drawerProgress.animateTo(
                            targetValue = if (shouldClose) 0f else 1f,
                            animationSpec = PixelMotion.DrawerSpring,
                            initialVelocity = initialVel,
                        )
                    }
                },
                onClose = { viewModel.closeDrawer() },
                modifier = Modifier
                    .then(if (!isDrawerInteractive) Modifier.clearAndSetSemantics {} else Modifier)
                    .graphicsLayer {
                        val p = readDrawerProgress().coerceIn(0f, 1f)
                        translationY = if (p <= 0.002f) screenHeightPx + 120f else (1f - p) * screenHeightPx
                        alpha = if (p <= 0.002f) 0f else (p * 1.45f).coerceIn(0f, 1f)
                    }
            )
        }

        AnimatedVisibility(
            visible = state.isSearchOpen,
            enter = fadeIn(PixelMotion.OverlaySpring) + scaleIn(initialScale = 0.95f, animationSpec = PixelMotion.OverlaySpring),
            exit = fadeOut(PixelMotion.OverlaySpring) + scaleOut(targetScale = 0.96f, animationSpec = PixelMotion.OverlaySpring),
        ) {
            SpotlightOverlay(
                state = state,
                loadIcon = viewModel::loadIcon,
                getCachedIcon = viewModel::getCachedIcon,
                onQueryChange = viewModel::updateSearchQuery,
                onAppClick = viewModel::launchApp,
                onAppLongClick = viewModel::showAppActions,
                onFolderClick = viewModel::openFolder,
                onWebSearch = viewModel::webSearch,
                onPlayStoreSearch = viewModel::playStoreSearch,
                onCopyToast = { msg ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                },
                onClose = viewModel::closeSearch,
            )
        }

        AnimatedVisibility(
            visible = state.isSettingsOpen,
            enter = fadeIn(PixelMotion.OverlaySpring) + slideInVertically(initialOffsetY = { it / 5 }),
            exit = fadeOut(PixelMotion.OverlaySpring) + slideOutVertically(targetOffsetY = { it / 5 }),
        ) {
            SettingsOverlay(
                state = state,
                onClose = viewModel::closeSettings,
                onSelectWallpaper = viewModel::setWallpaper,
                onApplySystemWallpaper = viewModel::applySystemWallpaper,
                onCustomWallpaperPicked = viewModel::onCustomWallpaperPicked,
                onWallpaperDimChange = viewModel::setWallpaperDim,
                onThemeModeChange = viewModel::setThemeMode,
                onAccentChange = viewModel::setAccent,
                onClockStyleChange = viewModel::setClockStyle,
                onUse24HourChange = viewModel::setUse24Hour,
                onGridColumnsChange = viewModel::setGridColumns,
                onIconShapeChange = viewModel::setIconShape,
                onIconScaleChange = viewModel::setIconScale,
                onIconPackChange = viewModel::setIconPack,
                onMonochromeChange = viewModel::setMonochromeIcons,
                onShowLabelsChange = viewModel::setShowAppLabels,
                onSwipeDownActionChange = viewModel::setSwipeDownAction,
                onHapticsChange = viewModel::setHapticsEnabled,
                onAutoFocusDrawerChange = viewModel::setAutoFocusDrawerSearch,
                onUnhideApp = viewModel::toggleHidden,
                onOpenDefaultHome = viewModel::openDefaultHomeSettings,
                onResetLauncher = viewModel::resetLauncher,
            )
        }

        state.activeFolder?.let { folder ->
            FolderModal(
                folder = folder,
                iconShape = state.settings.iconShape,
                monochrome = state.settings.monochromeIcons,
                loadIcon = viewModel::loadIcon,
                getCachedIcon = viewModel::getCachedIcon,
                onDismiss = viewModel::closeFolder,
                onAppClick = viewModel::launchApp,
                onAppLongClick = viewModel::showAppActions,
                onDeleteFolder = viewModel::deleteFolder,
            )
        }

        if (showCreateFolderDialog) {
            CreateFolderDialog(
                onDismiss = { showCreateFolderDialog = false },
                onCreate = viewModel::createFolder,
            )
        }

        state.selectedAppForAction?.let { app ->
            AppActionSheet(
                app = app,
                folders = state.folders,
                iconShape = state.settings.iconShape,
                monochrome = state.settings.monochromeIcons,
                loadIcon = viewModel::loadIcon,
                getCachedIcon = viewModel::getCachedIcon,
                onDismiss = viewModel::dismissAppActions,
                onLaunch = viewModel::launchApp,
                onToggleFavorite = viewModel::toggleFavorite,
                onToggleDock = viewModel::toggleDock,
                onMoveToFolder = viewModel::moveAppToFolder,
                onRename = viewModel::renameApp,
                onToggleHidden = viewModel::toggleHidden,
                onAppInfo = viewModel::openAppInfo,
                onUninstall = viewModel::uninstallApp,
            )
        }
    }
    }
}

@Composable
private fun WallpaperBackdrop(
    wallpaper: WallpaperOption,
    customPath: String?,
    dim: Float,
    zoomProgressProvider: () -> Float,
) {
    val palette = AetherColors.palette
    val model: Any? = when {
        wallpaper == WallpaperOption.SYSTEM -> null
        wallpaper == WallpaperOption.CUSTOM && !customPath.isNullOrBlank() -> File(customPath).takeIf { it.exists() }
            ?: WallpaperOption.FROST.resId
        else -> wallpaper.resId ?: WallpaperOption.FROST.resId
    }
    val previewPainter = if (LocalInspectionMode.current && model is Int) {
        painterResource(model)
    } else {
        null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (wallpaper != WallpaperOption.SYSTEM && model != null) {
            AsyncImage(
                model = model,
                contentDescription = stringResource(R.string.content_desc_wallpaper),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = lerp(1f, 1.07f, zoomProgressProvider())
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }

        // Dynamic dimming computed solely in Draw phase — zero recompositions while dragging!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val p = zoomProgressProvider()
                    val baseDim = if (palette.isDark && wallpaper == WallpaperOption.FROST) {
                        dim.coerceAtLeast(0.42f)
                    } else {
                        dim
                    }
                    val color = if (palette.isDark) {
                        Color.Black.copy(alpha = (baseDim + p * 0.22f).coerceIn(0f, 0.85f))
                    } else {
                        Color.White.copy(alpha = (baseDim * 0.55f + p * 0.26f).coerceIn(0f, 0.7f))
                    }
                    drawRect(color)
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.scrimTop,
                            Color.Transparent,
                            palette.scrimBottom,
                        )
                    )
                )
        )
    }
}
