package com.pebble.icons.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppScanner(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val iconCache = LruCache<String, Bitmap>(160)

    suspend fun scanLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = runCatching {
            pm.queryIntentActivities(intent, 0)
        }.getOrDefault(emptyList())

        val myPkg = context.packageName
        resolved
            .asSequence()
            .filter { it.activityInfo != null && it.activityInfo.packageName != myPkg }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val act = info.activityInfo.name
                val label = runCatching { info.loadLabel(pm)?.toString() }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: pkg
                InstalledAppInfo(
                    packageName = pkg,
                    activityName = act,
                    label = label,
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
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

fun Drawable.toSquareBitmap(sizePx: Int): Bitmap {
    if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
        if (bitmap.width == sizePx && bitmap.height == sizePx) return bitmap
        return Bitmap.createScaledBitmap(bitmap, sizePx, sizePx, true)
    }
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, sizePx, sizePx)
    draw(canvas)
    return bmp
}
