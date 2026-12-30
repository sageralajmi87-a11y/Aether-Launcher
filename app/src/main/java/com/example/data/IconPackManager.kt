package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.res.ResourcesCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

@Immutable
data class IconPackInfo(
    val packageName: String,
    val label: String,
    val previewIcon: ImageBitmap? = null,
)

/**
 * Supports standard Android icon packs (ADW, Nova, Apex, Lawnchair, Go, Atom)
 * by parsing their appfilter.xml component-to-drawable mappings.
 */
class IconPackManager(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    @Volatile
    private var loadedPackPackage: String? = null
    @Volatile
    private var loadedResources: Resources? = null
    @Volatile
    private var componentToDrawable: Map<String, String> = emptyMap()
    @Volatile
    private var packageToDrawable: Map<String, String> = emptyMap()

    suspend fun getInstalledIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.gau.go.launcherex.theme",
            "com.anddoes.launcher.THEME",
            "com.teslacoilsw.launcher.THEME",
            "com.dlto.atom.launcher.THEME",
            "com.fede.launcher.THEME_ICONPACK",
        )
        val seen = HashSet<String>()
        val results = mutableListOf<IconPackInfo>()

        for (action in actions) {
            val intent = Intent(action)
            val resolved = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.queryIntentActivities(intent, 0)
                }
            }.getOrDefault(emptyList())

            for (info in resolved) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || !seen.add(pkg)) continue
                val label = runCatching { info.loadLabel(packageManager)?.toString() }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: pkg
                val preview = runCatching {
                    val drawable = info.loadIcon(packageManager) ?: packageManager.getApplicationIcon(pkg)
                    drawableToBitmap(drawable, 96).asImageBitmap()
                }.getOrNull()
                results.add(IconPackInfo(packageName = pkg, label = label, previewIcon = preview))
            }
        }
        results.sortedBy { it.label.lowercase() }
    }

    suspend fun loadIconPack(packPackage: String?): Boolean = withContext(Dispatchers.IO) {
        if (packPackage.isNullOrBlank()) {
            clear()
            return@withContext true
        }
        if (packPackage == loadedPackPackage && loadedResources != null) {
            return@withContext true
        }
        val res = runCatching { packageManager.getResourcesForApplication(packPackage) }.getOrNull()
        if (res == null) {
            clear()
            return@withContext false
        }

        val compMap = HashMap<String, String>(512)
        val pkgMap = HashMap<String, String>(512)

        val parsed = parseAppFilterFromXml(res, packPackage, compMap, pkgMap) ||
            parseAppFilterFromAssets(res, compMap, pkgMap)

        if (!parsed && compMap.isEmpty()) {
            // Even if appfilter wasn't found, clear so we cleanly fall back to system icons
            clear()
            return@withContext false
        }

        loadedPackPackage = packPackage
        loadedResources = res
        componentToDrawable = compMap
        packageToDrawable = pkgMap
        true
    }

    fun clear() {
        loadedPackPackage = null
        loadedResources = null
        componentToDrawable = emptyMap()
        packageToDrawable = emptyMap()
    }

    fun loadDrawableForApp(packageName: String, activityName: String): Drawable? {
        val packPkg = loadedPackPackage ?: return null
        val res = loadedResources ?: return null

        val exactKey = "$packageName/$activityName"
        val drawableName = componentToDrawable[exactKey]
            ?: packageToDrawable[packageName]
            ?: return null

        val resId = res.getIdentifier(drawableName, "drawable", packPkg)
        if (resId == 0) return null
        return runCatching { ResourcesCompat.getDrawable(res, resId, null) }.getOrNull()
    }

    private fun parseAppFilterFromXml(
        res: Resources,
        packPackage: String,
        compMap: MutableMap<String, String>,
        pkgMap: MutableMap<String, String>,
    ): Boolean {
        val xmlId = res.getIdentifier("appfilter", "xml", packPackage)
        if (xmlId == 0) return false
        return runCatching {
            res.getXml(xmlId).use { parser ->
                parseAppFilter(parser, compMap, pkgMap)
            }
            compMap.isNotEmpty()
        }.getOrDefault(false)
    }

    private fun parseAppFilterFromAssets(
        res: Resources,
        compMap: MutableMap<String, String>,
        pkgMap: MutableMap<String, String>,
    ): Boolean {
        return runCatching {
            res.assets.open("appfilter.xml").use { input ->
                val factory = XmlPullParserFactory.newInstance()
                val parser = factory.newPullParser()
                parser.setInput(input, "UTF-8")
                parseAppFilter(parser, compMap, pkgMap)
            }
            compMap.isNotEmpty()
        }.getOrDefault(false)
    }

    private fun parseAppFilter(
        parser: XmlPullParser,
        compMap: MutableMap<String, String>,
        pkgMap: MutableMap<String, String>,
    ) {
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                    val cleaned = component
                        .removePrefix("ComponentInfo{")
                        .removeSuffix("}")
                    val slashIdx = cleaned.indexOf('/')
                    if (slashIdx > 0) {
                        val pkg = cleaned.substring(0, slashIdx)
                        val actRaw = cleaned.substring(slashIdx + 1)
                        val act = if (actRaw.startsWith(".")) pkg + actRaw else actRaw
                        compMap["$pkg/$act"] = drawable
                        if (pkg !in pkgMap) {
                            pkgMap[pkg] = drawable
                        }
                    }
                }
            }
            eventType = parser.next()
        }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
