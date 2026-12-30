package com.pebble.icons.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.pebble.icons.data.IconStyle
import com.pebble.icons.data.LayerEntity
import com.pebble.icons.iconpack.AppFilterParser
import com.pebble.icons.iconpack.IconMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class DetectedLauncher(
    val packageName: String,
    val label: String,
    val isDefault: Boolean,
    val supportsIconPackApi: Boolean,
)

class ExportManager(private val context: Context) {
    private val pm: PackageManager = context.packageManager

    companion object {
        private val KNOWN_ICON_PACK_LAUNCHERS = setOf(
            "app.lawnchair",
            "app.lawnchair.play",
            "app.lawnchair.nightly",
            "ch.deletescape.lawnchair.plah",
            "com.teslacoilsw.launcher",
            "bitpit.launcher",
            "ginlemon.flowerfree",
            "ginlemon.flowerpro",
            "com.actionlauncher.playstore",
            "com.anddoes.launcher",
            "projekt.launcher",
            "com.microsoft.launcher",
            "com.mi.android.globallauncher",
        )
    }

    fun detectLaunchers(): List<DetectedLauncher> {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val defaultPkg = runCatching {
            pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        }.getOrNull()

        val allHome = runCatching {
            pm.queryIntentActivities(homeIntent, 0)
        }.getOrDefault(emptyList())

        val seen = LinkedHashSet<String>()
        val results = mutableListOf<DetectedLauncher>()
        allHome.forEach { info ->
            val pkg = info.activityInfo?.packageName ?: return@forEach
            if (!seen.add(pkg)) return@forEach
            val label = runCatching { info.loadLabel(pm)?.toString() }.getOrNull()
                ?.takeIf { it.isNotBlank() } ?: pkg
            val supportsApi = pkg in KNOWN_ICON_PACK_LAUNCHERS ||
                label.contains("lawnchair", ignoreCase = true) ||
                label.contains("nova", ignoreCase = true) ||
                label.contains("niagara", ignoreCase = true) ||
                label.contains("smart launcher", ignoreCase = true) ||
                label.contains("apex", ignoreCase = true) ||
                label.contains("action", ignoreCase = true)
            results += DetectedLauncher(
                packageName = pkg,
                label = label,
                isDefault = pkg == defaultPkg,
                supportsIconPackApi = supportsApi,
            )
        }
        return results.sortedWith(
            compareByDescending<DetectedLauncher> { it.isDefault }
                .thenByDescending { it.supportsIconPackApi }
                .thenBy { it.label.lowercase() },
        )
    }

