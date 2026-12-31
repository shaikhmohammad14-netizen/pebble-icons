package com.pebble.icons.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.pebble.icons.data.IconStyle
import com.pebble.icons.iconpack.AppFilterParser
import com.pebble.icons.iconpack.IconMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.CRC32
import java.util.zip.Deflater

data class ApkExportResult(
    val fileName: String,
    val packageName: String,
    val versionName: String,
    val iconCount: Int,
    val fileSizeBytes: Long,
    val localFile: File,
    val shareUri: Uri,
    val downloadsNote: String,
)

/**
 * Generates a REAL, standalone, v2-signed, installable Android Icon Pack APK on-device.
 * Never renames a ZIP file to APK:
 *  - Compiles binary AndroidManifest.xml (Icon Pack API intent filters)
 *  - Compiles binary resources.arsc (aligned STORED on 4-byte boundary)
 *  - Compiles binary res/xml/{appfilter,drawable,icon_pack}.xml + assets XML files
 *  - Bundles real compiled classes.dex (com.pebble.pack.ThemeActivity)
 *  - Signs with APK Signature Scheme v2 (persistent RSA-2048 identity)
 */
class RealApkPackBuilder(private val context: Context) {

    data class ZipEntryData(
        val name: String,
        val bytes: ByteArray,
        val storeUncompressed: Boolean = false,
        val alignTo: Int = 1,
    )

