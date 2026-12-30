package com.pebble.icons.ui.icons

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pebble.icons.data.IconStyle
import com.pebble.icons.ui.components.FloatingTopBar
import com.pebble.icons.ui.components.FullPillShape
import com.pebble.icons.ui.components.MediumCardShape
import com.pebble.icons.ui.components.MuseMascot
import com.pebble.icons.ui.components.MuseState
import com.pebble.icons.ui.components.PebbleCard
import com.pebble.icons.ui.components.PillButton
import com.pebble.icons.ui.components.PillChip
import com.pebble.icons.ui.components.PillIconButton
import com.pebble.icons.ui.components.PillSearchBar
import com.pebble.icons.ui.components.SoftCardShape
import com.pebble.icons.ui.theme.MonoSmStyle
import com.pebble.icons.ui.theme.PebbleSpacing
import com.pebble.icons.ui.theme.PebbleTheme
import java.io.File

val IconCategories = listOf("All", "Favorites", "Custom", "Apps", "Social", "Media", "Tools", "System")

@Composable
fun IconLibraryScreen(
    customStyles: List<IconStyle>,
    mascotEnabled: Boolean,
    onBack: () -> Unit,
    onCreateNew: () -> Unit,
    onEditIcon: (IconStyle) -> Unit,
    onToggleFavorite: (IconStyle) -> Unit,
    onDuplicateIcon: (IconStyle) -> Unit,
    onRenameIcon: (IconStyle, String) -> Unit,
    onSetCategory: (IconStyle, String) -> Unit,
    onDeleteIcons: (List<String>) -> Unit,
    onExportSelectedApk: (List<IconStyle>) -> Unit,
    onExportCompleteApk: () -> Unit,
) {
    val colors = PebbleTheme.colors
    var query by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf("All") }
    var bulkMode by remember { mutableStateOf(false) }
    var selectedPkgs by remember { mutableStateOf(setOf<String>()) }
    var renamingStyle by remember { mutableStateOf<IconStyle?>(null) }
    var deleteConfirmList by remember { mutableStateOf<List<IconStyle>?>(null) }

    val filtered = remember(customStyles, query, activeCategory) {
        customStyles.filter { s ->
            val catOk = when (activeCategory) {
                "All" -> true
                "Favorites" -> s.isFavorite
                else -> s.category.equals(activeCategory, ignoreCase = true)
            }
            val qOk = query.isBlank() ||
                s.appLabel.contains(query, ignoreCase = true) ||
                s.packageName.contains(query, ignoreCase = true) ||
                s.presetName.contains(query, ignoreCase = true)
            catOk && qOk
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 96.dp,
                bottom = 132.dp,
                start = PebbleSpacing.PageMargin,
                end = PebbleSpacing.PageMargin,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        MuseMascot(
                            state = if (customStyles.isEmpty()) MuseState.THINK else MuseState.HAPPY,
                            size = 64.dp,
                            enabled = mascotEnabled,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Icon Library", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text(
                                "${customStyles.size} saved · ${customStyles.count { it.isFavorite }} favorites",
                                style = MonoSmStyle,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        PillIconButton(
                            icon = Icons.Rounded.SelectAll,
                            contentDescription = "Bulk select",
                            onClick = {
                                bulkMode = !bulkMode
                                if (!bulkMode) selectedPkgs = emptySet()
                            },
                            containerColor = if (bulkMode) colors.primary else colors.surfaceContainerLow,
                            contentColor = if (bulkMode) colors.onPrimary else colors.onSurface,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PillButton(
                            text = "New Icon",
                            icon = Icons.Rounded.Add,
                            onClick = onCreateNew,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 10.dp),
                        )
                        PillButton(
                            text = "Export APK",
                            icon = Icons.Rounded.UploadFile,
                            enabled = customStyles.isNotEmpty(),
                            onClick = onExportCompleteApk,
                            containerColor = colors.surfaceContainer,
                            contentColor = colors.primary,
                            elevation = 0.dp,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 10.dp),
                        )
                    }
                }
            }

            if (bulkMode) {
                item {
                    Surface(
                        shape = FullPillShape,
                        color = colors.primaryContainer.copy(alpha = if (colors.isDark) 0.25f else 0.14f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "${selectedPkgs.size} selected",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.primary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = { selectedPkgs = filtered.map { it.packageName }.toSet() }) {
                                    Text("All")
                                }
                                TextButton(
                                    enabled = selectedPkgs.isNotEmpty(),
                                    onClick = {
                                        val list = customStyles.filter { it.packageName in selectedPkgs }
                                        onExportSelectedApk(list)
                                    },
                                ) {
                                    Text("APK")
                                }
                                TextButton(
                                    enabled = selectedPkgs.isNotEmpty(),
                                    onClick = {
                                        deleteConfirmList = customStyles.filter { it.packageName in selectedPkgs }
                                    },
                                ) {
                                    Text("Delete", color = colors.error)
                                }
                            }
                        }
                    }
                }
            }

            item {
                PillSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search icons, packages, presets…",
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconCategories.forEach { cat ->
                        PillChip(
                            text = cat,
                            selected = activeCategory == cat,
                            onClick = { activeCategory = cat },
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    PebbleCard {
                        Text(
                            if (customStyles.isEmpty()) "No saved icons yet. Tap New Icon to design your first custom icon!"
                            else "No icons match your current filter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(filtered, key = { it.packageName }) { style ->
                    val isSelected = style.packageName in selectedPkgs
                    val thumb = remember(style.renderedPngPath, style.updatedAtMs) {
                        style.renderedPngPath?.let { path ->
                            val f = File(path)
                            if (f.exists()) {
                                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                                runCatching { BitmapFactory.decodeFile(f.absolutePath, opts) }.getOrNull()
                            } else null
                        }
                    }
                    PebbleCard(
                        shape = MediumCardShape,
                        elevation = 6.dp,
                        contentPadding = PaddingValues(12.dp),
                        onClick = {
                            if (bulkMode) {
                                selectedPkgs = if (isSelected) selectedPkgs - style.packageName else selectedPkgs + style.packageName
                            } else {
                                onEditIcon(style)
                            }
                        },
                        modifier = if (isSelected) Modifier.border(2.dp, colors.primary, MediumCardShape) else Modifier,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surfaceContainerLow),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (thumb != null) {
                                    Image(
                                        bitmap = thumb.asImageBitmap(),
                                        contentDescription = style.appLabel,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit,
                                    )
                                } else {
                                    Icon(Icons.Rounded.Palette, null, tint = colors.primary)
                                }
                                if (bulkMode && isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(colors.primary.copy(alpha = 0.35f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, null, tint = Color.White)
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    style.appLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${style.category} · ${style.shapeType} · ${style.presetName}",
                                    style = MonoSmStyle,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!bulkMode) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PillIconButton(
                                        icon = if (style.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        onClick = { onToggleFavorite(style) },
                                        size = 34.dp,
                                        contentColor = if (style.isFavorite) Color(0xFFFF5C93) else colors.onSurfaceVariant,
                                    )
                                    PillIconButton(
                                        icon = Icons.Rounded.DriveFileRenameOutline,
                                        contentDescription = "Rename",
                                        onClick = { renamingStyle = style },
                                        size = 34.dp,
                                    )
                                    PillIconButton(
                                        icon = Icons.Rounded.ContentCopy,
                                        contentDescription = "Duplicate",
                                        onClick = { onDuplicateIcon(style) },
                                        size = 34.dp,
                                    )
                                    PillIconButton(
                                        icon = Icons.Rounded.Delete,
                                        contentDescription = "Delete",
                                        onClick = { deleteConfirmList = listOf(style) },
                                        size = 34.dp,
                                        containerColor = colors.errorContainer.copy(alpha = 0.65f),
                                        contentColor = colors.error,
                                    )
                                }
                            }
                        }
                        if (!bulkMode) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf("Custom", "Apps", "Social", "Media", "Tools", "System").forEach { cat ->
                                    Surface(
                                        shape = FullPillShape,
                                        color = if (style.category == cat) colors.primary.copy(alpha = 0.18f) else colors.surfaceContainer,
                                        modifier = Modifier
                                            .clip(FullPillShape)
                                            .clickable { onSetCategory(style, cat) },
                                    ) {
                                        Text(
                                            cat,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (style.category == cat) colors.primary else colors.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingTopBar(
            title = "Icons",
            subtitle = "Manage & export",
            leadingIcon = Icons.Rounded.Palette,
            leadingContainerColor = colors.primary,
            leadingContentColor = colors.onPrimary,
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

    renamingStyle?.let { target ->
        var text by remember(target.packageName) { mutableStateOf(target.appLabel) }
        AlertDialog(
            onDismissRequest = { renamingStyle = null },
            containerColor = colors.surfaceContainerLowest,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurface,
            title = { Text("Rename Icon") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(40) },
                    label = { Text("Display label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = text.isNotBlank(),
                    onClick = {
                        onRenameIcon(target, text.trim())
                        renamingStyle = null
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingStyle = null }) { Text("Cancel") }
            },
        )
    }

    deleteConfirmList?.let { itemsToDelete ->
        AlertDialog(
            onDismissRequest = { deleteConfirmList = null },
            containerColor = colors.surfaceContainerLowest,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant,
            title = { Text("Delete ${itemsToDelete.size} icon(s)?") },
            text = { Text("This removes the saved recipe(s) and rendered PNG(s) from Pebble Icons. Your actual apps are unaffected.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteIcons(itemsToDelete.map { it.packageName })
                        selectedPkgs = emptySet()
                        deleteConfirmList = null
                    },
                ) { Text("Delete", color = colors.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmList = null }) { Text("Cancel") }
            },
        )
    }
}