    /**
     * Attempts to apply an already-installed icon pack package using launcher-specific intents,
     * falling back to the launcher's App Info screen if unsupported.
     * Returns a user-facing status message describing what happened.
     */
    fun launchLauncherIconSettings(
        launcher: DetectedLauncher,
        installedPackPackage: String?,
    ): String {
        val packPkg = installedPackPackage ?: context.packageName
        // Nova Launcher exact apply intent
        if (launcher.packageName == "com.teslacoilsw.launcher") {
            val novaIntent = Intent("com.teslacoilsw.launcher.APPLY_ICON_THEME").apply {
                setPackage("com.teslacoilsw.launcher")
                putExtra("com.teslacoilsw.launcher.extra.ICON_THEME_TYPE", "grid")
                putExtra("com.teslacoilsw.launcher.extra.ICON_THEME_PACKAGE", packPkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStartActivity(novaIntent)) {
                return "Opened Nova Launcher icon theme apply."
            }
        }

        // Known Icon Pack API apply/theme intents
        val candidateActions = listOf(
            "app.lawnchair.APPLY_ICONS",
            "ginlemon.smartlauncher.SET_GSLTHEME",
            "org.adw.launcher.SET_THEME",
            "com.gau.go.launcherex.theme",
            "com.fede.launcher.THEME_ICONPACK",
        )
        for (action in candidateActions) {
            val intent = Intent(action).apply {
                setPackage(launcher.packageName)
                putExtra("packageName", packPkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStartActivity(intent)) {
                return "Opened ${launcher.label} icon pack settings."
            }
        }

        // Try launching the launcher's main settings/activity
        val launchIntent = pm.getLaunchIntentForPackage(launcher.packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launchIntent != null && tryStartActivity(launchIntent)) {
            return "Opened ${launcher.label}. Pick your exported pack or use Pinned Shortcuts."
        }

        // Final honest fallback: App Info settings
        val appInfoIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", launcher.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        tryStartActivity(appInfoIntent)
        return "Direct apply isn't supported by ${launcher.label}. Opened app info — use Pin Shortcut for instant custom icons!"
    }

    private fun tryStartActivity(intent: Intent): Boolean = runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    /**
     * Pins a custom icon shortcut directly to the Android home screen (works on OriginOS & any launcher).
     */
    fun pinShortcutForApp(style: IconStyle, bitmap: Bitmap): Result<String> = runCatching {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            error("Pinned shortcuts aren't supported by the current launcher.")
        }
        val launchIntent = pm.getLaunchIntentForPackage(style.packageName)
            ?: error("Could not find launch intent for ${style.appLabel}.")
        launchIntent.action = Intent.ACTION_VIEW
        val shortcut = ShortcutInfoCompat.Builder(context, "pebble_${style.packageName}")
            .setShortLabel(style.appLabel.take(24))
            .setLongLabel(style.appLabel)
            .setIcon(IconCompat.createWithBitmap(bitmap))
            .setIntent(launchIntent)
            .build()
        val ok = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        if (!ok) error("Launcher declined the pin shortcut request.")
        "Requested pinned shortcut for ${style.appLabel}."
    }

    /**
     * Exports an Icon Pack API compatible ZIP archive (res/drawable-nodpi PNG icons, appfilter.xml,
     * drawable.xml, icon_pack.xml) into Downloads via MediaStore and returns a shareable Uri.
     */
    suspend fun exportIconPackZip(styles: List<IconStyle>): Result<Pair<String, Uri?>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                val fileName = "PebbleIcons_$stamp.zip"
                val zipBytes = buildPackZipBytes(styles)

                var shareUri: Uri? = null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/zip")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/PebbleIcons")
                    }
                    val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    if (uri != null) {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(zipBytes) }
                        shareUri = uri
                    }
                }

                // Also write to cache/exports so FileProvider sharing always works reliably.
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val cacheFile = File(exportDir, fileName)
                FileOutputStream(cacheFile).use { it.write(zipBytes) }
                if (shareUri == null) {
                    shareUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
                }

                "Saved $fileName (${zipBytes.size / 1024} KB) to Downloads/PebbleIcons" to shareUri
            }
        }

    private fun buildPackZipBytes(styles: List<IconStyle>): ByteArray {
        val baos = ByteArrayOutputStream()
        val filterItems = mutableListOf<Pair<String, String>>()
        val drawables = mutableListOf<String>()
        val usedSlugs = HashSet<String>()

        ZipOutputStream(baos).use { zos ->
            styles.forEach { style ->
                val baseSlug = IconMatcher.toDrawableSlug(style.appLabel)
                var slug = baseSlug
                var counter = 2
                while (!usedSlugs.add(slug)) {
                    slug = "${baseSlug}_$counter"
                    counter++
                }
                val bmp = style.renderedPngPath?.let { path ->
                    val f = File(path)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
                }
                if (bmp != null) {
                    zos.putNextEntry(ZipEntry("res/drawable-nodpi/$slug.png"))
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, zos)
                    zos.closeEntry()
                    val comp = if (style.activityName.isNotBlank()) {
                        "ComponentInfo{${style.packageName}/${style.activityName}}"
                    } else {
                        "ComponentInfo{${style.packageName}/${style.packageName}.MainActivity}"
                    }
                    filterItems += comp to slug
                    drawables += slug
                }
            }

            fun writeTextEntry(name: String, text: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(text.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            writeTextEntry("appfilter.xml", AppFilterParser.buildAppFilterXml(filterItems))
            writeTextEntry("drawable.xml", AppFilterParser.buildDrawableXml(drawables))
            writeTextEntry("icon_pack.xml", AppFilterParser.buildIconPackXml(drawables))
            writeTextEntry(
                "README.txt",
                "Exported by Pebble Icons.\nContains ${drawables.size} custom icons with Icon Pack API XML metadata.\nNote: On-device APK compilation is planned after v1.",
            )
        }
        return baos.toByteArray()
    }

    fun serializePebbleJson(
        styles: List<IconStyle>,
        layersByPkg: Map<String, List<LayerEntity>>,
        swatches: List<Long>,
    ): String {
        val root = JSONObject()
        root.put("format", "pebble-style-v1")
        root.put("exportedAtMs", System.currentTimeMillis())

        val swatchArr = JSONArray()
        swatches.forEach { swatchArr.put(it) }
        root.put("swatches", swatchArr)

        val stylesArr = JSONArray()
        styles.forEach { s ->
            val obj = JSONObject().apply {
                put("packageName", s.packageName)
                put("activityName", s.activityName)
                put("appLabel", s.appLabel)
                put("presetName", s.presetName)
                put("sourceType", s.sourceType)
                put("sourcePackId", s.sourcePackId ?: JSONObject.NULL)
                put("sourceDrawableName", s.sourceDrawableName ?: JSONObject.NULL)
                put("sourceGlyphKey", s.sourceGlyphKey ?: JSONObject.NULL)
                put("sourceEmojiText", s.sourceEmojiText ?: JSONObject.NULL)
                put("backdropType", s.backdropType)
                put("gradientStyle", s.gradientStyle)
                put("gradientAngleDeg", s.gradientAngleDeg.toDouble())
                put("backdropColorsCsv", s.backdropColorsCsv)
                put("glyphTintHex", s.glyphTintHex)
                put("glyphTintEnabled", s.glyphTintEnabled)
                put("glyphScale", s.glyphScale.toDouble())
                put("glyphOffsetX", s.glyphOffsetX.toDouble())
                put("glyphOffsetY", s.glyphOffsetY.toDouble())
                put("glyphRotation", s.glyphRotation.toDouble())
                put("glyphFlipX", s.glyphFlipX)
                put("glyphFlipY", s.glyphFlipY)
                put("glyphOpacity", s.glyphOpacity.toDouble())
                put("dropShadow", s.dropShadow.toDouble())
                put("innerGlow", s.innerGlow.toDouble())
                put("glassBlur", s.glassBlur.toDouble())
                put("noiseGrain", s.noiseGrain.toDouble())
                put("outlineWidth", s.outlineWidth.toDouble())
                put("outlineColorHex", s.outlineColorHex)
                put("duotoneAmount", s.duotoneAmount.toDouble())
                put("bevelHighlight", s.bevelHighlight.toDouble())
                put("updatedAtMs", s.updatedAtMs)
            }
            val layersArr = JSONArray()
            layersByPkg[s.packageName].orEmpty().forEach { l ->
                layersArr.put(
                    JSONObject().apply {
                        put("name", l.name)
                        put("kind", l.kind)
                        put("sortOrder", l.sortOrder)
                        put("opacity", l.opacity.toDouble())
                        put("blendModeName", l.blendModeName)
                        put("locked", l.locked)
                        put("visible", l.visible)
                    },
                )
            }
            obj.put("layers", layersArr)
            stylesArr.put(obj)
        }
        root.put("styles", stylesArr)
        return root.toString(2)
    }

    fun parsePebbleJson(json: String): Result<Pair<List<IconStyle>, Map<String, List<LayerEntity>>>> = runCatching {
        val root = JSONObject(json)
        val stylesArr = root.optJSONArray("styles") ?: error("Invalid .pebble file: missing styles array.")
        val styles = mutableListOf<IconStyle>()
        val layersMap = mutableMapOf<String, List<LayerEntity>>()

        for (i in 0 until stylesArr.length()) {
            val o = stylesArr.getJSONObject(i)
            val pkg = o.getString("packageName")
            styles += IconStyle(
                packageName = pkg,
                activityName = o.optString("activityName", ""),
                appLabel = o.optString("appLabel", pkg),
                presetName = o.optString("presetName", "Custom"),
                sourceType = o.optString("sourceType", "ORIGINAL"),
                sourcePackId = o.optString("sourcePackId").takeIf { it.isNotBlank() && it != "null" },
                sourceDrawableName = o.optString("sourceDrawableName").takeIf { it.isNotBlank() && it != "null" },
                sourceGlyphKey = o.optString("sourceGlyphKey").takeIf { it.isNotBlank() && it != "null" },
                sourceEmojiText = o.optString("sourceEmojiText").takeIf { it.isNotBlank() && it != "null" },
                backdropType = o.optString("backdropType", "GRADIENT"),
                gradientStyle = o.optString("gradientStyle", "LINEAR"),
                gradientAngleDeg = o.optDouble("gradientAngleDeg", 135.0).toFloat(),
                backdropColorsCsv = o.optString("backdropColorsCsv", "#FF2563EB,#FFC8297D"),
                glyphTintHex = o.optLong("glyphTintHex", 0xFFFFFFFFL),
                glyphTintEnabled = o.optBoolean("glyphTintEnabled", false),
                glyphScale = o.optDouble("glyphScale", 0.72).toFloat(),
                glyphOffsetX = o.optDouble("glyphOffsetX", 0.0).toFloat(),
                glyphOffsetY = o.optDouble("glyphOffsetY", 0.0).toFloat(),
                glyphRotation = o.optDouble("glyphRotation", 0.0).toFloat(),
                glyphFlipX = o.optBoolean("glyphFlipX", false),
                glyphFlipY = o.optBoolean("glyphFlipY", false),
                glyphOpacity = o.optDouble("glyphOpacity", 1.0).toFloat(),
                dropShadow = o.optDouble("dropShadow", 0.35).toFloat(),
                innerGlow = o.optDouble("innerGlow", 0.64).toFloat(),
                glassBlur = o.optDouble("glassBlur", 18.0).toFloat(),
                noiseGrain = o.optDouble("noiseGrain", 0.0).toFloat(),
                outlineWidth = o.optDouble("outlineWidth", 0.0).toFloat(),
                outlineColorHex = o.optLong("outlineColorHex", 0xFFFFFFFFL),
                duotoneAmount = o.optDouble("duotoneAmount", 0.0).toFloat(),
                bevelHighlight = o.optDouble("bevelHighlight", 0.25).toFloat(),
                updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis()),
            )
            val lArr = o.optJSONArray("layers")
            if (lArr != null) {
                val parsedLayers = mutableListOf<LayerEntity>()
                for (j in 0 until lArr.length()) {
                    val lo = lArr.getJSONObject(j)
                    parsedLayers += LayerEntity(
                        ownerPackage = pkg,
                        name = lo.optString("name", "Layer ${j + 1}"),
                        kind = lo.optString("kind", "GLYPH"),
                        sortOrder = lo.optInt("sortOrder", j),
                        opacity = lo.optDouble("opacity", 1.0).toFloat(),
                        blendModeName = lo.optString("blendModeName", "SRC_OVER"),
                        locked = lo.optBoolean("locked", false),
                        visible = lo.optBoolean("visible", true),
                    )
                }
                layersMap[pkg] = parsedLayers
            }
        }
        styles to layersMap
    }

    suspend fun writePebbleShareFile(json: String): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "PebbleStyles_$stamp.pebble")
            file.writeText(json, Charsets.UTF_8)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    fun shareUri(uri: Uri, mimeType: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun sharePlainText(text: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }
}
