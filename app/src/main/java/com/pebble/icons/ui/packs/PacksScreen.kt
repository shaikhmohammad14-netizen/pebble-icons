package com.pebble.icons.ui.packs

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pebble.icons.MainUiState
import com.pebble.icons.R
import com.pebble.icons.data.InstalledAppInfo
import com.pebble.icons.data.PackEntity
import com.pebble.icons.iconpack.LoadedPackData
import com.pebble.icons.iconpack.PackEngine
import com.pebble.icons.ui.components.FloatingTopBar
import com.pebble.icons.ui.components.FullPillShape
import com.pebble.icons.ui.components.MediumCardShape
import com.pebble.icons.ui.components.PebbMascot
import com.pebble.icons.ui.components.PebbState
import com.pebble.icons.ui.components.PebbleCard
import com.pebble.icons.ui.components.PillButton
import com.pebble.icons.ui.components.PillChip
import com.pebble.icons.ui.components.PillIconButton
import com.pebble.icons.ui.components.PillSearchBar
import com.pebble.icons.ui.components.SoftCardShape
import com.pebble.icons.ui.theme.MonoSmStyle
import com.pebble.icons.ui.theme.PebbleSpacing
import com.pebble.icons.ui.theme.PebbleTheme

private enum class PackFilter(val label: String) {
    ALL("All"),
    INSTALLED("Installed"),
    ZIP("Imported .zip"),
    UNMATCHED("Unmatched"),
}