    suspend fun buildAndExportApk(
        packName: String,
        versionName: String,
        versionCode: Int,
        styles: List<IconStyle>,
        allActivitiesByPackage: Map<String, List<String>> = emptyMap(),
        onProgress: (Float, String) -> Unit,
    ): Result<ApkExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(styles.isNotEmpty()) { "Select or create at least one icon before exporting an APK." }
            val cleanName = packName.trim().ifEmpty { "Pebble Pack" }
            val slugBase = cleanName.lowercase().replace(Regex("""[^a-z0-9]+"""), "_").trim('_').ifEmpty { "custom" }
            val pkgName = "com.pebble.pack.${slugBase.take(28)}"
            val fileStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val fileName = "${cleanName.replace(Regex("""[^a-zA-Z0-9._-]+"""), "_")}_v${versionName}_$fileStamp.apk"

            onProgress(0.10f, "Loading icon bitmaps…")
            val iconPngs = LinkedHashMap<String, ByteArray>()
            val filterItems = mutableListOf<Pair<String, String>>()
            val usedSlugs = HashSet<String>()
            val seenComponents = HashSet<String>()

            styles.forEachIndexed { idx, style ->
                val baseSlug = IconMatcher.toDrawableSlug(style.appLabel)
                var slug = baseSlug
                var counter = 2
                while (!usedSlugs.add(slug) || slug == "ic_pack_logo") {
                    slug = "${baseSlug}_$counter"
                    counter++
                }
                val file = style.renderedPngPath?.let(::File)?.takeIf { it.exists() }
                if (file != null) {
                    val bmp = BitmapFactory.decodeFile(file.absolutePath)
                    if (bmp != null) {
                        // Preserve aspect ratio & full alpha transparency inside a clean 256x256 nodpi canvas.
                        iconPngs[slug] = fitBitmapToSquarePng(bmp, targetPx = 256)
                        val mappedActivities = LinkedHashSet<String>()
                        val primary = com.pebble.icons.data.normalizeActivityName(style.packageName, style.activityName)
                        mappedActivities += primary
                        allActivitiesByPackage[style.packageName].orEmpty().forEach { act ->
                            mappedActivities += com.pebble.icons.data.normalizeActivityName(style.packageName, act)
                        }
                        mappedActivities.forEach { act ->
                            val comp = "ComponentInfo{${style.packageName}/$act}"
                            if (seenComponents.add(comp.lowercase())) {
                                filterItems += comp to slug
                            }
                        }
                    }
                }
                if (idx % 5 == 0) {
                    val p = 0.10f + 0.40f * (idx.toFloat() / styles.size.coerceAtLeast(1))
                    onProgress(p, "Packing ${idx + 1}/${styles.size} icons…")
                }
            }
            require(iconPngs.isNotEmpty()) { "None of the selected icons have rendered PNGs. Save them in the editor first." }

            onProgress(0.56f, "Generating pack logo & DEX…")
            val logoPng = renderPackLogoPng(cleanName)
            val classesDex = context.assets.open("pack_template/classes.dex").use { it.readBytes() }

            onProgress(0.68f, "Compiling resources.arsc & manifest…")
            val unsignedApk = assembleUnsignedApk(
                packName = cleanName,
                packageName = pkgName,
                versionName = versionName,
                versionCode = versionCode,
                logoPng = logoPng,
                iconPngs = iconPngs,
                filterItems = filterItems,
                classesDex = classesDex,
            )

            onProgress(0.84f, "Signing APK (Scheme v2)…")
            val keyDir = File(context.filesDir, "apk_signer").apply { mkdirs() }
            val identity = ApkV2Signer.loadOrCreateIdentity(
                readBytes = { name -> File(keyDir, name).takeIf(File::exists)?.readBytes() },
                writeBytes = { name, bytes -> File(keyDir, name).writeBytes(bytes) },
            )
            val signedApk = ApkV2Signer.signApk(unsignedApk, identity)
            require(signedApk.size > 4096) { "Generated APK is unexpectedly small (${signedApk.size} bytes)." }

            onProgress(0.94f, "Saving APK to Files & Downloads…")
            val exportDir = File(context.filesDir, "exported_apks").apply { mkdirs() }
            val outFile = File(exportDir, fileName)
            FileOutputStream(outFile).use { it.write(signedApk) }
            require(outFile.exists() && outFile.length() == signedApk.size.toLong()) { "Failed to persist APK to storage." }

            val downloadsNote = saveCopyToDownloads(fileName, signedApk)
            val shareUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)

            onProgress(1.0f, "APK ready!")
            ApkExportResult(
                fileName = fileName,
                packageName = pkgName,
                versionName = versionName,
                iconCount = iconPngs.size,
                fileSizeBytes = outFile.length(),
                localFile = outFile,
                shareUri = shareUri,
                downloadsNote = downloadsNote,
            )
        }
    }

    private fun saveCopyToDownloads(fileName: String, apkBytes: ByteArray): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/PebbleIcons")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { it.write(apkBytes) }
                "Saved to Downloads/PebbleIcons/$fileName"
            } else {
                "Saved in app storage (tap Save to File to choose folder)."
            }
        } else {
            "Saved in app storage (tap Save to File to choose folder)."
        }
    }

    fun launchInstallApk(uri: Uri): Result<Unit> = runCatching {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun fitBitmapToSquarePng(source: Bitmap, targetPx: Int): ByteArray {
        val outBmp = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBmp)
        val fit = com.pebble.icons.render.IconBoundsMath.fitCenter(source.width, source.height, targetPx.toFloat(), insetFraction = 0f)
        val dst = RectF(fit.left, fit.top, fit.right, fit.bottom)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, null, dst, paint)
        val baos = ByteArrayOutputStream()
        outBmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
        return baos.toByteArray()
    }

    private fun renderPackLogoPng(packName: String): ByteArray {
        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), 0xFF004AC6.toInt(), 0xFFC8297D.toInt(), Shader.TileMode.CLAMP)
        }
        // Keep logo inside safe margin (10% inset) so no launcher mask clips the emblem.
        c.drawRoundRect(RectF(20f, 20f, size - 20f, size - 20f), 46f, 46f, bg)
        val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        c.drawRoundRect(RectF(48f, 68f, size - 48f, size - 68f), 28f, 28f, pill)
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFEA619.toInt() }
        c.drawCircle(76f, size / 2f, 13f, dot)
        val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF004AC6.toInt()
            textSize = 32f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        c.drawText(packName.take(1).uppercase().ifEmpty { "P" }, 118f, size / 2f + 11f, txt)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    companion object {
        /** Exposed for JVM unit tests verified directly by aapt2 + apksigner. */
        fun assembleUnsignedApk(
            packName: String,
            packageName: String,
            versionName: String,
            versionCode: Int,
            logoPng: ByteArray,
            iconPngs: Map<String, ByteArray>,
            filterItems: List<Pair<String, String>>,
            classesDex: ByteArray,
        ): ByteArray {
            val drawableEntries = mutableListOf(
                ResourcesArscWriter.ResourceEntry("ic_pack_logo", "res/drawable-nodpi/ic_pack_logo.png"),
            )
            iconPngs.keys.forEach { slug ->
                drawableEntries += ResourcesArscWriter.ResourceEntry(slug, "res/drawable-nodpi/$slug.png")
            }
            val xmlEntries = listOf(
                ResourcesArscWriter.ResourceEntry("appfilter", "res/xml/appfilter.xml"),
                ResourcesArscWriter.ResourceEntry("drawable", "res/xml/drawable.xml"),
                ResourcesArscWriter.ResourceEntry("icon_pack", "res/xml/icon_pack.xml"),
            )
            val stringEntries = listOf(
                ResourcesArscWriter.ResourceEntry("app_name", packName),
            )

            val arsc = ResourcesArscWriter.build(packageName, drawableEntries, xmlEntries, stringEntries)
            val appNameId = arsc.stringIds["app_name"]!!
            val logoId = arsc.drawableIds["ic_pack_logo"]!!

            val manifestXml = buildBinaryManifest(packageName, versionName, versionCode, appNameId, logoId)
            val appFilterBin = buildBinaryAppFilter(filterItems)
            val drawableBin = buildBinaryDrawableXml(iconPngs.keys.toList())
            val iconPackBin = buildBinaryIconPackXml(iconPngs.keys.toList())

            val appFilterTxt = AppFilterParser.buildAppFilterXml(filterItems).toByteArray(Charsets.UTF_8)
            val drawableTxt = AppFilterParser.buildDrawableXml(iconPngs.keys.toList()).toByteArray(Charsets.UTF_8)
            val iconPackTxt = AppFilterParser.buildIconPackXml(iconPngs.keys.toList()).toByteArray(Charsets.UTF_8)

            val entries = mutableListOf<ZipEntryData>()
            entries += ZipEntryData("AndroidManifest.xml", manifestXml, storeUncompressed = false)
            entries += ZipEntryData("classes.dex", classesDex, storeUncompressed = false)
            entries += ZipEntryData("resources.arsc", arsc.arscBytes, storeUncompressed = true, alignTo = 4)
            entries += ZipEntryData("res/drawable-nodpi/ic_pack_logo.png", logoPng, storeUncompressed = true, alignTo = 4)
            iconPngs.forEach { (slug, png) ->
                entries += ZipEntryData("res/drawable-nodpi/$slug.png", png, storeUncompressed = true, alignTo = 4)
            }
            entries += ZipEntryData("res/xml/appfilter.xml", appFilterBin)
            entries += ZipEntryData("res/xml/drawable.xml", drawableBin)
            entries += ZipEntryData("res/xml/icon_pack.xml", iconPackBin)
            entries += ZipEntryData("assets/appfilter.xml", appFilterTxt)
            entries += ZipEntryData("assets/drawable.xml", drawableTxt)
            entries += ZipEntryData("assets/icon_pack.xml", iconPackTxt)

            return buildAlignedZip(entries)
        }

        private fun buildBinaryManifest(
            packageName: String,
            versionName: String,
            versionCode: Int,
            appNameResId: Int,
            logoResId: Int,
        ): ByteArray {
            val ns = BinaryXmlWriter.ANDROID_NS
            fun intentFilter(action: String, category: String): BinaryXmlWriter.Node =
                BinaryXmlWriter.Node(
                    tag = "intent-filter",
                    children = listOf(
                        BinaryXmlWriter.Node(
                            "action",
                            listOf(BinaryXmlWriter.XmlAttr(ns, "name", BinaryXmlWriter.ATTR_NAME, action, BinaryXmlWriter.TYPE_STRING)),
                        ),
                        BinaryXmlWriter.Node(
                            "category",
                            listOf(BinaryXmlWriter.XmlAttr(ns, "name", BinaryXmlWriter.ATTR_NAME, category, BinaryXmlWriter.TYPE_STRING)),
                        ),
                    ),
                )

            val activity = BinaryXmlWriter.Node(
                tag = "activity",
                attrs = listOf(
                    BinaryXmlWriter.XmlAttr(ns, "name", BinaryXmlWriter.ATTR_NAME, "com.pebble.pack.ThemeActivity", BinaryXmlWriter.TYPE_STRING),
                    BinaryXmlWriter.XmlAttr(ns, "label", BinaryXmlWriter.ATTR_LABEL, null, BinaryXmlWriter.TYPE_REFERENCE, appNameResId),
                    BinaryXmlWriter.XmlAttr(ns, "exported", BinaryXmlWriter.ATTR_EXPORTED, null, BinaryXmlWriter.TYPE_INT_BOOLEAN, -1),
                ),
                children = listOf(
                    intentFilter("android.intent.action.MAIN", "android.intent.category.LAUNCHER"),
                    intentFilter("org.adw.launcher.THEMES", "android.intent.category.DEFAULT"),
                    intentFilter("com.novalauncher.THEME", "android.intent.category.DEFAULT"),
                    intentFilter("com.gau.go.launcherex.theme", "android.intent.category.DEFAULT"),
                    intentFilter("com.fede.launcher.THEME_ICONPACK", "android.intent.category.DEFAULT"),
                    intentFilter("home.solo.launcher.free.THEMES", "android.intent.category.DEFAULT"),
                    intentFilter("org.adw.launcher.icons.ACTION_PICK_ICON", "android.intent.category.DEFAULT"),
                ),
            )

            val app = BinaryXmlWriter.Node(
                tag = "application",
                attrs = listOf(
                    BinaryXmlWriter.XmlAttr(ns, "label", BinaryXmlWriter.ATTR_LABEL, null, BinaryXmlWriter.TYPE_REFERENCE, appNameResId),
                    BinaryXmlWriter.XmlAttr(ns, "icon", BinaryXmlWriter.ATTR_ICON, null, BinaryXmlWriter.TYPE_REFERENCE, logoResId),
                    BinaryXmlWriter.XmlAttr(ns, "hasCode", BinaryXmlWriter.ATTR_HAS_CODE, null, BinaryXmlWriter.TYPE_INT_BOOLEAN, -1),
                    BinaryXmlWriter.XmlAttr(ns, "allowBackup", BinaryXmlWriter.ATTR_ALLOW_BACKUP, null, BinaryXmlWriter.TYPE_INT_BOOLEAN, 0),
                ),
                children = listOf(activity),
            )

            val usesSdk = BinaryXmlWriter.Node(
                tag = "uses-sdk",
                attrs = listOf(
                    BinaryXmlWriter.XmlAttr(ns, "minSdkVersion", BinaryXmlWriter.ATTR_MIN_SDK_VERSION, null, BinaryXmlWriter.TYPE_INT_DEC, 26),
                    BinaryXmlWriter.XmlAttr(ns, "targetSdkVersion", BinaryXmlWriter.ATTR_TARGET_SDK_VERSION, null, BinaryXmlWriter.TYPE_INT_DEC, 35),
                ),
            )

            val manifest = BinaryXmlWriter.Node(
                tag = "manifest",
                attrs = listOf(
                    BinaryXmlWriter.XmlAttr(null, "package", 0, packageName, BinaryXmlWriter.TYPE_STRING),
                    BinaryXmlWriter.XmlAttr(ns, "versionCode", BinaryXmlWriter.ATTR_VERSION_CODE, null, BinaryXmlWriter.TYPE_INT_DEC, versionCode),
                    BinaryXmlWriter.XmlAttr(ns, "versionName", BinaryXmlWriter.ATTR_VERSION_NAME, versionName, BinaryXmlWriter.TYPE_STRING),
                    BinaryXmlWriter.XmlAttr(ns, "compileSdkVersion", BinaryXmlWriter.ATTR_COMPILE_SDK_VERSION, null, BinaryXmlWriter.TYPE_INT_DEC, 35),
                    BinaryXmlWriter.XmlAttr(ns, "compileSdkVersionCodename", BinaryXmlWriter.ATTR_COMPILE_SDK_VERSION_CODENAME, "15", BinaryXmlWriter.TYPE_STRING),
                ),
                children = listOf(usesSdk, app),
            )
            return BinaryXmlWriter.encode(manifest, useAndroidNamespace = true)
        }

        private fun buildBinaryAppFilter(items: List<Pair<String, String>>): ByteArray {
            val children = mutableListOf<BinaryXmlWriter.Node>()
            children += BinaryXmlWriter.Node(
                tag = "scale",
                attrs = listOf(BinaryXmlWriter.XmlAttr(null, "factor", 0, "1.0", BinaryXmlWriter.TYPE_STRING)),
            )
            val seen = HashSet<String>()
            items.forEach { (comp, slug) ->
                if (comp.isNotBlank() && slug.isNotBlank() && seen.add(comp.lowercase())) {
                    children += BinaryXmlWriter.Node(
                        tag = "item",
                        attrs = listOf(
                            BinaryXmlWriter.XmlAttr(null, "component", 0, comp, BinaryXmlWriter.TYPE_STRING),
                            BinaryXmlWriter.XmlAttr(null, "drawable", 0, slug, BinaryXmlWriter.TYPE_STRING),
                        ),
                    )
                }
            }
            return BinaryXmlWriter.encode(BinaryXmlWriter.Node("resources", children = children), useAndroidNamespace = false)
        }

        private fun buildBinaryDrawableXml(slugs: List<String>): ByteArray {
            val children = mutableListOf(
                BinaryXmlWriter.Node(
                    tag = "category",
                    attrs = listOf(BinaryXmlWriter.XmlAttr(null, "title", 0, "Pebble Icons", BinaryXmlWriter.TYPE_STRING)),
                ),
            )
            slugs.distinct().sorted().forEach { slug ->
                children += BinaryXmlWriter.Node(
                    tag = "item",
                    attrs = listOf(BinaryXmlWriter.XmlAttr(null, "drawable", 0, slug, BinaryXmlWriter.TYPE_STRING)),
                )
            }
            return BinaryXmlWriter.encode(BinaryXmlWriter.Node("resources", children = children), useAndroidNamespace = false)
        }

        private fun buildBinaryIconPackXml(slugs: List<String>): ByteArray {
            val children = listOf(
                BinaryXmlWriter.Node(
                    tag = "string-array",
                    attrs = listOf(BinaryXmlWriter.XmlAttr(null, "name", 0, "icon_pack", BinaryXmlWriter.TYPE_STRING)),
                    children = slugs.distinct().sorted().map { slug -> BinaryXmlWriter.Node("item", text = slug) },
                ),
            )
            return BinaryXmlWriter.encode(BinaryXmlWriter.Node("resources", children = children), useAndroidNamespace = false)
        }

        /** Writes a clean ZIP with explicit 4-byte alignment padding for STORED entries (resources.arsc / PNGs). */
        private fun buildAlignedZip(entries: List<ZipEntryData>): ByteArray {
            val out = ByteArrayOutputStream()
            val cd = ByteArrayOutputStream()
            val crc = CRC32()
            val dosTime = 0
            val dosDate = 0x5421 // 2022-01-01

            for (entry in entries) {
                val nameBytes = entry.name.toByteArray(Charsets.UTF_8)
                crc.reset()
                crc.update(entry.bytes)
                val crcVal = crc.value.toInt()
                val method = if (entry.storeUncompressed) 0 else 8
                val payload = if (entry.storeUncompressed) entry.bytes else deflateRaw(entry.bytes)

                val localHeaderOffset = out.size()
                var extra = ByteArray(0)
                if (entry.storeUncompressed && entry.alignTo > 1) {
                    val dataStart = localHeaderOffset + 30 + nameBytes.size
                    val rem = dataStart % entry.alignTo
                    if (rem != 0) {
                        extra = ByteArray(entry.alignTo - rem)
                    }
                }

                // Local file header
                val lfh = ByteBuffer.allocate(30 + nameBytes.size + extra.size).order(ByteOrder.LITTLE_ENDIAN)
                lfh.putInt(0x04034b50)
                lfh.putShort(20.toShort()) // version needed
                lfh.putShort(0.toShort()) // flags
                lfh.putShort(method.toShort())
                lfh.putShort(dosTime.toShort())
                lfh.putShort(dosDate.toShort())
                lfh.putInt(crcVal)
                lfh.putInt(payload.size)
                lfh.putInt(entry.bytes.size)
                lfh.putShort(nameBytes.size.toShort())
                lfh.putShort(extra.size.toShort())
                lfh.put(nameBytes)
                lfh.put(extra)
                out.write(lfh.array())
                out.write(payload)

                // Central directory header
                val cdh = ByteBuffer.allocate(46 + nameBytes.size).order(ByteOrder.LITTLE_ENDIAN)
                cdh.putInt(0x02014b50)
                cdh.putShort(20.toShort()) // version made by
                cdh.putShort(20.toShort()) // version needed
                cdh.putShort(0.toShort()) // flags
                cdh.putShort(method.toShort())
                cdh.putShort(dosTime.toShort())
                cdh.putShort(dosDate.toShort())
                cdh.putInt(crcVal)
                cdh.putInt(payload.size)
                cdh.putInt(entry.bytes.size)
                cdh.putShort(nameBytes.size.toShort())
                cdh.putShort(0.toShort()) // extra len
                cdh.putShort(0.toShort()) // comment len
                cdh.putShort(0.toShort()) // disk start
                cdh.putShort(0.toShort()) // internal attrs
                cdh.putInt(0) // external attrs
                cdh.putInt(localHeaderOffset)
                cdh.put(nameBytes)
                cd.write(cdh.array())
            }

            val cdOffset = out.size()
            val cdBytes = cd.toByteArray()
            out.write(cdBytes)

            val eocd = ByteBuffer.allocate(22).order(ByteOrder.LITTLE_ENDIAN)
            eocd.putInt(0x06054b50)
            eocd.putShort(0.toShort())
            eocd.putShort(0.toShort())
            eocd.putShort(entries.size.toShort())
            eocd.putShort(entries.size.toShort())
            eocd.putInt(cdBytes.size)
            eocd.putInt(cdOffset)
            eocd.putShort(0.toShort())
            out.write(eocd.array())
            return out.toByteArray()
        }

        private fun deflateRaw(input: ByteArray): ByteArray {
            val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, true)
            deflater.setInput(input)
            deflater.finish()
            val out = ByteArrayOutputStream(input.size)
            val buf = ByteArray(4096)
            while (!deflater.finished()) {
                val count = deflater.deflate(buf)
                out.write(buf, 0, count)
            }
            deflater.end()
            return out.toByteArray()
        }
    }
}
