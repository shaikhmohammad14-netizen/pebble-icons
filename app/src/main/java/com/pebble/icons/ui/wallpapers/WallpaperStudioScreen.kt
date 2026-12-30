package com.pebble.icons.ui.wallpapers

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pebble.icons.R
import com.pebble.icons.data.UserSettings
import com.pebble.icons.ui.components.FloatingTopBar
import com.pebble.icons.ui.components.FullPillShape
import com.pebble.icons.ui.components.MuseMascot
import com.pebble.icons.ui.components.MuseState
import com.pebble.icons.ui.components.PebbleCard
import com.pebble.icons.ui.components.PillButton
import com.pebble.icons.ui.components.PillChip
import com.pebble.icons.ui.components.PillIconButton
import com.pebble.icons.ui.components.SoftCardShape
import com.pebble.icons.ui.theme.MonoSmStyle
import com.pebble.icons.ui.theme.PebbleSpacing
import com.pebble.icons.ui.theme.PebbleTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class WallpaperItem(
    val id: String,
    val title: String,
    val collection: String,
    val drawableRes: Int? = null,
    val customFilePath: String? = null,
)

val BuiltInWallpapers = listOf(
    WallpaperItem("cobalt_silk", "Cobalt Silk", "Glass & Silk", drawableRes = R.drawable.wp_cobalt_silk),
    WallpaperItem("noir_prism", "Noir Prism", "OLED Dark", drawableRes = R.drawable.wp_noir_prism),
    WallpaperItem("amber_dawn", "Amber Dawn", "Warm Glow", drawableRes = R.drawable.wp_amber_dawn),
    WallpaperItem("emerald_mist", "Emerald Mist", "OLED Dark", drawableRes = R.drawable.wp_emerald_mist),
    WallpaperItem("magenta_aura", "Magenta Aura", "OLED Dark", drawableRes = R.drawable.wp_magenta_aura),
    WallpaperItem("frost_pebbles", "Frost Pebbles", "Minimal Light", drawableRes = R.drawable.wp_frost_pebbles),
)

@Composable
fun WallpaperStudioScreen(
    settings: UserSettings,
    customWallpapers: List<WallpaperItem>,
    mascotEnabled: Boolean,
    onBack: () -> Unit,
    onImportWallpaper: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAppliedWallpaper: (id: String, target: String, message: String) -> Unit,
) {
    val colors = PebbleTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeFilter by remember { mutableStateOf("All") }
    var previewItem by remember { mutableStateOf<WallpaperItem?>(null) }

    val allItems = remember(customWallpapers) { customWallpapers + BuiltInWallpapers }
    val collections = listOf("All", "Favorites", "Recent", "OLED Dark", "Minimal Light", "Glass & Silk", "Warm Glow")

    val filtered = remember(allItems, activeFilter, settings.favoriteWallpapers, settings.recentWallpapers) {
        when (activeFilter) {
            "All" -> allItems
            "Favorites" -> allItems.filter { it.id in settings.favoriteWallpapers }
            "Recent" -> settings.recentWallpapers.mapNotNull { id -> allItems.firstOrNull { it.id == id } }
            else -> allItems.filter { it.collection == activeFilter }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(
                top = 96.dp,
                bottom = 128.dp,
                start = PebbleSpacing.PageMargin,
                end = PebbleSpacing.PageMargin,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(2) }) {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        MuseMascot(MuseState.IDLE, size = 66.dp, enabled = mascotEnabled)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Wallpaper Studio", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text(
                                "Tap any wallpaper to crop, zoom, and apply to Home, Lock Screen, or Both.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    PillButton(
                        text = "Import Custom Wallpaper",
                        icon = Icons.Rounded.AddPhotoAlternate,
                        onClick = onImportWallpaper,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item(span = { GridItemSpan(2) }) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    collections.forEach { col ->
                        PillChip(
                            text = col,
                            selected = activeFilter == col,
                            onClick = { activeFilter = col },
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    PebbleCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MuseMascot(MuseState.THINK, size = 60.dp, enabled = mascotEnabled)
                            Text(
                                if (activeFilter == "Favorites") "Tap the heart on any wallpaper to save it here."
                                else "Apply a wallpaper to see it in Recent.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { wp ->
                    val isFav = wp.id in settings.favoriteWallpapers
                    val isHome = settings.lastHomeWallpaperId == wp.id
                    val isLock = settings.lastLockWallpaperId == wp.id
                    WallpaperTile(
                        item = wp,
                        isFavorite = isFav,
                        badge = when {
                            isHome && isLock -> "Home & Lock"
                            isHome -> "Home"
                            isLock -> "Lock"
                            else -> null
                        },
                        onClick = { previewItem = wp },
                        onToggleFavorite = { onToggleFavorite(wp.id) },
                    )
                }
            }
        }

        FloatingTopBar(
            title = "Wallpapers",
            leadingIcon = Icons.Rounded.Wallpaper,
            leadingContainerColor = colors.tertiaryContainer,
            leadingContentColor = colors.onTertiaryContainer,
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            PillIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                size = 38.dp,
            )
        }
    }

    previewItem?.let { item ->
        WallpaperPreviewDialog(
            item = item,
            isFavorite = item.id in settings.favoriteWallpapers,
            onToggleFavorite = { onToggleFavorite(item.id) },
            onDismiss = { previewItem = null },
            onApply = { target, scale, panX, panY ->
                scope.launch {
                    val res = applyWallpaperBitmap(context, item, target, scale, panX, panY)
                    res.onSuccess { msg ->
                        previewItem = null
                        onAppliedWallpaper(item.id, target, msg)
                    }.onFailure { err ->
                        onAppliedWallpaper(item.id, "ERROR", "Wallpaper failed: ${err.message}")
                    }
                }
            },
        )
    }
}

