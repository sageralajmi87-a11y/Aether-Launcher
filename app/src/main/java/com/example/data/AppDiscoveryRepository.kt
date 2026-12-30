package com.example.data

import android.app.SearchManager
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class InstalledAppRaw(
    val packageName: String,
    val activityName: String,
    val label: String,
    val firstInstallTime: Long,
    val versionName: String,
    val isSystemApp: Boolean,
)

class AppDiscoveryRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val iconCache = LruCache<String, ImageBitmap>(250)
    private val iconPackManager = IconPackManager(context)
    private val selfPackage: String = context.packageName

    @Volatile
    private var appActivityMap: Map<String, String> = emptyMap()
    @Volatile
    private var activeIconPackPackage: String? = null

    suspend fun loadInstalledApps(): List<InstalledAppRaw> = withContext(Dispatchers.IO) {
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(mainIntent, 0)
        }

        val seen = HashSet<String>()
        resolveInfos.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            val act = info.activityInfo?.name ?: return@mapNotNull null
            if (pkg == selfPackage || !seen.add(pkg)) return@mapNotNull null

            val label = runCatching { info.loadLabel(packageManager)?.toString() }
                .getOrNull()
                ?.takeIf { it.isNotBlank() } ?: pkg

            val pkgInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getPackageInfo(pkg, 0)
                }
            }.getOrNull()

            val isSystem = (info.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            InstalledAppRaw(
                packageName = pkg,
                activityName = act,
                label = label,
                firstInstallTime = pkgInfo?.firstInstallTime ?: 0L,
                versionName = pkgInfo?.versionName.orEmpty(),
                isSystemApp = isSystem,
            )
        }.sortedBy { it.label.lowercase() }.also { list ->
            appActivityMap = list.associate { it.packageName to it.activityName }
        }
    }

    suspend fun getInstalledIconPacks(): List<IconPackInfo> = iconPackManager.getInstalledIconPacks()

    suspend fun applyIconPack(packPackage: String?): Boolean {
        val loaded = iconPackManager.loadIconPack(packPackage)
        activeIconPackPackage = if (loaded && !packPackage.isNullOrBlank()) packPackage else null
        iconCache.evictAll()
        return loaded
    }

    private fun resolveAppDrawable(packageName: String): Drawable? {
        if (activeIconPackPackage != null) {
            val activityName = appActivityMap[packageName].orEmpty()
            val packDrawable = iconPackManager.loadDrawableForApp(packageName, activityName)
            if (packDrawable != null) return packDrawable
        }
        return runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
    }

    suspend fun getAppIcon(packageName: String): ImageBitmap? = withContext(Dispatchers.IO) {
        iconCache.get(packageName)?.let { return@withContext it }
        val drawable = resolveAppDrawable(packageName) ?: return@withContext null
        val bitmap = drawableToBitmap(drawable, sizePx = 120).asImageBitmap()
        iconCache.put(packageName, bitmap)
        bitmap
    }

    suspend fun prewarmIcons(packageNames: List<String>) = withContext(Dispatchers.IO) {
        for (pkg in packageNames) {
            if (iconCache.get(pkg) != null) continue
            val drawable = resolveAppDrawable(pkg) ?: continue
            val bitmap = drawableToBitmap(drawable, sizePx = 120).asImageBitmap()
            iconCache.put(pkg, bitmap)
        }
    }

    fun getCachedIcon(packageName: String): ImageBitmap? = iconCache.get(packageName)

    fun evictIcon(packageName: String) {
        iconCache.remove(packageName)
    }

    fun clearIconCache() {
        iconCache.evictAll()
    }

    fun launchApp(packageName: String, activityName: String): Boolean {
        val explicit = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(packageName, activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        return runCatching {
            context.startActivity(explicit)
            true
        }.recoverCatching {
            val fallback = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } ?: return@recoverCatching false
            context.startActivity(fallback)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafely(intent)
    }

    fun requestUninstall(packageName: String): Boolean {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafely(intent)
    }

    fun launchCamera(): Boolean {
        val intent = Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafely(intent)) return true
        val fallback = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafely(fallback)
    }

    fun launchDialer(): Boolean {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafely(intent)
    }

    fun launchClock(): Boolean {
        val intent = Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafely(intent)
    }

    fun launchWebSearch(query: String): Boolean {
        val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafely(searchIntent)) return true
        val encoded = Uri.encode(query)
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafely(browserIntent)
    }

    fun launchPlayStoreSearch(query: String): Boolean {
        val encoded = Uri.encode(query)
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$encoded")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafely(market)) return true
        val web = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/search?q=$encoded&c=apps")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafely(web)
    }

    suspend fun copyCustomWallpaper(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(context.filesDir, "custom_wallpaper.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            target.absolutePath
        }.getOrNull()
    }

    suspend fun setDeviceWallpaper(
        option: WallpaperOption,
        customPath: String?,
        target: WallpaperTarget,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = when {
                option == WallpaperOption.CUSTOM && !customPath.isNullOrBlank() -> {
                    decodeSampledBitmapFromFile(customPath, maxDim = 2400)
                }
                option.resId != null -> {
                    decodeSampledBitmapFromResource(option.resId, maxDim = 2400)
                }
                else -> null
            } ?: return@withContext false

            val wallpaperManager = WallpaperManager.getInstance(context)
            val flags = when (target) {
                WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }
            wallpaperManager.setBitmap(bitmap, null, true, flags)
            if (!bitmap.isRecycled) bitmap.recycle()
            true
        }.getOrDefault(false)
    }

    private fun decodeSampledBitmapFromResource(resId: Int, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val sample = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        return BitmapFactory.decodeResource(
            context.resources,
            resId,
            BitmapFactory.Options().apply { inSampleSize = sample }
        )
    }

    private fun decodeSampledBitmapFromFile(path: String, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val sample = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        return BitmapFactory.decodeFile(
            path,
            BitmapFactory.Options().apply { inSampleSize = sample }
        )
    }

    private fun computeSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = maxOf(width, height)
        while (largest / sample > maxDim) {
            sample *= 2
        }
        return sample
    }

    private fun startSafely(intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    /**
     * Intelligently selects real installed apps to populate the initial 4-icon Pixel Dock,
     * Favorites, and Folders on first launch without fabricating any mock apps.
     */
    suspend fun seedInitialLayoutIfNeeded(
        rawApps: List<InstalledAppRaw>,
        appMetaDao: AppMetaDao,
        folderDao: FolderDao,
    ) {
        if (rawApps.isEmpty()) return

        val dockMatchers = listOf(
            listOf("dialer", "phone", "telecom"),
            listOf("messaging", "mms", "messages", "sms"),
            listOf("chrome", "browser", "firefox", "brave", "opera"),
            listOf("camera"),
        )
        val dockPkgs = mutableListOf<String>()
        dockMatchers.forEach { keywords ->
            if (dockPkgs.size >= 4) return@forEach
            val match = rawApps.firstOrNull { app ->
                app.packageName !in dockPkgs &&
                    keywords.any { kw ->
                        app.packageName.lowercase().contains(kw) || app.label.lowercase().contains(kw)
                    }
            }
            if (match != null) dockPkgs.add(match.packageName)
        }
        if (dockPkgs.size < 4) {
            rawApps.filter { it.packageName !in dockPkgs }
                .take(4 - dockPkgs.size)
                .forEach { dockPkgs.add(it.packageName) }
        }

        val dailyFolderId = folderDao.upsert(FolderEntity(name = "Daily", iconKey = "bolt", colorIndex = 0, sortOrder = 0))
        val mediaFolderId = folderDao.upsert(FolderEntity(name = "Media", iconKey = "play", colorIndex = 2, sortOrder = 1))
        val systemFolderId = folderDao.upsert(FolderEntity(name = "Tools", iconKey = "tune", colorIndex = 1, sortOrder = 2))

        val favKeywords = listOf(
            "camera", "chrome", "browser", "calendar", "photos", "gallery",
            "maps", "clock", "deskclock", "gmail", "mail", "youtube", "music", "files", "documents"
        )
        val favoritePkgs = mutableListOf<String>()
        favKeywords.forEach { kw ->
            if (favoritePkgs.size >= 6) return@forEach
            val match = rawApps.firstOrNull { app ->
                app.packageName !in favoritePkgs &&
                    (app.packageName.lowercase().contains(kw) || app.label.lowercase().contains(kw))
            }
            if (match != null) favoritePkgs.add(match.packageName)
        }
        if (favoritePkgs.size < 6) {
            rawApps.filter { it.packageName !in favoritePkgs }
                .take(6 - favoritePkgs.size)
                .forEach { favoritePkgs.add(it.packageName) }
        }

        val dailyKw = listOf("dialer", "phone", "messaging", "mms", "messages", "calendar", "mail", "gmail", "contacts")
        val mediaKw = listOf("camera", "gallery", "photos", "youtube", "music", "video", "media", "sound", "player", "recorder")
        val toolsKw = listOf("settings", "calculator", "clock", "deskclock", "files", "documents", "chrome", "browser", "maps")

        val metaRows = rawApps.mapIndexed { _, app ->
            val pkgLower = app.packageName.lowercase()
            val lblLower = app.label.lowercase()
            val folderId = when {
                dailyKw.any { pkgLower.contains(it) || lblLower.contains(it) } -> dailyFolderId
                mediaKw.any { pkgLower.contains(it) || lblLower.contains(it) } -> mediaFolderId
                toolsKw.any { pkgLower.contains(it) || lblLower.contains(it) } -> systemFolderId
                else -> null
            }
            val dockIdx = dockPkgs.indexOf(app.packageName)
            val favIdx = favoritePkgs.indexOf(app.packageName)
            AppMetaEntity(
                packageName = app.packageName,
                isFavorite = favIdx >= 0,
                favoriteOrder = if (favIdx >= 0) favIdx else Int.MAX_VALUE,
                isInDock = dockIdx >= 0,
                dockOrder = if (dockIdx >= 0) dockIdx else Int.MAX_VALUE,
                folderId = folderId,
            )
        }
        appMetaDao.upsertAll(metaRows)
    }
}
