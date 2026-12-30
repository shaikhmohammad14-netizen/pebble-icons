package com.pebble.icons.ui.apply

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pebble.icons.MainUiState
import com.pebble.icons.data.AppliedState
import com.pebble.icons.data.IconStyle
import com.pebble.icons.export.DetectedLauncher
import com.pebble.icons.ui.components.FloatingTopBar
import com.pebble.icons.ui.components.FullPillShape
import com.pebble.icons.ui.components.MediumCardShape
import com.pebble.icons.ui.components.MuseMascot
import com.pebble.icons.ui.components.MuseState
import com.pebble.icons.ui.components.PebbleCard
import com.pebble.icons.ui.components.PillButton
import com.pebble.icons.ui.components.SectionHeader
import com.pebble.icons.ui.components.SoftCardShape
import com.pebble.icons.ui.theme.MonoSmStyle
import com.pebble.icons.ui.theme.PebbleSpacing
import com.pebble.icons.ui.theme.PebbleTheme
import java.io.File

@Composable
fun ApplyScreen(
    uiState: MainUiState,
    customStyles: List<IconStyle>,
    appliedState: AppliedState?,
    mascotEnabled: Boolean,
    onApplyToLauncher: (DetectedLauncher) -> Unit,
    onUnapplyAll: (restoreOriginals: Boolean) -> Unit,
    onPinShortcut: (IconStyle) -> Unit,
    onExportStandaloneApk: (packName: String, versionName: String) -> Unit,
    onSaveApkToFiles: () -> Unit,
    onShareApk: () -> Unit,
    onInstallApk: () -> Unit,
    onExportZip: (Boolean) -> Unit,
    onSharePebble: () -> Unit,
    onImportPebble: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onOpenLauncherSettings: () -> Unit,
) {
    val colors = PebbleTheme.colors
    val compatibleLaunchers = remember(uiState.launchers) { uiState.launchers.filter { it.supportsIconPackApi } }
    val primaryLauncher = compatibleLaunchers.firstOrNull { it.isDefault } ?: compatibleLaunchers.firstOrNull()

    var packName by remember { mutableStateOf("My Pebble Pack") }
    var packVersion by remember { mutableStateOf("1.0.0") }
    var showUnapplyDialog by remember { mutableStateOf(false) }
    var showRestoreOriginalsDialog by remember { mutableStateOf(false) }

    val apkState = uiState.apkExportState

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 96.dp, bottom = 132.dp, start = PebbleSpacing.PageMargin, end = PebbleSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Status + MUSE card
            item {
                val isApplied = appliedState?.isApplied == true
                PebbleCard(shape = SoftCardShape, elevation = 14.dp, contentPadding = PaddingValues(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        MuseMascot(
                            state = when {
                                apkState.error != null -> MuseState.SAD
                                apkState.lastResult != null -> MuseState.CHEER
                                customStyles.isNotEmpty() -> MuseState.HAPPY
                                else -> MuseState.THINK
                            },
                            size = 82.dp,
                            enabled = mascotEnabled,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = FullPillShape,
                                color = if (isApplied) colors.success.copy(alpha = 0.16f) else colors.surfaceContainer,
                            ) {
                                Text(
                                    text = if (isApplied) "Applied · ${appliedState?.lastLauncherName.orEmpty()}" else "Not applied",
                                    style = MonoSmStyle,
                                    color = if (isApplied) colors.success else colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = if (customStyles.isNotEmpty()) "Ready to ship!" else "Create icons first",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = "${customStyles.size} custom icons ready for standalone APK export or launcher apply.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PillButton(
                            text = primaryLauncher?.let { "Apply in ${it.label}" } ?: "Choose Launcher",
                            icon = Icons.Rounded.RocketLaunch,
                            onClick = { if (primaryLauncher != null) onApplyToLauncher(primaryLauncher) else onOpenLauncherSettings() },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PillButton(
                            text = "Unapply All",
                            icon = Icons.Rounded.Undo,
                            onClick = { showUnapplyDialog = true },
                            containerColor = colors.surfaceContainer,
                            contentColor = colors.onSurface,
                            elevation = 0.dp,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 10.dp),
                        )
                        PillButton(
                            text = "Restore Originals",
                            icon = Icons.Rounded.Restore,
                            onClick = { showRestoreOriginalsDialog = true },
                            containerColor = colors.errorContainer.copy(alpha = 0.72f),
                            contentColor = colors.error,
                            elevation = 0.dp,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 10.dp),
                        )
                    }
                }
            }

            // REAL Standalone Icon Pack APK Export Card
            item {
                PebbleCard(shape = SoftCardShape, elevation = 12.dp, contentPadding = PaddingValues(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Android, null, tint = colors.success, modifier = Modifier.size(26.dp))
                        Column {
                            Text("Export Standalone Icon Pack APK", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text("Real binary manifest, resources.arsc, classes.dex & v2 signing", style = MonoSmStyle, color = colors.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = packName,
                            onValueChange = { packName = it.take(28) },
                            label = { Text("Pack name") },
                            singleLine = true,
                            modifier = Modifier.weight(1.5f),
                        )
                        OutlinedTextField(
                            value = packVersion,
                            onValueChange = { packVersion = it.take(10) },
                            label = { Text("Version") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    PillButton(
                        text = if (apkState.running) "Building APK… ${(apkState.progress * 100).toInt()}%" else "Create Signed APK (${customStyles.size} icons)",
                        icon = Icons.Rounded.Android,
                        enabled = !apkState.running && customStyles.isNotEmpty(),
                        onClick = { onExportStandaloneApk(packName, packVersion) },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    AnimatedVisibility(visible = apkState.running) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            LinearProgressIndicator(
                                progress = { apkState.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(FullPillShape),
                                color = colors.primary,
                                trackColor = colors.surfaceContainerHigh,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(apkState.status, style = MonoSmStyle, color = colors.primary)
                        }
                    }

                    apkState.error?.let { err ->
                        Spacer(Modifier.height(10.dp))
                        Surface(shape = RoundedCornerShape(14.dp), color = colors.errorContainer, modifier = Modifier.fillMaxWidth()) {
                            Text(err, style = MaterialTheme.typography.bodyMedium, color = colors.onErrorContainer, modifier = Modifier.padding(12.dp))
                        }
                    }

                    apkState.lastResult?.let { res ->
                        Spacer(Modifier.height(12.dp))
                        Surface(shape = RoundedCornerShape(18.dp), color = colors.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = colors.success, modifier = Modifier.size(18.dp))
                                    Text(res.fileName, style = MaterialTheme.typography.titleMedium, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    "${res.fileSizeBytes / 1024} KB · ${res.iconCount} icons · ${res.packageName}",
                                    style = MonoSmStyle,
                                    color = colors.onSurfaceVariant,
                                )
                                Text(res.downloadsNote, style = MaterialTheme.typography.bodyMedium, color = colors.success)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    PillButton(
                                        text = "Save to Files",
                                        icon = Icons.Rounded.Download,
                                        onClick = onSaveApkToFiles,
                                        containerColor = colors.surfaceContainer,
                                        contentColor = colors.onSurface,
                                        elevation = 0.dp,
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 10.dp),
                                    )
                                    PillButton(
                                        text = "Share",
                                        icon = Icons.Rounded.Share,
                                        onClick = onShareApk,
                                        containerColor = colors.surfaceContainer,
                                        contentColor = colors.onSurface,
                                        elevation = 0.dp,
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 10.dp),
                                    )
                                    PillButton(
                                        text = "Install",
                                        icon = Icons.Rounded.InstallMobile,
                                        onClick = onInstallApk,
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 10.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compatible Launchers Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Compatible Launchers", actionText = "Manage", onAction = onOpenLauncherSettings)
                    if (compatibleLaunchers.isEmpty()) {
                        PebbleCard {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Rounded.Info, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    "No Icon Pack API launcher detected (Lawnchair, Nova, Niagara, Smart Launcher). Use Pin Shortcut below on OriginOS, or install Lawnchair/Nova to apply your exported APK.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            compatibleLaunchers.forEach { launcher ->
                                Surface(
                                    shape = FullPillShape,
                                    color = colors.surfaceContainerLowest,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.glassBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Rounded.Home, null, tint = if (launcher.isDefault) colors.primary else colors.onSurfaceVariant)
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text(launcher.label, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                                                Text(if (launcher.isDefault) "Default · Icon Pack API" else "Icon Pack API", style = MaterialTheme.typography.labelSmall, color = colors.success)
                                            }
                                        }
                                        PillButton("Apply", onClick = { onApplyToLauncher(launcher) }, elevation = 0.dp, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Secondary Exports & Backup
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Archive & Backup")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ExportTile("Export .zip", "appfilter.xml", Icons.Rounded.Download, colors.primary, Modifier.weight(1f)) { onExportZip(true) }
                        ExportTile("Share .pebble", "Style JSON", Icons.Rounded.Share, colors.tertiary, Modifier.weight(1f), onSharePebble)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ExportTile("Import .pebble", "Load styles", Icons.Rounded.UploadFile, colors.secondary, Modifier.weight(1f), onImportPebble)
                        ExportTile("Backup", "Save file", Icons.Rounded.Backup, colors.success, Modifier.weight(1f), onBackup)
                    }
                    PillButton(
                        text = "Restore from Backup File",
                        icon = Icons.Rounded.Restore,
                        onClick = onRestore,
                        containerColor = colors.surfaceContainerLow,
                        contentColor = colors.onSurface,
                        elevation = 0.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Pin to Home Screen (works directly on OriginOS!)
            if (customStyles.isNotEmpty()) {
                item { SectionHeader(title = "Pin to Home Screen") }
                items(customStyles.take(30), key = { it.packageName }) { style ->
                    val thumb = remember(style.renderedPngPath, style.updatedAtMs) {
                        style.renderedPngPath?.let { path ->
                            File(path).takeIf(File::exists)?.let { f ->
                                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                                runCatching { BitmapFactory.decodeFile(f.absolutePath, opts) }.getOrNull()
                            }
                        }
                    }
                    Surface(
                        shape = FullPillShape,
                        color = colors.surfaceContainerLowest,
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.glassBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                if (thumb != null) {
                                    Image(thumb.asImageBitmap(), style.appLabel, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)))
                                    Spacer(Modifier.width(12.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(style.appLabel, style = MaterialTheme.typography.titleMedium, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(style.presetName, style = MonoSmStyle, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            PillButton(
                                text = "Pin",
                                icon = Icons.Rounded.PushPin,
                                onClick = { onPinShortcut(style) },
                                containerColor = colors.surfaceContainer,
                                contentColor = colors.primary,
                                elevation = 0.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        FloatingTopBar(
            title = "Apply & Export",
            leadingIcon = Icons.Rounded.RocketLaunch,
            leadingContainerColor = colors.tertiaryContainer,
            leadingContentColor = colors.onTertiaryContainer,
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Surface(shape = FullPillShape, color = colors.surfaceContainerLow) {
                Text("${customStyles.size} ready", style = MonoSmStyle, color = colors.success, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
            }
        }
    }

    if (showUnapplyDialog) {
        AlertDialog(
            onDismissRequest = { showUnapplyDialog = false },
            containerColor = colors.surfaceContainerLowest,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant,
            title = { Text("Unapply All Icons?") },
            text = { Text("Marks all icons unapplied inside Pebble while keeping your saved icon recipes intact. In third-party launchers (Lawnchair/Nova/Niagara), switch Icon Pack back to Default; remove any pinned shortcuts on OriginOS.") },
            confirmButton = {
                TextButton(onClick = { showUnapplyDialog = false; onUnapplyAll(false) }) { Text("Unapply") }
            },
            dismissButton = {
                TextButton(onClick = { showUnapplyDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showRestoreOriginalsDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreOriginalsDialog = false },
            containerColor = colors.surfaceContainerLowest,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant,
            title = { Text("Restore Original Icons?") },
            text = { Text("This clears all saved custom icon recipes in Pebble Icons and resets your applied status so everything returns to original icons.") },
            confirmButton = {
                TextButton(onClick = { showRestoreOriginalsDialog = false; onUnapplyAll(true) }) {
                    Text("Restore", color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreOriginalsDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ExportTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = PebbleTheme.colors
    PebbleCard(modifier = modifier, shape = MediumCardShape, elevation = 8.dp, onClick = onClick, contentPadding = PaddingValues(16.dp)) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = MonoSmStyle, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
