package com.pebble.icons.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import com.pebble.icons.render.IconBoundsMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppScanner(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val iconCache = LruCache<String, Bitmap>(160)

    @Volatile
    var allActivitiesByPackage: Map<String, List<String>> = emptyMap()
        private set

    suspend fun scanLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = runCatching {
            pm.queryIntentActivities(intent, 0)
        }.getOrDefault(emptyList())

        val myPkg = context.packageName
        val activitiesMap = LinkedHashMap<String, MutableList<String>>()
        val primaryApps = LinkedHashMap<String, InstalledAppInfo>()

        resolved
            .asSequence()
            .filter { it.activityInfo != null && it.activityInfo.packageName != myPkg }
            .forEach { info ->
                val pkg = info.activityInfo.packageName
                val act = normalizeActivityName(pkg, info.activityInfo.name)
                val actList = activitiesMap.getOrPut(pkg) { mutableListOf() }
                if (act !in actList) actList += act
                if (pkg !in primaryApps) {
                    val label = runCatching { info.loadLabel(pm)?.toString() }.getOrNull()
                        ?.takeIf { it.isNotBlank() } ?: pkg
                    primaryApps[pkg] = InstalledAppInfo(
                        packageName = pkg,
                        activityName = act,
                        label = label,
                    )
                }
            }

        allActivitiesByPackage = activitiesMap.mapValues { it.value.toList() }
        primaryApps.values.sortedBy { it.label.lowercase() }
    }

    fun getAppIconBitmap(packageName: String, sizePx: Int = 192): Bitmap? {
        val key = "$packageName:$sizePx"
        iconCache.get(key)?.let { return it }
        val drawable = runCatching { pm.getApplicationIcon(packageName) }.getOrNull() ?: return null
        val bmp = drawable.toSquareBitmap(sizePx)
        iconCache.put(key, bmp)
        return bmp
    }

    fun clearCache() {
        iconCache.evictAll()
    }
}

fun normalizeActivityName(packageName: String, activityName: String): String {
    val trimmed = activityName.trim()
    return when {
        trimmed.isEmpty() -> "$packageName.MainActivity"
        trimmed.startsWith(".") -> packageName + trimmed
        !trimmed.contains('.') -> "$packageName.$trimmed"
        else -> trimmed
    }
}

/**
 * Renders any Android Drawable into a transparent ARGB_8888 square bitmap while preserving
 * exact intrinsic aspect ratio (fit-center, never stretched or cropped).
 */
fun Drawable.toSquareBitmap(sizePx: Int): Bitmap {
    val target = sizePx.coerceAtLeast(1)
    val bmp = Bitmap.createBitmap(target, target, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
        val fit = IconBoundsMath.fitCenter(bitmap.width, bitmap.height, target.toFloat(), 0f)
        val dst = RectF(fit.left, fit.top, fit.right, fit.bottom)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bitmap, null, dst, paint)
        return bmp
    }

    val iw = intrinsicWidth
    val ih = intrinsicHeight
    if (iw > 0 && ih > 0) {
        val fit = IconBoundsMath.fitCenter(iw, ih, target.toFloat(), 0f)
        setBounds(fit.left.toInt(), fit.top.toInt(), fit.right.toInt().coerceAtLeast(1), fit.bottom.toInt().coerceAtLeast(1))
    } else {
        setBounds(0, 0, target, target)
    }
    draw(canvas)
    return bmp
}
