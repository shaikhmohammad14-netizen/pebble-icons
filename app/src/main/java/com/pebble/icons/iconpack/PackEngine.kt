package com.pebble.icons.iconpack

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.LruCache
import com.pebble.icons.data.InstalledAppInfo
import com.pebble.icons.data.PackEntity
import com.pebble.icons.data.toSquareBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipInputStream

data class LoadedPackData(
    val entity: PackEntity,
    val entries: List<AppFilterEntry>,
    val drawables: List<String>,
    val matches: Map<String, IconMatchResult>,
    val zipFileMap: Map<String, File> = emptyMap(),
)

class PackEngine(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val packCache = HashMap<String, LoadedPackData>()
    private val drawableBitmapCache = LruCache<String, Bitmap>(240)
    private val zipRootDir: File get() = File(context.filesDir, "imported_packs").apply { mkdirs() }

    companion object {
        val ICON_PACK_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.gau.go.launcherex.theme",
            "com.fede.launcher.THEME_ICONPACK",
            "home.solo.launcher.free.THEMES",
            "org.adw.launcher.icons.ACTION_PICK_ICON",
        )
    }

    suspend fun scanAllPacks(
        installedApps: List<InstalledAppInfo>,
        existingPacks: List<PackEntity>,
        priorityOrder: List<String>,
    ): List<LoadedPackData> = withContext(Dispatchers.IO) {
        val discoveredPkgs = LinkedHashSet<String>()
        for (action in ICON_PACK_ACTIONS) {
            val resolved = runCatching { pm.queryIntentActivities(Intent(action), 0) }
                .getOrDefault(emptyList())
            for (info in resolved) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg != context.packageName) discoveredPkgs += pkg
            }
        }

        val loaded = mutableListOf<LoadedPackData>()
        for (pkg in discoveredPkgs) {
            loadInstalledPack(pkg, installedApps)?.let { loaded += it }
        }

        // Reload previously imported .zip packs from app storage
        existingPacks.filter { it.isZipImport && !it.zipExtractDir.isNullOrBlank() }.forEach { entity ->
            val dir = File(entity.zipExtractDir!!)
            if (dir.exists() && dir.isDirectory) {
                loaded += loadZipPackFromDir(entity, dir, installedApps)
            }
        }

        val priorityMap = priorityOrder.withIndex().associate { it.value to it.index }
        val sorted = loaded.sortedWith(
            compareBy<LoadedPackData> { priorityMap[it.entity.packId] ?: Int.MAX_VALUE }
                .thenBy { it.entity.name.lowercase() },
        ).mapIndexed { idx, data ->
            data.copy(entity = data.entity.copy(priorityOrder = idx))
        }

        synchronized(packCache) {
            packCache.clear()
            sorted.forEach { packCache[it.entity.packId] = it }
        }
        sorted
    }

    private fun loadInstalledPack(
        packageName: String,
        installedApps: List<InstalledAppInfo>,
    ): LoadedPackData? {
        return runCatching {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            val pkgInfo = pm.getPackageInfo(packageName, 0)
            val res = pm.getResourcesForApplication(packageName)
            val label = pm.getApplicationLabel(appInfo)?.toString()?.takeIf { it.isNotBlank() } ?: packageName

            val parsed = readAppFilterFromResources(res, packageName)
            val matches = IconMatcher.matchApps(
                apps = installedApps,
                packId = packageName,
                entries = parsed.entries,
                drawableNames = parsed.uniqueDrawables,
            ).associateBy { it.app.packageName }

            val entity = PackEntity(
                packId = packageName,
                name = label,
                packageName = packageName,
                versionName = pkgInfo.versionName ?: "1.0",
                author = "Installed Pack",
                isZipImport = false,
                zipExtractDir = null,
                iconCount = parsed.uniqueDrawables.size,
                matchedCount = matches.size,
                totalAppsCount = installedApps.size,
                licenseNote = "Installed APK · Icon Pack API",
                lastScannedMs = System.currentTimeMillis(),
            )
            LoadedPackData(
                entity = entity,
                entries = parsed.entries,
                drawables = parsed.uniqueDrawables,
                matches = matches,
            )
        }.getOrNull()
    }

    @SuppressLint("DiscouragedApi")
    private fun readAppFilterFromResources(res: Resources, packageName: String): ParsedAppFilter {
        // 1. Try res/xml/appfilter
        val xmlId = res.getIdentifier("appfilter", "xml", packageName)
        if (xmlId != 0) {
            val result = runCatching {
                res.getXml(xmlId).use { parser -> AppFilterParser.parse(parser) }
            }.getOrNull()
            if (result != null && result.entries.isNotEmpty()) return result
        }
        // 2. Fallback: assets/appfilter.xml
        val assetResult = runCatching {
            res.assets.open("appfilter.xml").use { AppFilterParser.parseStream(it) }
        }.getOrNull()
        if (assetResult != null && assetResult.entries.isNotEmpty()) return assetResult

        // 3. Fallback: res/raw/appfilter
        val rawId = res.getIdentifier("appfilter", "raw", packageName)
        if (rawId != 0) {
            val rawResult = runCatching {
                res.openRawResource(rawId).use { AppFilterParser.parseStream(it) }
            }.getOrNull()
            if (rawResult != null && rawResult.entries.isNotEmpty()) return rawResult
        }
        return ParsedAppFilter(emptyList(), emptyList())
    }

    suspend fun importZipPack(uri: Uri, installedApps: List<InstalledAppInfo>): Result<LoadedPackData> =
        withContext(Dispatchers.IO) {
            runCatching {
                val id = "zip:${UUID.randomUUID()}"
                val displayName = queryDisplayName(uri)
                    ?.removeSuffix(".zip")
                    ?.removeSuffix(".ZIP")
                    ?.takeIf { it.isNotBlank() }
                    ?: "Imported Pack"
                val destDir = File(zipRootDir, id.removePrefix("zip:")).apply { mkdirs() }
                val canonicalRoot = destDir.canonicalPath + File.separator

                var extractedFiles = 0
                val maxFiles = 6000
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    ZipInputStream(stream.buffered()).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null && extractedFiles < maxFiles) {
                            if (!entry.isDirectory) {
                                val name = entry.name.replace('\\', '/')
                                val lower = name.lowercase()
                                val wanted = lower.endsWith("appfilter.xml") ||
                                    lower.endsWith("drawable.xml") ||
                                    lower.endsWith("icon_pack.xml") ||
                                    lower.endsWith(".png") ||
                                    lower.endsWith(".webp") ||
                                    lower.endsWith(".jpg") ||
                                    lower.endsWith(".jpeg")
                                if (wanted) {
                                    val outFile = File(destDir, name)
                                    val canonicalOut = outFile.canonicalPath
                                    if (canonicalOut.startsWith(canonicalRoot)) {
                                        outFile.parentFile?.mkdirs()
                                        FileOutputStream(outFile).use { out ->
                                            zis.copyTo(out)
                                        }
                                        extractedFiles++
                                    }
                                }
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                } ?: error("Could not open selected archive.")

                val entity = PackEntity(
                    packId = id,
                    name = displayName,
                    packageName = "local.zip.${displayName.lowercase().replace(Regex("""[^a-z0-9]"""), "_")}",
                    versionName = "ZIP",
                    author = "Local Import",
                    isZipImport = true,
                    zipExtractDir = destDir.absolutePath,
                    licenseNote = "Imported .zip archive",
                    lastScannedMs = System.currentTimeMillis(),
                )
                val loaded = loadZipPackFromDir(entity, destDir, installedApps)
                synchronized(packCache) { packCache[id] = loaded }
                loaded
            }
        }

    private fun loadZipPackFromDir(
        baseEntity: PackEntity,
        dir: File,
        installedApps: List<InstalledAppInfo>,
    ): LoadedPackData {
        val allFiles = dir.walkTopDown().filter { it.isFile }.toList()
        val appFilterFile = allFiles.firstOrNull { it.name.equals("appfilter.xml", ignoreCase = true) }
        val parsed = if (appFilterFile != null) {
            runCatching {
                appFilterFile.inputStream().use { AppFilterParser.parseStream(it) }
            }.getOrDefault(ParsedAppFilter(emptyList(), emptyList()))
        } else {
            ParsedAppFilter(emptyList(), emptyList())
        }

        val imageMap = LinkedHashMap<String, File>()
        allFiles.forEach { file ->
            val ext = file.extension.lowercase()
            if (ext == "png" || ext == "webp" || ext == "jpg" || ext == "jpeg") {
                val baseName = file.nameWithoutExtension.lowercase()
                imageMap.putIfAbsent(baseName, file)
            }
        }

        val drawables = (parsed.uniqueDrawables + imageMap.keys).distinct()
        val matches = IconMatcher.matchApps(
            apps = installedApps,
            packId = baseEntity.packId,
            entries = parsed.entries,
            drawableNames = drawables,
        ).associateBy { it.app.packageName }

        val updatedEntity = baseEntity.copy(
            iconCount = if (imageMap.isNotEmpty()) imageMap.size else drawables.size,
            matchedCount = matches.size,
            totalAppsCount = installedApps.size,
            lastScannedMs = System.currentTimeMillis(),
        )
        return LoadedPackData(
            entity = updatedEntity,
            entries = parsed.entries,
            drawables = drawables,
            matches = matches,
            zipFileMap = imageMap,
        )
    }

    fun getPack(packId: String): LoadedPackData? = synchronized(packCache) { packCache[packId] }

    fun getAllCachedPacks(): List<LoadedPackData> = synchronized(packCache) { packCache.values.toList() }

    @SuppressLint("DiscouragedApi")
    fun loadPackIconBitmap(packId: String, drawableName: String, sizePx: Int = 192): Bitmap? {
        val cacheKey = "$packId::$drawableName::$sizePx"
        drawableBitmapCache.get(cacheKey)?.let { return it }

        val pack = getPack(packId)
        val bmp: Bitmap? = if (pack != null && pack.entity.isZipImport) {
            val file = pack.zipFileMap[drawableName.lowercase()]
                ?: pack.zipFileMap["${drawableName.lowercase()}1"]
            file?.let {
                runCatching {
                    val decoded = BitmapFactory.decodeFile(it.absolutePath)
                    decoded?.let { d ->
                        if (d.width == sizePx && d.height == sizePx) d
                        else Bitmap.createScaledBitmap(d, sizePx, sizePx, true)
                    }
                }.getOrNull()
            }
        } else {
            runCatching {
                val res = pm.getResourcesForApplication(packId)
                var id = res.getIdentifier(drawableName, "drawable", packId)
                if (id == 0) id = res.getIdentifier("${drawableName}1", "drawable", packId)
                if (id == 0) id = res.getIdentifier(drawableName, "mipmap", packId)
                if (id != 0) {
                    res.getDrawable(id, null)?.toSquareBitmap(sizePx)
                } else null
            }.getOrNull()
        }
        if (bmp != null) drawableBitmapCache.put(cacheKey, bmp)
        return bmp
    }

    fun deleteZipPackFiles(pack: PackEntity) {
        pack.zipExtractDir?.let { path ->
            runCatching { File(path).deleteRecursively() }
        }
        synchronized(packCache) { packCache.remove(pack.packId) }
    }

    fun clearBitmapCache() {
        drawableBitmapCache.evictAll()
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()
}
