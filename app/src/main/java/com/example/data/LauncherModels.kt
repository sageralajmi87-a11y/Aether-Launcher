package com.example.data

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.example.R
import com.example.ui.theme.AccentOption

enum class WallpaperOption(
    val key: String,
    val label: String,
    @DrawableRes val resId: Int?,
    val suggestsDarkTheme: Boolean,
) {
    OBSIDIAN("obsidian", "Obsidian", R.drawable.img_wall_obsidian, true),
    DUNES("dunes", "Dunes", R.drawable.img_wall_dunes, true),
    AURORA("aurora", "Aurora", R.drawable.img_wall_aurora, true),
    FROST("frost", "Alabaster", R.drawable.img_wall_frost, false),
    CUSTOM("custom", "Photo", null, true),
    SYSTEM("system", "System", null, true);

    companion object {
        fun fromKey(key: String?): WallpaperOption = entries.firstOrNull { it.key == key } ?: OBSIDIAN
    }
}

enum class ClockStyle(val key: String, val label: String) {
    HORIZONTAL("horizontal", "Date"),
    STACKED("stacked", "Clock"),
    EDITORIAL("editorial", "Compact");

    companion object {
        fun fromKey(key: String?): ClockStyle = entries.firstOrNull { it.key == key } ?: HORIZONTAL
    }
}

enum class HomeLayoutStyle(val key: String, val label: String) {
    LIST("list", "Focus List"),
    GRID("grid", "Glass Grid");

    companion object {
        fun fromKey(key: String?): HomeLayoutStyle = entries.firstOrNull { it.key == key } ?: LIST
    }
}

enum class IconShapeOption(val key: String, val label: String) {
    CIRCLE("circle", "Circle"),
    SQUIRCLE("squircle", "Squircle"),
    ROUNDED("rounded", "Square"),
    TEARDROP("teardrop", "Drop");

    companion object {
        fun fromKey(key: String?): IconShapeOption = entries.firstOrNull { it.key == key } ?: CIRCLE
    }
}

enum class DrawerSortOption(val key: String, val label: String) {
    ALPHABETICAL("alpha", "A–Z"),
    FREQUENT("frequent", "Most Used"),
    RECENT("recent", "Newest");

    companion object {
        fun fromKey(key: String?): DrawerSortOption = entries.firstOrNull { it.key == key } ?: ALPHABETICAL
    }
}

enum class DrawerFilterTab(val label: String) {
    ALL("All"),
    FREQUENT("Frequent"),
    RECENT("Newest"),
    HIDDEN("Hidden"),
}

enum class SwipeDownAction(val key: String, val label: String) {
    SEARCH("search", "Search"),
    SETTINGS("settings", "Wallpaper"),
    NONE("none", "Off");

    companion object {
        fun fromKey(key: String?): SwipeDownAction = entries.firstOrNull { it.key == key } ?: SEARCH
    }
}

enum class WallpaperTarget(val label: String) {
    HOME("Home screen"),
    LOCK("Lock screen"),
    BOTH("Home & lock screens"),
}

enum class ThemeMode(val key: String, val label: String) {
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    SYSTEM("system", "Device");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

@Immutable
data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accent: AccentOption = AccentOption.PIXEL_BLUE,
    val wallpaper: WallpaperOption = WallpaperOption.FROST,
    val customWallpaperPath: String? = null,
    val wallpaperDim: Float = 0.08f,
    val clockStyle: ClockStyle = ClockStyle.HORIZONTAL,
    val use24HourClock: Boolean = false,
    val homeLayout: HomeLayoutStyle = HomeLayoutStyle.GRID,
    val gridColumns: Int = 4,
    val iconShape: IconShapeOption = IconShapeOption.CIRCLE,
    val iconScale: Float = 1.0f,
    val iconPackPackage: String? = null,
    val monochromeIcons: Boolean = false,
    val showAppLabels: Boolean = true,
    val drawerSort: DrawerSortOption = DrawerSortOption.ALPHABETICAL,
    val swipeDownAction: SwipeDownAction = SwipeDownAction.SEARCH,
    val hapticsEnabled: Boolean = true,
    val autoFocusDrawerSearch: Boolean = false,
    val zenModeEnabled: Boolean = false,
    val autoSeedCompleted: Boolean = false,
)

@Immutable
data class AppItem(
    val packageName: String,
    val activityName: String,
    val originalLabel: String,
    val customLabel: String?,
    val isFavorite: Boolean,
    val favoriteOrder: Int,
    val isInDock: Boolean,
    val dockOrder: Int,
    val isHidden: Boolean,
    val launchCount: Int,
    val lastLaunchedAt: Long,
    val folderId: Long?,
    val firstInstallTime: Long,
    val versionName: String,
    val isSystemApp: Boolean,
) {
    val displayLabel: String
        get() = customLabel?.takeIf { it.isNotBlank() } ?: originalLabel

    val indexLetter: Char
        get() {
            val first = displayLabel.trim().firstOrNull()?.uppercaseChar() ?: '#'
            return if (first in 'A'..'Z') first else '#'
        }
}

@Immutable
data class SmartFolder(
    val id: Long,
    val name: String,
    val iconKey: String,
    val colorIndex: Int,
    val sortOrder: Int,
    val apps: List<AppItem> = emptyList(),
)

@Immutable
data class DevicePulse(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val batteryTempCelsius: Float = 0f,
    val storageUsedBytes: Long = 0L,
    val storageTotalBytes: Long = 0L,
    val ramUsedBytes: Long = 0L,
    val ramTotalBytes: Long = 0L,
    val totalInstalledApps: Int = 0,
    val totalLaunches: Int = 0,
) {
    val storageProgress: Float
        get() = if (storageTotalBytes > 0L) (storageUsedBytes.toFloat() / storageTotalBytes).coerceIn(0f, 1f) else 0f

    val ramProgress: Float
        get() = if (ramTotalBytes > 0L) (ramUsedBytes.toFloat() / ramTotalBytes).coerceIn(0f, 1f) else 0f
}
