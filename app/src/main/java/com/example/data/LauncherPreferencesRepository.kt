package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AccentOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(name = "aether_preferences")

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT = stringPreferencesKey("accent")
        val WALLPAPER = stringPreferencesKey("wallpaper")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val WALLPAPER_DIM = floatPreferencesKey("wallpaper_dim")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val HOME_LAYOUT = stringPreferencesKey("home_layout")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ICON_SCALE = floatPreferencesKey("icon_scale")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val MONOCHROME_ICONS = booleanPreferencesKey("monochrome_icons")
        val SHOW_APP_LABELS = booleanPreferencesKey("show_app_labels")
        val DRAWER_SORT = stringPreferencesKey("drawer_sort")
        val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val AUTO_FOCUS_DRAWER_SEARCH = booleanPreferencesKey("auto_focus_drawer_search")
        val ZEN_MODE = booleanPreferencesKey("zen_mode")
        val AUTO_SEED_COMPLETED = booleanPreferencesKey("auto_seed_completed")
    }

    val settingsFlow: Flow<LauncherSettings> = context.launcherDataStore.data.map { prefs ->
        LauncherSettings(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            accent = AccentOption.fromKey(prefs[Keys.ACCENT]),
            wallpaper = WallpaperOption.fromKey(prefs[Keys.WALLPAPER] ?: WallpaperOption.FROST.key),
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH],
            wallpaperDim = prefs[Keys.WALLPAPER_DIM] ?: 0.08f,
            clockStyle = ClockStyle.fromKey(prefs[Keys.CLOCK_STYLE] ?: ClockStyle.HORIZONTAL.key),
            use24HourClock = prefs[Keys.USE_24_HOUR] ?: false,
            homeLayout = HomeLayoutStyle.fromKey(prefs[Keys.HOME_LAYOUT] ?: HomeLayoutStyle.GRID.key),
            gridColumns = prefs[Keys.GRID_COLUMNS] ?: 4,
            iconShape = IconShapeOption.fromKey(prefs[Keys.ICON_SHAPE] ?: IconShapeOption.CIRCLE.key),
            iconScale = (prefs[Keys.ICON_SCALE] ?: 1.0f).coerceIn(0.85f, 1.15f),
            iconPackPackage = prefs[Keys.ICON_PACK_PACKAGE]?.takeIf { it.isNotBlank() },
            monochromeIcons = prefs[Keys.MONOCHROME_ICONS] ?: false,
            showAppLabels = prefs[Keys.SHOW_APP_LABELS] ?: true,
            drawerSort = DrawerSortOption.fromKey(prefs[Keys.DRAWER_SORT]),
            swipeDownAction = SwipeDownAction.fromKey(prefs[Keys.SWIPE_DOWN_ACTION]),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            autoFocusDrawerSearch = prefs[Keys.AUTO_FOCUS_DRAWER_SEARCH] ?: false,
            zenModeEnabled = prefs[Keys.ZEN_MODE] ?: false,
            autoSeedCompleted = prefs[Keys.AUTO_SEED_COMPLETED] ?: false,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.launcherDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setAccent(accent: AccentOption) {
        context.launcherDataStore.edit { it[Keys.ACCENT] = accent.key }
    }

    suspend fun setWallpaper(wallpaper: WallpaperOption, customPath: String? = null) {
        context.launcherDataStore.edit {
            it[Keys.WALLPAPER] = wallpaper.key
            if (customPath != null) {
                it[Keys.CUSTOM_WALLPAPER_PATH] = customPath
            }
        }
    }

    suspend fun setWallpaperDim(dim: Float) {
        context.launcherDataStore.edit { it[Keys.WALLPAPER_DIM] = dim.coerceIn(0f, 0.7f) }
    }

    suspend fun setClockStyle(style: ClockStyle) {
        context.launcherDataStore.edit { it[Keys.CLOCK_STYLE] = style.key }
    }

    suspend fun setUse24Hour(use24: Boolean) {
        context.launcherDataStore.edit { it[Keys.USE_24_HOUR] = use24 }
    }

    suspend fun setHomeLayout(layout: HomeLayoutStyle) {
        context.launcherDataStore.edit { it[Keys.HOME_LAYOUT] = layout.key }
    }

    suspend fun setGridColumns(columns: Int) {
        context.launcherDataStore.edit { it[Keys.GRID_COLUMNS] = columns.coerceIn(4, 5) }
    }

    suspend fun setIconShape(shape: IconShapeOption) {
        context.launcherDataStore.edit { it[Keys.ICON_SHAPE] = shape.key }
    }

    suspend fun setIconScale(scale: Float) {
        context.launcherDataStore.edit { it[Keys.ICON_SCALE] = scale.coerceIn(0.85f, 1.15f) }
    }

    suspend fun setIconPack(packageName: String?) {
        context.launcherDataStore.edit {
            if (packageName.isNullOrBlank()) {
                it.remove(Keys.ICON_PACK_PACKAGE)
            } else {
                it[Keys.ICON_PACK_PACKAGE] = packageName
            }
        }
    }

    suspend fun setMonochromeIcons(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.MONOCHROME_ICONS] = enabled }
    }

    suspend fun setShowAppLabels(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_APP_LABELS] = show }
    }

    suspend fun setDrawerSort(sort: DrawerSortOption) {
        context.launcherDataStore.edit { it[Keys.DRAWER_SORT] = sort.key }
    }

    suspend fun setSwipeDownAction(action: SwipeDownAction) {
        context.launcherDataStore.edit { it[Keys.SWIPE_DOWN_ACTION] = action.key }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setAutoFocusDrawerSearch(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.AUTO_FOCUS_DRAWER_SEARCH] = enabled }
    }

    suspend fun setZenMode(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.ZEN_MODE] = enabled }
    }

    suspend fun markAutoSeedCompleted() {
        context.launcherDataStore.edit { it[Keys.AUTO_SEED_COMPLETED] = true }
    }

    suspend fun resetDefaults() {
        context.launcherDataStore.edit { it.clear() }
    }
}