@Composable
fun PacksScreen(
    uiState: MainUiState,
    packEngine: PackEngine,
    mascotEnabled: Boolean,
    onImportZip: () -> Unit,
    onRefreshPacks: () -> Unit,
    onSelectPack: (String?) -> Unit,
    onMovePriority: (String, Int) -> Unit,
    onDeletePack: (PackEntity) -> Unit,
    onShareRequestList: () -> Unit,
    onEditAppWithPackIcon: (InstalledAppInfo, String, String) -> Unit,
    onEditUnmatchedApp: (InstalledAppInfo) -> Unit,
) {
    val selectedPack = remember(uiState.selectedPackId, uiState.loadedPacks) {
        uiState.loadedPacks.firstOrNull { it.entity.packId == uiState.selectedPackId }
    }
    if (selectedPack != null) {
        PackDetailScreen(
            pack = selectedPack,
            packEngine = packEngine,
            installedApps = uiState.installedApps,
            onBack = { onSelectPack(null) },
            onPickIconForApp = { app, drawable ->
                onEditAppWithPackIcon(app, selectedPack.entity.packId, drawable)
            },
        )
        return
    }

    val colors = PebbleTheme.colors
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(PackFilter.ALL) }
    var showPriorityDialog by remember { mutableStateOf(false) }

    val filteredPacks = remember(uiState.packs, query, filter) {
        uiState.packs.filter { p ->
            val matchesFilter = when (filter) {
                PackFilter.ALL -> true
                PackFilter.INSTALLED -> !p.isZipImport
                PackFilter.ZIP -> p.isZipImport
                PackFilter.UNMATCHED -> false
            }
            val matchesQuery = query.isBlank() ||
                p.name.contains(query, ignoreCase = true) ||
                p.packageName.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val filteredUnmatched = remember(uiState.unmatchedApps, query) {
        uiState.unmatchedApps.filter {
            query.isBlank() ||
                it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 96.dp,
                bottom = 128.dp,
                start = PebbleSpacing.PageMargin,
                end = PebbleSpacing.PageMargin,
            ),
            verticalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterLg),
        ) {
            item {
                PillSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search packs, apps, or appfilter…",
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterSm),
                ) {
                    PillChip(
                        text = "All (${uiState.packs.size})",
                        selected = filter == PackFilter.ALL,
                        onClick = { filter = PackFilter.ALL },
                    )
                    PillChip(
                        text = "Installed",
                        selected = filter == PackFilter.INSTALLED,
                        onClick = { filter = PackFilter.INSTALLED },
                    )
                    PillChip(
                        text = "Imported .zip",
                        selected = filter == PackFilter.ZIP,
                        onClick = { filter = PackFilter.ZIP },
                    )
                    PillChip(
                        text = "Unmatched (${uiState.unmatchedApps.size})",
                        selected = filter == PackFilter.UNMATCHED,
                        onClick = { filter = PackFilter.UNMATCHED },
                    )
                }
            }

            // Fallback Priority Pill
            item {
                val summary = if (uiState.packs.isEmpty()) {
                    "Priority: No icon packs yet"
                } else {
                    "Priority: " + uiState.packs.take(3).joinToString(" → ") { it.name }
                }
                Surface(
                    shape = FullPillShape,
                    color = colors.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        PillButton(
                            text = "Edit Order",
                            onClick = { showPriorityDialog = true },
                            enabled = uiState.packs.size > 1,
                            containerColor = colors.surfaceContainerLowest,
                            contentColor = colors.primary,
                            elevation = 4.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            if (filter == PackFilter.UNMATCHED) {
                if (filteredUnmatched.isEmpty()) {
                    item {
                        PebbleCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                PebbMascot(PebbState.CHEER, size = 64.dp, enabled = mascotEnabled)
                                Text(
                                    text = "Every installed app is matched or styled!",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.onSurface,
                                )
                            }
                        }
                    }
                } else {
                    items(filteredUnmatched, key = { it.packageName }) { app ->
                        PebbleCard(
                            shape = MediumCardShape,
                            elevation = 6.dp,
                            onClick = { onEditUnmatchedApp(app) },
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MonoSmStyle,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                PillButton(
                                    text = "Style",
                                    onClick = { onEditUnmatchedApp(app) },
                                    containerColor = colors.surfaceContainer,
                                    contentColor = colors.primary,
                                    elevation = 0.dp,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                if (filteredPacks.isEmpty()) {
                    item {
                        PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                PebbMascot(PebbState.THINK, size = 72.dp, enabled = mascotEnabled)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "No icon packs found",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.onSurface,
                                    )
                                    Text(
                                        text = "Install a 3rd-party pack from Play Store or import any .zip archive with appfilter.xml.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PillButton(
                                            text = "Import .zip",
                                            icon = Icons.Rounded.UploadFile,
                                            onClick = onImportZip,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        )
                                        PillButton(
                                            text = "Rescan",
                                            icon = Icons.Rounded.Refresh,
                                            onClick = onRefreshPacks,
                                            containerColor = colors.surfaceContainer,
                                            contentColor = colors.onSurface,
                                            elevation = 0.dp,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(filteredPacks, key = { it.packId }) { pack ->
                        val matchPct = if (pack.totalAppsCount > 0) {
                            ((pack.matchedCount * 100f) / pack.totalAppsCount).toInt().coerceIn(0, 100)
                        } else 0
                        PebbleCard(
                            shape = SoftCardShape,
                            elevation = 10.dp,
                            contentPadding = PaddingValues(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.pebb_packs),
                                    contentDescription = "${pack.name} preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(16.dp)),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = pack.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Surface(
                                            shape = FullPillShape,
                                            color = colors.surfaceContainerLow,
                                        ) {
                                            Text(
                                                text = "$matchPct% match",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (matchPct >= 70) colors.success else colors.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "v${pack.versionName} · ${pack.iconCount} icons · ${pack.matchedCount}/${pack.totalAppsCount} apps",
                                        style = MonoSmStyle,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (pack.isZipImport) "Imported .zip · #${pack.priorityOrder + 1}" else "Icon Pack API · #${pack.priorityOrder + 1}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (pack.isZipImport) {
                                        PillIconButton(
                                            icon = Icons.Rounded.Delete,
                                            contentDescription = "Remove imported pack",
                                            onClick = { onDeletePack(pack) },
                                            size = 36.dp,
                                            containerColor = colors.errorContainer.copy(alpha = 0.7f),
                                            contentColor = colors.error,
                                        )
                                    }
                                    PillButton(
                                        text = if (pack.priorityOrder == 0) "Open Pack" else "Browse",
                                        onClick = { onSelectPack(pack.packId) },
                                        containerColor = if (pack.priorityOrder == 0) colors.primary else colors.surfaceContainer,
                                        contentColor = if (pack.priorityOrder == 0) colors.onPrimary else colors.onSurface,
                                        elevation = if (pack.priorityOrder == 0) 6.dp else 0.dp,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Unmatched Apps Report Card
            item {
                PebbleCard(shape = SoftCardShape, elevation = 8.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Unmatched Apps Report",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = "${uiState.unmatchedApps.size} apps need custom icons or a pack request",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        PillButton(
                            text = "Request List",
                            icon = Icons.Rounded.Share,
                            enabled = uiState.unmatchedApps.isNotEmpty(),
                            onClick = onShareRequestList,
                            containerColor = colors.surfaceContainer,
                            contentColor = colors.primary,
                            elevation = 0.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        FloatingTopBar(
            title = "Icon Packs",
            leadingIcon = Icons.Rounded.Inventory2,
            leadingContainerColor = colors.secondaryContainer,
            leadingContentColor = colors.onSecondaryContainer,
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            PillButton(
                text = "Import .zip",
                icon = Icons.Rounded.UploadFile,
                onClick = onImportZip,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }

    if (showPriorityDialog) {
        AlertDialog(
            onDismissRequest = { showPriorityDialog = false },
            title = { Text("Pack Priority Order") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Higher packs are preferred first during Auto-Theme All.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    uiState.packs.forEachIndexed { idx, p ->
                        Surface(
                            shape = FullPillShape,
                            color = colors.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "${idx + 1}. ${p.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Row {
                                    PillIconButton(
                                        icon = Icons.Rounded.ArrowUpward,
                                        contentDescription = "Move up",
                                        enabled = idx > 0,
                                        onClick = { onMovePriority(p.packId, -1) },
                                        size = 32.dp,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    PillIconButton(
                                        icon = Icons.Rounded.ArrowDownward,
                                        contentDescription = "Move down",
                                        enabled = idx < uiState.packs.lastIndex,
                                        onClick = { onMovePriority(p.packId, 1) },
                                        size = 32.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPriorityDialog = false }) { Text("Done") }
            },
        )
    }
}

@Composable
private fun PackDetailScreen(
    pack: LoadedPackData,
    packEngine: PackEngine,
    installedApps: List<InstalledAppInfo>,
    onBack: () -> Unit,
    onPickIconForApp: (InstalledAppInfo, String) -> Unit,
) {
    val colors = PebbleTheme.colors
    var search by remember { mutableStateOf("") }
    var chosenDrawable by remember { mutableStateOf<String?>(null) }

    val filtered = remember(pack.drawables, search) {
        pack.drawables.filter { search.isBlank() || it.contains(search, ignoreCase = true) }.take(240)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 92.dp, start = PebbleSpacing.PageMargin, end = PebbleSpacing.PageMargin),
        ) {
            PillSearchBar(
                query = search,
                onQueryChange = { search = it },
                placeholder = "Search ${pack.entity.iconCount} icons…",
            )
            Spacer(Modifier.height(12.dp))
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 68.dp),
                contentPadding = PaddingValues(bottom = 128.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(filtered, key = { it }) { drawable ->
                    val bmp = remember(pack.entity.packId, drawable) {
                        packEngine.loadPackIconBitmap(pack.entity.packId, drawable, 128)
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceContainerLowest,
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { chosenDrawable = drawable },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = drawable,
                                    modifier = Modifier.size(38.dp),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceContainer),
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = drawable,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        FloatingTopBar(
            title = pack.entity.name,
            subtitle = "${pack.entity.iconCount} icons",
            leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
            leadingContainerColor = colors.surfaceContainerLow,
            leadingContentColor = colors.onSurface,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .clickable(onClick = onBack),
        ) {
            PillButton(
                text = "Back",
                onClick = onBack,
                containerColor = colors.surfaceContainer,
                contentColor = colors.onSurface,
                elevation = 0.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }

    if (chosenDrawable != null) {
        AlertDialog(
            onDismissRequest = { chosenDrawable = null },
            title = { Text("Apply '$chosenDrawable' to…") },
            text = {
                LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(installedApps.take(80), key = { it.packageName }) { app ->
                        Surface(
                            shape = FullPillShape,
                            color = colors.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(FullPillShape)
                                .clickable {
                                    val d = chosenDrawable!!
                                    chosenDrawable = null
                                    onPickIconForApp(app, d)
                                },
                        ) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { chosenDrawable = null }) { Text("Cancel") }
            },
        )
    }
}