@Composable
private fun WallpaperTile(
    item: WallpaperItem,
    isFavorite: Boolean,
    badge: String?,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val colors = PebbleTheme.colors
    val customBmp = remember(item.customFilePath) {
        item.customFilePath?.let { path ->
            val f = File(path)
            if (f.exists()) {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                runCatching { BitmapFactory.decodeFile(f.absolutePath, opts) }.getOrNull()
            } else null
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.glassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 15f)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                item.drawableRes != null -> Image(
                    painter = painterResource(item.drawableRes),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                customBmp != null -> Image(
                    bitmap = customBmp.asImageBitmap(),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC0D101B)))),
            )
            if (badge != null) {
                Surface(
                    shape = FullPillShape,
                    color = Color(0xCC004AC6),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
                        Text(badge, style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
            Surface(
                shape = CircleShape,
                color = Color(0x8811131B),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleFavorite),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) Color(0xFFFF6B9D) else Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
            ) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(item.collection, style = MonoSmStyle, color = Color(0xFFE0E5FF))
            }
        }
    }
}

@Composable
private fun WallpaperPreviewDialog(
    item: WallpaperItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    onApply: (target: String, scale: Float, panX: Float, panY: Float) -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var applying by remember { mutableStateOf(false) }

    val customBmp = remember(item.customFilePath) {
        item.customFilePath?.let { path ->
            val f = File(path)
            if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull() else null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0C12))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 3f)
                        val maxPan = (scale - 1f) * 320f
                        panX = (panX + pan.x).coerceIn(-maxPan, maxPan)
                        panY = (panY + pan.y).coerceIn(-maxPan, maxPan)
                    }
                },
        ) {
            when {
                item.drawableRes != null -> Image(
                    painter = painterResource(item.drawableRes),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = panX
                            translationY = panY
                        },
                )
                customBmp != null -> Image(
                    bitmap = customBmp.asImageBitmap(),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = panX
                            translationY = panY
                        },
                )
            }

            // Top bar overlay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0x9911131B),
                    modifier = Modifier.size(42.dp).clip(CircleShape).clickable(onClick = onDismiss),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, "Close", tint = Color.White)
                    }
                }
                Surface(shape = FullPillShape, color = Color(0x9911131B)) {
                    Text(
                        "Pinch to crop · ${String.format("%.1f", scale)}×",
                        style = MonoSmStyle,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0x9911131B),
                    modifier = Modifier.size(42.dp).clip(CircleShape).clickable(onClick = onToggleFavorite),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            "Favorite",
                            tint = if (isFavorite) Color(0xFFFF6B9D) else Color.White,
                        )
                    }
                }
            }

            // Bottom apply pill panel
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xE6161926),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x33FFFFFF)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 28.dp)
                    .align(Alignment.BottomCenter),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(item.title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PillButton(
                            text = "Home",
                            icon = Icons.Rounded.Home,
                            enabled = !applying,
                            onClick = { applying = true; onApply("HOME", scale, panX, panY) },
                            containerColor = Color(0xFF2B5CE6),
                            contentColor = Color.White,
                            elevation = 0.dp,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp),
                        )
                        PillButton(
                            text = "Lock",
                            icon = Icons.Rounded.Lock,
                            enabled = !applying,
                            onClick = { applying = true; onApply("LOCK", scale, panX, panY) },
                            containerColor = Color(0xFF2B3147),
                            contentColor = Color.White,
                            elevation = 0.dp,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp),
                        )
                        PillButton(
                            text = "Both",
                            icon = Icons.Rounded.Smartphone,
                            enabled = !applying,
                            onClick = { applying = true; onApply("BOTH", scale, panX, panY) },
                            containerColor = Color(0xFFB92674),
                            contentColor = Color.White,
                            elevation = 0.dp,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

private suspend fun applyWallpaperBitmap(
    context: Context,
    item: WallpaperItem,
    target: String,
    scale: Float,
    panX: Float,
    panY: Float,
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val raw = when {
            item.drawableRes != null -> BitmapFactory.decodeResource(context.resources, item.drawableRes)
            item.customFilePath != null -> BitmapFactory.decodeFile(item.customFilePath)
            else -> null
        } ?: error("Could not decode wallpaper image.")

        val cropped = if (scale > 1.05f) {
            val cropW = (raw.width / scale).toInt().coerceIn(64, raw.width)
            val cropH = (raw.height / scale).toInt().coerceIn(64, raw.height)
            val shiftX = ((-panX / 600f) * raw.width).toInt()
            val shiftY = ((-panY / 600f) * raw.height).toInt()
            val x = ((raw.width - cropW) / 2 + shiftX).coerceIn(0, raw.width - cropW)
            val y = ((raw.height - cropH) / 2 + shiftY).coerceIn(0, raw.height - cropH)
            Bitmap.createBitmap(raw, x, y, cropW, cropH)
        } else raw

        val wm = WallpaperManager.getInstance(context)
        val flags = when (target) {
            "HOME" -> WallpaperManager.FLAG_SYSTEM
            "LOCK" -> WallpaperManager.FLAG_LOCK
            else -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
        }
        wm.setBitmap(cropped, null, true, flags)
        when (target) {
            "HOME" -> "Set ${item.title} as Home Screen wallpaper!"
            "LOCK" -> "Set ${item.title} as Lock Screen wallpaper!"
            else -> "Set ${item.title} on Home & Lock Screen!"
        }
    }
}
