package com.pebble.icons.ui.apply

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pebble.icons.MainUiState
import com.pebble.icons.data.IconStyle
import com.pebble.icons.export.DetectedLauncher
import com.pebble.icons.ui.components.FloatingTopBar
import com.pebble.icons.ui.components.FullPillShape
import com.pebble.icons.ui.components.MediumCardShape
import com.pebble.icons.ui.components.PebbMascot
import com.pebble.icons.ui.components.PebbState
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
    mascotEnabled: Boolean,
    onApplyToLauncher: (DetectedLauncher) -> Unit,
    onPinShortcut: (IconStyle) -> Unit,
    onExportZip: (Boolean) -> Unit,
    onSharePebble: () -> Unit,
    onImportPebble: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
) {
    val colors = PebbleTheme.colors
    val primaryLauncher = uiState.launchers.firstOrNull { it.isDefault } ?: uiState.launchers.firstOrNull()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 96.dp,
                bottom = 128.dp,
                start = PebbleSpacing.PageMargin,
                end = PebbleSpacing.PageMargin,
            ),
            verticalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterXl),
        ) {
            // Pebb Celebration & Primary Apply Card
            item {
                PebbleCard(shape = SoftCardShape, elevation = 14.dp, contentPadding = PaddingValues(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        PebbMascot(
                            state = if (customStyles.isNotEmpty()) PebbState.CHEER else PebbState.THINK,
                            size = 82.dp,
                            enabled = mascotEnabled,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (customStyles.isNotEmpty()) "Ready to ship!" else "Create icons first",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = if (customStyles.isNotEmpty()) {
                                    "${customStyles.size} custom icons ready to pin or export with Icon Pack API XML."
                                } else {
                                    "Use Auto-Theme All on Home or edit an app in Create."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    PillButton(
                        text = primaryLauncher?.let { "Apply via ${it.label}" } ?: "Export Pack .zip",
                        icon = Icons.Rounded.RocketLaunch,
                        onClick = {
                            if (primaryLauncher != null) onApplyToLauncher(primaryLauncher) else onExportZip(false)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Honest Android limitation info pill
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Android does not allow one app to silently replace icons inside another launcher. Use Pinned Shortcuts for instant custom icons on OriginOS, open Icon Pack settings in Lawnchair/Nova, or export a .zip pack below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }

            // Detected Launchers
            item {
                Column(verticalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterMd)) {
                    SectionHeader(title = "Launchers")
                    if (uiState.launchers.isEmpty()) {
                        PebbleCard {
                            Text("No home launchers detected.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.launchers.forEach { launcher ->
                                Surface(
                                    shape = FullPillShape,
                                    color = colors.surfaceContainerLowest,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Home,
                                                contentDescription = null,
                                                tint = if (launcher.isDefault) colors.primary else colors.onSurfaceVariant,
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = launcher.label,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = buildString {
                                                        if (launcher.isDefault) append("Default · ")
                                                        append(if (launcher.supportsIconPackApi) "Icon Pack API" else "Use Pin Shortcut")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (launcher.supportsIconPackApi) colors.success else colors.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        PillButton(
                                            text = "Apply",
                                            onClick = { onApplyToLauncher(launcher) },
                                            containerColor = if (launcher.isDefault) colors.primary else colors.surfaceContainer,
                                            contentColor = if (launcher.isDefault) colors.onPrimary else colors.onSurface,
                                            elevation = 0.dp,
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Export & Backup grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterMd)) {
                    SectionHeader(title = "Export & Backup")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterMd),
                    ) {
                        ExportTile(
                            title = "Export .zip",
                            subtitle = "appfilter.xml",
                            icon = Icons.Rounded.Download,
                            iconTint = colors.primary,
                            modifier = Modifier.weight(1f),
                            onClick = { onExportZip(true) },
                        )
                        ExportTile(
                            title = "Share .pebble",
                            subtitle = "Style recipes",
                            icon = Icons.Rounded.Share,
                            iconTint = colors.tertiary,
                            modifier = Modifier.weight(1f),
                            onClick = onSharePebble,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterMd),
                    ) {
                        ExportTile(
                            title = "Import .pebble",
                            subtitle = "Load styles",
                            icon = Icons.Rounded.UploadFile,
                            iconTint = colors.secondary,
                            modifier = Modifier.weight(1f),
                            onClick = onImportPebble,
                        )
                        ExportTile(
                            title = "Backup / Restore",
                            subtitle = "Local JSON",
                            icon = Icons.Rounded.Backup,
                            iconTint = colors.success,
                            modifier = Modifier.weight(1f),
                            onClick = onBackup,
                        )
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

            // Pin to Home Screen (works on OriginOS!)
            if (customStyles.isNotEmpty()) {
                item {
                    SectionHeader(title = "Pin to Home Screen")
                }
                items(customStyles.take(30), key = { it.packageName }) { style ->
                    val thumb = remember(style.renderedPngPath, style.updatedAtMs) {
                        style.renderedPngPath?.let { path ->
                            val f = File(path)
                            if (f.exists()) {
                                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                                runCatching { BitmapFactory.decodeFile(f.absolutePath, opts) }.getOrNull()
                            } else null
                        }
                    }
                    Surface(
                        shape = FullPillShape,
                        color = colors.surfaceContainerLowest,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                if (thumb != null) {
                                    Image(
                                        bitmap = thumb.asImageBitmap(),
                                        contentDescription = style.appLabel,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(style.appLabel, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            Surface(
                shape = FullPillShape,
                color = colors.surfaceContainerLow,
            ) {
                Text(
                    text = "${customStyles.size} ready",
                    style = MonoSmStyle,
                    color = colors.success,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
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
    PebbleCard(
        modifier = modifier,
        shape = MediumCardShape,
        elevation = 8.dp,
        onClick = onClick,
        contentPadding = PaddingValues(16.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(26.dp))
        Spacer(Modifier.height(10.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(text = subtitle, style = MonoSmStyle, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
