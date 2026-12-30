package com.example.ui

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import com.example.AetherApplication
import com.example.data.AppItem
import com.example.data.AppMetaEntity
import com.example.data.ClockStyle
import com.example.data.DevicePulse
import com.example.data.DrawerFilterTab
import com.example.data.DrawerSortOption
import com.example.data.FolderEntity
import com.example.data.HomeLayoutStyle
import com.example.data.IconPackInfo
import com.example.data.IconShapeOption
import com.example.data.InstalledAppRaw
import com.example.data.LauncherSettings
import com.example.data.MathEvaluator
import com.example.data.SmartFolder
import com.example.data.SwipeDownAction
import com.example.data.ThemeMode
import com.example.data.WallpaperOption
import com.example.data.WallpaperTarget
import com.example.ui.theme.AccentOption
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

@Immutable
data class LauncherUiState(
    val settings: LauncherSettings = LauncherSettings(),
    val allApps: List<AppItem> = emptyList(),
    val favoriteApps: List<AppItem> = emptyList(),
    val dockApps: List<AppItem> = emptyList(),
    val hiddenApps: List<AppItem> = emptyList(),
    val frequentApps: List<AppItem> = emptyList(),
    val recentApps: List<AppItem> = emptyList(),
    val folders: List<SmartFolder> = emptyList(),
    val pulse: DevicePulse = DevicePulse(),
    val isLoadingApps: Boolean = true,
    val isDrawerOpen: Boolean = false,
    val isSearchOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val activeFolderId: Long? = null,
    val selectedAppForAction: AppItem? = null,
    val searchQuery: String = "",
    val drawerQuery: String = "",
    val drawerFilter: DrawerFilterTab = DrawerFilterTab.ALL,
    val isTorchOn: Boolean = false,
    val hasTorch: Boolean = false,
    val isDefaultLauncher: Boolean = false,
    val installedIconPacks: List<IconPackInfo> = emptyList(),
    val iconPackVersion: Int = 0,
    val timeTickMillis: Long = System.currentTimeMillis(),
) {
    val activeFolder: SmartFolder?
        get() = folders.firstOrNull { it.id == activeFolderId }

    val mathResult: MathEvaluator.MathResult?
        get() = MathEvaluator.evaluate(searchQuery)

    val spotlightApps: List<AppItem>
        get() {
            val q = searchQuery.trim().lowercase()
            val visible = allApps.filter { !it.isHidden }
            if (q.isEmpty()) {
                return frequentApps.ifEmpty { visible }.take(8)
            }
            return visible.filter {
                it.displayLabel.lowercase().contains(q) ||
                    it.originalLabel.lowercase().contains(q) ||
                    it.packageName.lowercase().contains(q)
            }.sortedByDescending {
                when {
                    it.displayLabel.lowercase().startsWith(q) -> 3
                    it.originalLabel.lowercase().startsWith(q) -> 2
                    else -> 1
                } * 1000 + it.launchCount
            }.take(16)
        }

    val spotlightFolders: List<SmartFolder>
        get() {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) return emptyList()
            return folders.filter { it.name.lowercase().contains(q) }
        }

    val filteredDrawerApps: List<AppItem>
        get() {
            val q = drawerQuery.trim().lowercase()
            val base = when (drawerFilter) {
                DrawerFilterTab.ALL -> allApps.filter { !it.isHidden }
                DrawerFilterTab.FREQUENT -> allApps.filter { !it.isHidden && it.launchCount > 0 }
                    .ifEmpty { allApps.filter { !it.isHidden } }
                    .sortedByDescending { it.launchCount }
                DrawerFilterTab.RECENT -> allApps.filter { !it.isHidden }
                    .sortedByDescending { it.firstInstallTime }
                DrawerFilterTab.HIDDEN -> allApps.filter { it.isHidden }
            }
            val searched = if (q.isEmpty()) base else base.filter {
                it.displayLabel.lowercase().contains(q) ||
                    it.originalLabel.lowercase().contains(q) ||
                    it.packageName.lowercase().contains(q)
            }
            return when (drawerFilter) {
                DrawerFilterTab.FREQUENT -> searched
                DrawerFilterTab.RECENT -> searched
                else -> when (settings.drawerSort) {
                    DrawerSortOption.ALPHABETICAL -> searched.sortedBy { it.displayLabel.lowercase() }
                    DrawerSortOption.FREQUENT -> searched.sortedWith(
                        compareByDescending<AppItem> { it.launchCount }
                            .thenBy { it.displayLabel.lowercase() }
                    )
                    DrawerSortOption.RECENT -> searched.sortedByDescending { it.firstInstallTime }
                }
            }
        }
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as AetherApplication).container
    private val appDiscovery = container.appDiscovery
    private val prefs = container.preferences
    private val appMetaDao = container.database.appMetaDao()
    private val folderDao = container.database.folderDao()
    private val telemetry = container.telemetry

    private val _rawApps = MutableStateFlow<List<InstalledAppRaw>>(emptyList())
    private val _isLoadingApps = MutableStateFlow(true)
    private val _isDrawerOpen = MutableStateFlow(false)
    private val _isSearchOpen = MutableStateFlow(false)
    private val _isSettingsOpen = MutableStateFlow(false)
    private val _activeFolderId = MutableStateFlow<Long?>(null)
    private val _selectedAppPkg = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _drawerQuery = MutableStateFlow("")
    private val _drawerFilter = MutableStateFlow(DrawerFilterTab.ALL)
    private val _timeTick = MutableStateFlow(System.currentTimeMillis())
    private val _isDefaultLauncher = MutableStateFlow(telemetry.isDefaultLauncher())
    private val _pulseState = MutableStateFlow(DevicePulse())
    private val _installedIconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    private val _iconPackVersion = MutableStateFlow(0)
    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    private val _homeResetEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val homeResetEvent: SharedFlow<Unit> = _homeResetEvent.asSharedFlow()

    private data class OverlayState(
        val isDrawerOpen: Boolean,
        val isSearchOpen: Boolean,
        val isSettingsOpen: Boolean,
        val activeFolderId: Long?,
        val selectedAppPkg: String?,
        val searchQuery: String,
        val drawerQuery: String,
        val drawerFilter: DrawerFilterTab,
    )

    private val overlayFlow = combine(
        combine(_isDrawerOpen, _isSearchOpen, _isSettingsOpen, _activeFolderId) { d, s, st, f ->
            listOf(d, s, st, f)
        },
        combine(_selectedAppPkg, _searchQuery, _drawerQuery, _drawerFilter) { pkg, sq, dq, df ->
            listOf(pkg, sq, dq, df)
        }
    ) { first, second ->
        OverlayState(
            isDrawerOpen = first[0] as Boolean,
            isSearchOpen = first[1] as Boolean,
            isSettingsOpen = first[2] as Boolean,
            activeFolderId = first[3] as Long?,
            selectedAppPkg = second[0] as String?,
            searchQuery = second[1] as String,
            drawerQuery = second[2] as String,
            drawerFilter = second[3] as DrawerFilterTab,
        )
    }

    private data class DerivedAppsBundle(
        val allApps: List<AppItem>,
        val favorites: List<AppItem>,
        val dock: List<AppItem>,
        val hidden: List<AppItem>,
        val frequent: List<AppItem>,
        val recent: List<AppItem>,
        val folders: List<SmartFolder>,
        val totalLaunches: Int,
    )

    // Recomputed ONLY when installed packages, Room metadata, or folders change — never on overlay/search drags!
    private val derivedAppsFlow = combine(
        _rawApps,
        appMetaDao.observeAll(),
        folderDao.observeAll(),
    ) { raw, metas, folders ->
        val metaByPkg = metas.associateBy { it.packageName }
        val appItems = raw.map { r ->
            val m = metaByPkg[r.packageName]
            AppItem(
                packageName = r.packageName,
                activityName = r.activityName,
                originalLabel = r.label,
                customLabel = m?.customLabel,
                isFavorite = m?.isFavorite ?: false,
                favoriteOrder = m?.favoriteOrder ?: Int.MAX_VALUE,
                isInDock = m?.isInDock ?: false,
                dockOrder = m?.dockOrder ?: Int.MAX_VALUE,
                isHidden = m?.isHidden ?: false,
                launchCount = m?.launchCount ?: 0,
                lastLaunchedAt = m?.lastLaunchedAt ?: 0L,
                folderId = m?.folderId,
                firstInstallTime = r.firstInstallTime,
                versionName = r.versionName,
                isSystemApp = r.isSystemApp,
            )
        }
        val favorites = appItems.filter { it.isFavorite && !it.isHidden }
            .sortedWith(compareBy({ it.favoriteOrder }, { it.displayLabel.lowercase() }))
        val dock = appItems.filter { it.isInDock && !it.isHidden }
            .sortedWith(compareBy({ it.dockOrder }, { it.displayLabel.lowercase() }))
            .take(4)
        val hidden = appItems.filter { it.isHidden }
            .sortedBy { it.displayLabel.lowercase() }
        val frequent = appItems.filter { !it.isHidden && it.launchCount > 0 }
            .sortedByDescending { it.launchCount }
            .take(8)
        val recent = appItems.filter { !it.isHidden }
            .sortedByDescending { it.firstInstallTime }
            .take(8)
        val smartFolders = folders.map { entity ->
            SmartFolder(
                id = entity.id,
                name = entity.name,
                iconKey = entity.iconKey,
                colorIndex = entity.colorIndex,
                sortOrder = entity.sortOrder,
                apps = appItems.filter { it.folderId == entity.id && !it.isHidden }
                    .sortedBy { it.displayLabel.lowercase() }
            )
        }
        DerivedAppsBundle(
            allApps = appItems,
            favorites = favorites,
            dock = dock,
            hidden = hidden,
            frequent = frequent,
            recent = recent,
            folders = smartFolders,
            totalLaunches = metas.sumOf { it.launchCount },
        )
    }

    private data class CoreBundle(
        val settings: LauncherSettings,
        val apps: DerivedAppsBundle,
        val pulse: DevicePulse,
        val loading: Boolean,
    )

    private val coreDataFlow = combine(
        prefs.settingsFlow,
        derivedAppsFlow,
        _pulseState,
        _isLoadingApps,
    ) { settings, apps, pulse, loading ->
        CoreBundle(
            settings = settings,
            apps = apps,
            pulse = pulse.copy(
                totalInstalledApps = apps.allApps.size,
                totalLaunches = apps.totalLaunches,
            ),
            loading = loading,
        )
    }

    private val iconPackBundleFlow = combine(_installedIconPacks, _iconPackVersion) { packs, ver ->
        packs to ver
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        coreDataFlow,
        overlayFlow,
        telemetry.torchOn,
        telemetry.hasTorch,
        combine(_timeTick, _isDefaultLauncher, iconPackBundleFlow) { t, d, ip -> Triple(t, d, ip) }
    ) { core, ov, torchOn, hasTorch, (tick, isDefault, packBundle) ->
        val apps = core.apps
        LauncherUiState(
            settings = core.settings,
            allApps = apps.allApps,
            favoriteApps = apps.favorites,
            dockApps = apps.dock,
            hiddenApps = apps.hidden,
            frequentApps = apps.frequent,
            recentApps = apps.recent,
            folders = apps.folders,
            pulse = core.pulse,
            isLoadingApps = core.loading,
            isDrawerOpen = ov.isDrawerOpen,
            isSearchOpen = ov.isSearchOpen,
            isSettingsOpen = ov.isSettingsOpen,
            activeFolderId = ov.activeFolderId,
            selectedAppForAction = ov.selectedAppPkg?.let { pkg -> apps.allApps.firstOrNull { it.packageName == pkg } },
            searchQuery = ov.searchQuery,
            drawerQuery = ov.drawerQuery,
            drawerFilter = ov.drawerFilter,
            isTorchOn = torchOn,
            hasTorch = hasTorch,
            isDefaultLauncher = isDefault,
            installedIconPacks = packBundle.first,
            iconPackVersion = packBundle.second,
            timeTickMillis = tick,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LauncherUiState()
    )

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val pkg = intent?.data?.schemeSpecificPart
            if (pkg != null) {
                appDiscovery.evictIcon(pkg)
            }
            refreshInstalledApps()
        }
    }

    init {
        registerPackageReceiver()
        refreshInstalledApps()
        startClockTicker()
    }

    private fun registerPackageReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.registerReceiver(
                    getApplication(),
                    packageReceiver,
                    filter,
                    ContextCompat.RECEIVER_EXPORTED
                )
            } else {
                getApplication<Application>().registerReceiver(packageReceiver, filter)
            }
        }
    }

    private fun refreshPulseAsync() {
        viewModelScope.launch(Dispatchers.IO) {
            val pulse = telemetry.readDevicePulse(
                totalInstalledApps = _rawApps.value.size,
                totalLaunches = _pulseState.value.totalLaunches,
            )
            _pulseState.value = pulse
        }
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (isActive) {
                _timeTick.value = System.currentTimeMillis()
                refreshPulseAsync()
                val cal = Calendar.getInstance()
                val millisToNextMinute = ((60 - cal.get(Calendar.SECOND)) * 1000L - cal.get(Calendar.MILLISECOND)).coerceAtLeast(1000L)
                delay(millisToNextMinute)
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _isLoadingApps.value = _rawApps.value.isEmpty()
            val apps = appDiscovery.loadInstalledApps()
            val currentSettings = prefs.settingsFlow.first()
            if (!currentSettings.autoSeedCompleted && apps.isNotEmpty() && appMetaDao.getAll().isEmpty()) {
                appDiscovery.seedInitialLayoutIfNeeded(apps, appMetaDao, folderDao)
                prefs.markAutoSeedCompleted()
            }
            if (!currentSettings.iconPackPackage.isNullOrBlank()) {
                val ok = appDiscovery.applyIconPack(currentSettings.iconPackPackage)
                if (!ok) {
                    prefs.setIconPack(null)
                }
                _iconPackVersion.value = _iconPackVersion.value + 1
            }
            _rawApps.value = apps
            _isLoadingApps.value = false
            _isDefaultLauncher.value = telemetry.isDefaultLauncher()
            _timeTick.value = System.currentTimeMillis()
            refreshPulseAsync()
            // Pre-warm all installed app icons & discover installed icon packs in background
            launch(Dispatchers.IO) {
                appDiscovery.prewarmIcons(apps.map { it.packageName })
                _installedIconPacks.value = appDiscovery.getInstalledIconPacks()
            }
        }
    }

    fun refreshIconPacks() {
        viewModelScope.launch(Dispatchers.IO) {
            _installedIconPacks.value = appDiscovery.getInstalledIconPacks()
        }
    }

    fun refreshSystemStatus() {
        _isDefaultLauncher.value = telemetry.isDefaultLauncher()
        _timeTick.value = System.currentTimeMillis()
        refreshPulseAsync()
    }

    suspend fun loadIcon(packageName: String): ImageBitmap? = appDiscovery.getAppIcon(packageName)

    fun getCachedIcon(packageName: String): ImageBitmap? = appDiscovery.getCachedIcon(packageName)

    fun launchApp(app: AppItem) {
        val launched = appDiscovery.launchApp(app.packageName, app.activityName)
        if (launched) {
            viewModelScope.launch {
                val existing = appMetaDao.getByPackage(app.packageName) ?: AppMetaEntity(app.packageName)
                appMetaDao.upsert(
                    existing.copy(
                        launchCount = existing.launchCount + 1,
                        lastLaunchedAt = System.currentTimeMillis()
                    )
                )
            }
            _activeFolderId.value = null
            _selectedAppPkg.value = null
            _isSearchOpen.value = false
            _isDrawerOpen.value = false
            _searchQuery.value = ""
            _drawerQuery.value = ""
        } else {
            _toastEvent.tryEmit("Unable to open ${app.displayLabel}")
        }
    }

    fun openAppInfo(app: AppItem) {
        _selectedAppPkg.value = null
        appDiscovery.openAppInfo(app.packageName)
    }

    fun uninstallApp(app: AppItem) {
        _selectedAppPkg.value = null
        if (app.isSystemApp) {
            _toastEvent.tryEmit("System apps cannot be uninstalled")
        } else {
            appDiscovery.requestUninstall(app.packageName)
        }
    }

    fun openCamera() {
        if (!appDiscovery.launchCamera()) {
            _toastEvent.tryEmit("No camera app found")
        }
    }

    fun openDialer() {
        if (!appDiscovery.launchDialer()) {
            _toastEvent.tryEmit("No phone app found")
        }
    }

    fun openClock() {
        appDiscovery.launchClock()
    }

    fun toggleTorch() {
        if (!telemetry.toggleTorch()) {
            _toastEvent.tryEmit("Flashlight unavailable on this device")
        }
    }

    fun webSearch(query: String) {
        if (query.isBlank()) return
        appDiscovery.launchWebSearch(query.trim())
        closeSearch()
    }

    fun playStoreSearch(query: String) {
        if (query.isBlank()) return
        appDiscovery.launchPlayStoreSearch(query.trim())
        closeSearch()
    }

    fun openDefaultHomeSettings() {
        telemetry.openDefaultHomeSettings()
    }

    fun openSystemSetting(action: String) {
        telemetry.openSystemSetting(action)
    }

    // --- Overlays ---
    fun openDrawer() {
        _isSearchOpen.value = false
        _isSettingsOpen.value = false
        _activeFolderId.value = null
        _isDrawerOpen.value = true
    }

    fun closeDrawer() {
        _isDrawerOpen.value = false
        _drawerQuery.value = ""
    }

    fun openSearch() {
        _isDrawerOpen.value = false
        _isSettingsOpen.value = false
        _activeFolderId.value = null
        _isSearchOpen.value = true
    }

    fun closeSearch() {
        _isSearchOpen.value = false
        _searchQuery.value = ""
    }

    fun openSettings() {
        _isDrawerOpen.value = false
        _isSearchOpen.value = false
        _activeFolderId.value = null
        _isSettingsOpen.value = true
        refreshIconPacks()
    }

    fun closeSettings() {
        _isSettingsOpen.value = false
    }

    fun openFolder(folderId: Long) {
        _activeFolderId.value = folderId
    }

    fun closeFolder() {
        _activeFolderId.value = null
    }

    fun showAppActions(app: AppItem) {
        _selectedAppPkg.value = app.packageName
    }

    fun dismissAppActions() {
        _selectedAppPkg.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateDrawerQuery(query: String) {
        _drawerQuery.value = query
    }

    fun setDrawerFilter(filter: DrawerFilterTab) {
        _drawerFilter.value = filter
    }

    fun onHomeIntent() {
        _isDrawerOpen.value = false
        _isSearchOpen.value = false
        _isSettingsOpen.value = false
        _activeFolderId.value = null
        _selectedAppPkg.value = null
        _searchQuery.value = ""
        _drawerQuery.value = ""
        _homeResetEvent.tryEmit(Unit)
    }

    // --- App organization actions ---
    fun toggleFavorite(app: AppItem) {
        viewModelScope.launch {
            val existing = appMetaDao.getByPackage(app.packageName) ?: AppMetaEntity(app.packageName)
            val nextFav = !existing.isFavorite
            val nextOrder = if (nextFav) (appMetaDao.getAll().filter { it.isFavorite }.maxOfOrNull { it.favoriteOrder } ?: -1) + 1 else Int.MAX_VALUE
            appMetaDao.upsert(existing.copy(isFavorite = nextFav, favoriteOrder = nextOrder))
            _selectedAppPkg.value = null
            _toastEvent.tryEmit(if (nextFav) "Pinned ${app.displayLabel} to Home" else "Removed from Home")
        }
    }

    fun toggleDock(app: AppItem) {
        viewModelScope.launch {
            val allMeta = appMetaDao.getAll()
            val existing = allMeta.firstOrNull { it.packageName == app.packageName } ?: AppMetaEntity(app.packageName)
            if (existing.isInDock) {
                appMetaDao.upsert(existing.copy(isInDock = false, dockOrder = Int.MAX_VALUE))
                _toastEvent.tryEmit("Removed ${app.displayLabel} from Dock")
            } else {
                val dockedCount = allMeta.count { it.isInDock }
                if (dockedCount >= 4) {
                    _toastEvent.tryEmit("Dock is full (4 apps max)")
                } else {
                    val nextOrder = (allMeta.filter { it.isInDock }.maxOfOrNull { it.dockOrder } ?: -1) + 1
                    appMetaDao.upsert(existing.copy(isInDock = true, dockOrder = nextOrder))
                    _toastEvent.tryEmit("Added ${app.displayLabel} to Dock")
                }
            }
            _selectedAppPkg.value = null
        }
    }

    fun toggleHidden(app: AppItem) {
        viewModelScope.launch {
            val existing = appMetaDao.getByPackage(app.packageName) ?: AppMetaEntity(app.packageName)
            val nextHidden = !existing.isHidden
            appMetaDao.upsert(
                existing.copy(
                    isHidden = nextHidden,
                    isFavorite = if (nextHidden) false else existing.isFavorite,
                    isInDock = if (nextHidden) false else existing.isInDock,
                )
            )
            _selectedAppPkg.value = null
            _toastEvent.tryEmit(if (nextHidden) "Hid ${app.displayLabel}" else "Unhid ${app.displayLabel}")
        }
    }

    fun renameApp(app: AppItem, newLabel: String?) {
        viewModelScope.launch {
            val existing = appMetaDao.getByPackage(app.packageName) ?: AppMetaEntity(app.packageName)
            val cleaned = newLabel?.trim()?.takeIf { it.isNotEmpty() && it != app.originalLabel }
            appMetaDao.upsert(existing.copy(customLabel = cleaned))
            _selectedAppPkg.value = null
            _toastEvent.tryEmit(if (cleaned != null) "Renamed to $cleaned" else "Restored default name")
        }
    }

    fun moveAppToFolder(app: AppItem, folderId: Long?) {
        viewModelScope.launch {
            val existing = appMetaDao.getByPackage(app.packageName) ?: AppMetaEntity(app.packageName)
            appMetaDao.upsert(existing.copy(folderId = folderId))
            _selectedAppPkg.value = null
            _toastEvent.tryEmit(if (folderId != null) "Moved to folder" else "Removed from folder")
        }
    }

    fun createFolder(name: String, iconKey: String, colorIndex: Int) {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            val nextOrder = (folderDao.getAll().maxOfOrNull { it.sortOrder } ?: -1) + 1
            folderDao.upsert(
                FolderEntity(
                    name = cleaned,
                    iconKey = iconKey,
                    colorIndex = colorIndex,
                    sortOrder = nextOrder
                )
            )
            _toastEvent.tryEmit("Created folder $cleaned")
        }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            appMetaDao.detachFolder(folderId)
            folderDao.deleteById(folderId)
            if (_activeFolderId.value == folderId) _activeFolderId.value = null
            _toastEvent.tryEmit("Folder removed")
        }
    }

    // --- Customization actions ---
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun setAccent(accent: AccentOption) = viewModelScope.launch { prefs.setAccent(accent) }
    fun setWallpaper(option: WallpaperOption) = viewModelScope.launch { prefs.setWallpaper(option) }
    fun setWallpaperDim(dim: Float) = viewModelScope.launch { prefs.setWallpaperDim(dim) }
    fun setClockStyle(style: ClockStyle) = viewModelScope.launch { prefs.setClockStyle(style) }
    fun setUse24Hour(use24: Boolean) = viewModelScope.launch { prefs.setUse24Hour(use24) }
    fun setHomeLayout(layout: HomeLayoutStyle) = viewModelScope.launch { prefs.setHomeLayout(layout) }
    fun setGridColumns(cols: Int) = viewModelScope.launch { prefs.setGridColumns(cols) }
    fun setIconShape(shape: IconShapeOption) = viewModelScope.launch { prefs.setIconShape(shape) }
    fun setIconScale(scale: Float) = viewModelScope.launch { prefs.setIconScale(scale) }
    fun setIconPack(packageName: String?) {
        viewModelScope.launch {
            val loaded = appDiscovery.applyIconPack(packageName)
            if (packageName.isNullOrBlank()) {
                prefs.setIconPack(null)
                _iconPackVersion.value = _iconPackVersion.value + 1
                _toastEvent.tryEmit("Restored system icons")
            } else if (loaded) {
                prefs.setIconPack(packageName)
                _iconPackVersion.value = _iconPackVersion.value + 1
                val label = _installedIconPacks.value.firstOrNull { it.packageName == packageName }?.label ?: "Icon pack"
                _toastEvent.tryEmit("Applied $label")
            } else {
                prefs.setIconPack(null)
                _iconPackVersion.value = _iconPackVersion.value + 1
                _toastEvent.tryEmit("Icon pack format not supported")
            }
            launch(Dispatchers.IO) {
                appDiscovery.prewarmIcons(_rawApps.value.map { it.packageName })
            }
        }
    }
    fun setMonochromeIcons(enabled: Boolean) = viewModelScope.launch { prefs.setMonochromeIcons(enabled) }
    fun setShowAppLabels(show: Boolean) = viewModelScope.launch { prefs.setShowAppLabels(show) }
    fun setDrawerSort(sort: DrawerSortOption) = viewModelScope.launch { prefs.setDrawerSort(sort) }
    fun setSwipeDownAction(action: SwipeDownAction) = viewModelScope.launch { prefs.setSwipeDownAction(action) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setHapticsEnabled(enabled) }
    fun setAutoFocusDrawerSearch(enabled: Boolean) = viewModelScope.launch { prefs.setAutoFocusDrawerSearch(enabled) }

    fun applySystemWallpaper(option: WallpaperOption, target: WallpaperTarget) {
        viewModelScope.launch {
            if (option == WallpaperOption.SYSTEM) {
                prefs.setWallpaper(WallpaperOption.SYSTEM)
                _toastEvent.tryEmit("Using current device wallpaper")
                return@launch
            }
            val customPath = uiState.value.settings.customWallpaperPath
            val success = appDiscovery.setDeviceWallpaper(option, customPath, target)
            if (success) {
                prefs.setWallpaper(option, customPath = if (option == WallpaperOption.CUSTOM) customPath else null)
                _toastEvent.tryEmit("${target.label} wallpaper set")
            } else {
                _toastEvent.tryEmit("Could not set device wallpaper")
            }
        }
    }

    fun toggleZenMode() {
        viewModelScope.launch {
            val next = !uiState.value.settings.zenModeEnabled
            prefs.setZenMode(next)
            _toastEvent.tryEmit(if (next) "Zen Clock mode" else "Standard Home restored")
        }
    }

    fun onCustomWallpaperPicked(uri: Uri) {
        viewModelScope.launch {
            val path = appDiscovery.copyCustomWallpaper(uri)
            if (path != null) {
                prefs.setWallpaper(WallpaperOption.CUSTOM, customPath = path)
                _toastEvent.tryEmit("Custom photo loaded — tap Set wallpaper to apply system-wide")
            } else {
                _toastEvent.tryEmit("Could not load selected image")
            }
        }
    }

    fun resetLauncher() {
        viewModelScope.launch {
            folderDao.clearAll()
            appMetaDao.clearAll()
            prefs.resetDefaults()
            appDiscovery.applyIconPack(null)
            _iconPackVersion.value = _iconPackVersion.value + 1
            val apps = appDiscovery.loadInstalledApps()
            appDiscovery.seedInitialLayoutIfNeeded(apps, appMetaDao, folderDao)
            prefs.markAutoSeedCompleted()
            _rawApps.value = apps
            _toastEvent.tryEmit("Layout reset to defaults")
        }
    }

    override fun onCleared() {
        super.onCleared()
        runCatching { getApplication<Application>().unregisterReceiver(packageReceiver) }
    }
}
