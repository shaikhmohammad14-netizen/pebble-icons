package com.pebble.icons.ui.home

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pebble.icons.AutoThemeProgress
import com.pebble.icons.MainUiState
import com.pebble.icons.R
import com.pebble.icons.data.AppliedState
import com.pebble.icons.data.IconStyle
import com.pebble.icons.ui.components.FloatingTopBar
import com.pebble.icons.ui.components.FullPillShape
import com.pebble.icons.ui.components.PebbMascot
import com.pebble.icons.ui.components.PebbState
import com.pebble.icons.ui.components.PebbleCard
import com.pebble.icons.ui.components.PillButton
import com.pebble.icons.ui.components.PillIconButton
import com.pebble.icons.ui.components.SectionHeader
import com.pebble.icons.ui.components.SoftCardShape
import com.pebble.icons.ui.components.StatPillCard
import com.pebble.icons.ui.components.pebbleShadow
import com.pebble.icons.ui.theme.MonoSmStyle
import com.pebble.icons.ui.theme.PebbleSpacing
import com.pebble.icons.ui.theme.PebbleTheme
import java.io.File

@Composable
fun HomeScreen(
    uiState: MainUiState,
    customStyles: List<IconStyle>,
    appliedState: AppliedState?,
    mascotEnabled: Boolean,
    onPebbTap: () -> Unit,
    onAutoThemeAll: () -> Unit,
    onCancelAutoTheme: () -> Unit,
    onNewIcon: () -> Unit,
    onImportPack: () -> Unit,
    onGoApply: () -> Unit,
    onGoPacks: () -> Unit,
    onGoSettings: () -> Unit,
    onOpenRecentStyle: (IconStyle) -> Unit,
    onExitApp: () -> Unit,
) {
    val colors = PebbleTheme.colors
    val lastApplyText = remember(appliedState) {
        val ts = appliedState?.lastAppliedAtMs ?: 0L
        if (ts <= 0L) "Never" else formatRelativeTime(ts)
    }
    val lastApplySub = appliedState?.lastLauncherName?.takeIf { it.isNotBlank() } ?: "Ready to apply"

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
            // Pebb Mascot Tip Soft-Pill Card
            item {
                val activePebbState = when {
                    uiState.autoThemeProgress.running -> PebbState.THINK
                    uiState.pebbState != PebbState.IDLE -> uiState.pebbState
                    uiState.installedApps.isEmpty() -> PebbState.THINK
                    else -> PebbState.IDLE
                }
                PebbleCard(
                    shape = SoftCardShape,
                    elevation = 14.dp,
                    contentPadding = PaddingValues(PebbleSpacing.GutterLg),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterLg),
                    ) {
                        PebbMascot(
                            state = activePebbState,
                            size = 84.dp,
                            enabled = mascotEnabled,
                            onClick = onPebbTap,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "MUSE TIP",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary,
                            )
                            Text(
                                text = uiState.tipBanner ?: if (uiState.unmatchedApps.isNotEmpty()) {
                                    "${uiState.unmatchedApps.size} installed apps are still unthemed. Match them in one tap!"
                                } else if (customStyles.isNotEmpty()) {
                                    "All ${uiState.installedApps.size} apps are covered. Ready to export a signed APK!"
                                } else {
                                    "Tap MUSE for studio tips, or start styling any app below."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                            )
                            PillButton(
                                text = if (uiState.autoThemeProgress.running) "Theming…" else "Auto-Theme All",
                                icon = Icons.Rounded.AutoAwesome,
                                enabled = !uiState.autoThemeProgress.running && uiState.installedApps.isNotEmpty(),
                                onClick = onAutoThemeAll,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }

                    AnimatedVisibility(visible = uiState.autoThemeProgress.running) {
                        AutoThemeProgressBar(uiState.autoThemeProgress, onCancelAutoTheme)
                    }
                }
            }

            // 2x2 Stat Pills Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterMd)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterMd),
                    ) {
                        StatPillCard(
                            label = "Customized",
                            value = customStyles.size.toString(),
                            subtitle = "Icons styled",
                            icon = Icons.Rounded.Brush,
                            iconTint = colors.primary,
                            modifier = Modifier.weight(1f),
                            onClick = onNewIcon,
                        )
                        StatPillCard(
                            label = "Packs",
                            value = uiState.packs.size.toString(),
                            subtitle = "3rd-party active",
                            icon = Icons.Rounded.Inventory2,
                            iconTint = colors.secondary,
                            modifier = Modifier.weight(1f),
                            onClick = onGoPacks,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterMd),
                    ) {
                        StatPillCard(
                            label = "Unthemed",
                            value = uiState.unmatchedApps.size.toString(),
                            subtitle = "Apps remaining",
                            icon = Icons.Rounded.Apps,
                            iconTint = colors.tertiary,
                            modifier = Modifier.weight(1f),
                            onClick = onGoPacks,
                        )
                        StatPillCard(
                            label = "Last Apply",
                            value = lastApplyText,
                            subtitle = lastApplySub,
                            icon = Icons.Rounded.CheckCircle,
                            iconTint = colors.success,
                            compactValue = true,
                            modifier = Modifier.weight(1f),
                            onClick = onGoApply,
                        )
                    }
                }
            }

            // Quick Actions Pill Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterMd)) {
                    SectionHeader(title = "Quick Actions")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterSm),
                    ) {
                        PillButton(
                            text = "New Icon",
                            icon = Icons.Rounded.Add,
                            onClick = onNewIcon,
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                        )
                        PillButton(
                            text = "Import Pack",
                            icon = Icons.Rounded.UploadFile,
                            onClick = onImportPack,
                            containerColor = colors.surfaceContainerLowest,
                            contentColor = colors.onSurface,
                            elevation = 6.dp,
                        )
                        PillButton(
                            text = "Apply Set",
                            icon = Icons.Rounded.RocketLaunch,
                            onClick = onGoApply,
                            containerColor = colors.surfaceContainerLowest,
                            contentColor = colors.onSurface,
                            elevation = 6.dp,
                        )
                    }
                }
            }

            // Recent Edits Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterMd)) {
                    SectionHeader(
                        title = "Recent Edits",
                        actionText = if (customStyles.isNotEmpty()) "View all" else null,
                        onAction = onNewIcon,
                    )
                    if (customStyles.isEmpty()) {
                        PebbleCard(
                            shape = SoftCardShape,
                            elevation = 8.dp,
                            onClick = onNewIcon,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.pebb_packs),
                                    contentDescription = "Sample pebble icons",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(18.dp)),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "No custom icons yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.onSurface,
                                    )
                                    Text(
                                        text = "Tap here to style your first app or run Auto-Theme All above.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        val recents = customStyles.take(6)
                        Column(verticalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterMd)) {
                            recents.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterMd),
                                ) {
                                    pair.forEach { style ->
                                        RecentEditCard(
                                            style = style,
                                            modifier = Modifier.weight(1f),
                                            onClick = { onOpenRecentStyle(style) },
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Top Pill Bar
        FloatingTopBar(
            title = "Pebble",
            leadingIcon = Icons.Rounded.Palette,
            leadingContainerColor = colors.primary,
            leadingContentColor = colors.onPrimary,
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Surface(
                shape = FullPillShape,
                color = colors.surfaceContainer,
            ) {
                Text(
                    text = "v2.0",
                    style = MonoSmStyle,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            PillIconButton(
                icon = Icons.Rounded.Tune,
                contentDescription = "Open settings",
                onClick = onGoSettings,
                size = 38.dp,
            )
            PillIconButton(
                icon = Icons.Rounded.PowerSettingsNew,
                contentDescription = "Exit Pebble Icons",
                onClick = onExitApp,
                size = 38.dp,
                containerColor = colors.errorContainer.copy(alpha = 0.7f),
                contentColor = colors.error,
            )
        }
    }
}

@Composable
private fun AutoThemeProgressBar(
    progress: AutoThemeProgress,
    onCancel: () -> Unit,
) {
    val colors = PebbleTheme.colors
    Spacer(Modifier.height(12.dp))
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${progress.current}/${progress.total} · ${progress.currentAppLabel}",
                    style = MonoSmStyle,
                    color = colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                PillIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Cancel Auto-Theme",
                    onClick = onCancel,
                    size = 28.dp,
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = {
                    if (progress.total > 0) progress.current.toFloat() / progress.total.toFloat() else 0f
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(FullPillShape),
                color = colors.primary,
                trackColor = colors.surfaceContainerHigh,
            )
        }
    }
}

@Composable
private fun RecentEditCard(
    style: IconStyle,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = PebbleTheme.colors
    val thumb = remember(style.renderedPngPath, style.updatedAtMs) {
        style.renderedPngPath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                runCatching { BitmapFactory.decodeFile(file.absolutePath, opts) }.getOrNull()
            } else null
        }
    }

    PebbleCard(
        modifier = modifier,
        shape = SoftCardShape,
        elevation = 8.dp,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.primaryContainer.copy(alpha = 0.16f)),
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
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = style.appLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = style.presetName,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun formatRelativeTime(timestampMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> "Just now"
        diffSec < 3600 -> "${diffSec / 60}m ago"
        diffSec < 86400 -> "${diffSec / 3600}h ago"
        else -> "${diffSec / 86400}d ago"
    }
}
