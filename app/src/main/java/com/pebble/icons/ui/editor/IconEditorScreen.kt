package com.pebble.icons.ui.editor

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pebble.icons.MainUiState
import com.pebble.icons.data.IconStyle
import com.pebble.icons.data.InstalledAppInfo
import com.pebble.icons.data.LayerEntity
import com.pebble.icons.render.BuiltInGlyphs
import com.pebble.icons.render.BuiltInPresets
import com.pebble.icons.render.IconRenderer
import com.pebble.icons.render.StylePreset
import com.pebble.icons.ui.components.FullPillShape
import com.pebble.icons.ui.components.MediumCardShape
import com.pebble.icons.ui.components.PebbleCard
import com.pebble.icons.ui.components.PillButton
import com.pebble.icons.ui.components.PillChip
import com.pebble.icons.ui.components.PillIconButton
import com.pebble.icons.ui.components.PillSearchBar
import com.pebble.icons.ui.components.PillSlider
import com.pebble.icons.ui.components.SoftCardShape
import com.pebble.icons.ui.components.pebbleShadow
import com.pebble.icons.ui.theme.MonoSmStyle
import com.pebble.icons.ui.theme.PebbleSpacing
import com.pebble.icons.ui.theme.PebbleTheme

private enum class EditorTab(val label: String) {
    SOURCE("Source"),
    BACKDROP("Backdrop"),
    GLYPH("Glyph"),
    LAYERS("Layers"),
    EFFECTS("Effects"),
}

@Composable
fun IconEditorScreen(
    uiState: MainUiState,
    savedSwatches: List<Long>,
    resolveSourceBitmap: (IconStyle, Int) -> android.graphics.Bitmap?,
    onBack: () -> Unit,
    onSelectApp: (InstalledAppInfo) -> Unit,
    onUpdateStyle: (Boolean, (IconStyle) -> IconStyle) -> Unit,
    onPushUndo: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onUpdateLayers: (List<LayerEntity>) -> Unit,
    onApplyPreset: (StylePreset) -> Unit,
    onImportImage: () -> Unit,
    onAddSwatch: (Long) -> Unit,
    onCopyStyle: () -> Unit,
    onPasteStyle: () -> Unit,
    onSave: () -> Unit,
    onSaveAndNew: () -> Unit,
    onCreateCustomNew: () -> Unit,
    onBatchApply: (Set<String>) -> Unit,
    mascotEnabled: Boolean = true,
) {
    val style = uiState.editorStyle
    if (style == null) {
        AppPickerView(
            apps = uiState.installedApps,
            mascotEnabled = mascotEnabled,
            onBack = onBack,
            onPickApp = onSelectApp,
            onCreateCustomNew = onCreateCustomNew,
        )
        return
    }

    // Ensure Android system Back inside the editor cleanly closes this icon session.
    androidx.activity.compose.BackHandler(onBack = onBack)

    val colors = PebbleTheme.colors
    val context = LocalContext.current
    val sessionKey = uiState.editorSessionId
    var activeTab by remember(sessionKey) { mutableStateOf(EditorTab.BACKDROP) }
    var compareMode by remember(sessionKey) { mutableStateOf(false) }
    var homeMockMode by remember(sessionKey) { mutableStateOf(false) }
    var adaptivePreviewMode by remember(sessionKey) { mutableStateOf(false) }
    var previewSizePx by remember(sessionKey) { mutableFloatStateOf(128f) }
    var eyedropperArmed by remember(sessionKey) { mutableStateOf(false) }
    var showBatchDialog by remember(sessionKey) { mutableStateOf(false) }
    var showAppPickerDialog by remember(sessionKey) { mutableStateOf(false) }

    val sourceBitmap = remember(style.packageName, style.sourceType, style.sourcePackId, style.sourceDrawableName, style.sourceImagePath) {
        resolveSourceBitmap(style, 256)
    }

    val renderedBitmap = remember(style, uiState.editorLayers, sourceBitmap) {
        IconRenderer.render(style, uiState.editorLayers, sourceBitmap, sizePx = 256)
    }
    val monoBitmap = remember(style, uiState.editorLayers, sourceBitmap, adaptivePreviewMode) {
        if (adaptivePreviewMode) IconRenderer.render(style, uiState.editorLayers, sourceBitmap, 128, monochromeOnly = true) else null
    }
    val bgOnlyBitmap = remember(style, uiState.editorLayers, sourceBitmap, adaptivePreviewMode) {
        if (adaptivePreviewMode) IconRenderer.render(style, uiState.editorLayers, sourceBitmap, 128, backgroundOnly = true) else null
    }
    val fgOnlyBitmap = remember(style, uiState.editorLayers, sourceBitmap, adaptivePreviewMode) {
        if (adaptivePreviewMode) IconRenderer.render(style, uiState.editorLayers, sourceBitmap, 128, foregroundOnly = true) else null
    }

    val contrastRatio = remember(style.backdropColorsCsv, style.glyphTintHex, style.glyphTintEnabled) {
        val bg = IconRenderer.parseColorsCsv(style.backdropColorsCsv).first()
        val fg = if (style.glyphTintEnabled) style.glyphTintHex.toInt() else AndroidColor.WHITE
        IconRenderer.computeContrastRatio(fg, bg)
    }

    // Material You palette on Android 12+
    val wallpaperPalette = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val dyn = dynamicLightColorScheme(context)
            listOf(dyn.primary, dyn.secondary, dyn.tertiary, dyn.primaryContainer).map { it.toArgb() }
        } else {
            listOf(0xFF004AC6.toInt(), 0xFFFEA619.toInt(), 0xFFC8297D.toInt(), 0xFF2E3039.toInt())
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 92.dp,
                bottom = 128.dp,
                start = PebbleSpacing.PageMargin,
                end = PebbleSpacing.PageMargin,
            ),
            verticalArrangement = Arrangement.spacedBy(PebbleSpacing.GutterLg),
        ) {
            // Live Icon Canvas Preview Card
            item {
                PebbleCard(shape = SoftCardShape, elevation = 14.dp, contentPadding = PaddingValues(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = FullPillShape,
                            color = colors.surfaceContainerLow,
                            modifier = Modifier.clickable { adaptivePreviewMode = !adaptivePreviewMode },
                        ) {
                            Text(
                                text = "${previewSizePx.toInt()} px · ${if (adaptivePreviewMode) "Adaptive" else "Preview"}",
                                style = MonoSmStyle,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = FullPillShape,
                                color = if (compareMode) colors.primary else colors.surfaceContainerLow,
                                modifier = Modifier
                                    .clip(FullPillShape)
                                    .clickable { compareMode = !compareMode; if (compareMode) homeMockMode = false },
                            ) {
                                Text(
                                    text = "Compare",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (compareMode) colors.onPrimary else colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                            Surface(
                                shape = FullPillShape,
                                color = if (homeMockMode) colors.primary else colors.surfaceContainerLow,
                                modifier = Modifier
                                    .clip(FullPillShape)
                                    .clickable { homeMockMode = !homeMockMode; if (homeMockMode) compareMode = false },
                            ) {
                                Text(
                                    text = "Home Mock",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (homeMockMode) colors.onPrimary else colors.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            compareMode -> {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        if (sourceBitmap != null) {
                                            Image(
                                                bitmap = sourceBitmap.asImageBitmap(),
                                                contentDescription = "Original icon",
                                                modifier = Modifier.size(104.dp),
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text("Original", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Image(
                                            bitmap = renderedBitmap.asImageBitmap(),
                                            contentDescription = "Edited icon",
                                            modifier = Modifier.size(104.dp),
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text("Edited", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                                    }
                                }
                            }
                            homeMockMode -> {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = colors.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                        ) {
                                            uiState.installedApps.take(4).forEachIndexed { idx, appInfo ->
                                                val isEdited = appInfo.packageName == style.packageName || idx == 0
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    val bmp = if (isEdited && idx == 0) renderedBitmap else resolveSourceBitmap(
                                                        IconStyle(packageName = appInfo.packageName, appLabel = appInfo.label),
                                                        96,
                                                    )
                                                    if (bmp != null) {
                                                        Image(
                                                            bitmap = bmp.asImageBitmap(),
                                                            contentDescription = appInfo.label,
                                                            modifier = Modifier.size(50.dp),
                                                        )
                                                    }
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        text = if (isEdited && idx == 0) style.appLabel else appInfo.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.width(62.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            "Mock Home Screen Dock",
                                            style = MonoSmStyle,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            else -> {
                                val visualSize = (72f + (previewSizePx - 48f) / 464f * 92f).dp
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Image(
                                        bitmap = renderedBitmap.asImageBitmap(),
                                        contentDescription = "Live preview of ${style.appLabel}",
                                        modifier = Modifier
                                            .size(visualSize)
                                            .pointerInput(eyedropperArmed, renderedBitmap) {
                                                if (eyedropperArmed) {
                                                    detectTapGestures { offset ->
                                                        val px = (offset.x / size.width * renderedBitmap.width)
                                                            .toInt().coerceIn(0, renderedBitmap.width - 1)
                                                        val py = (offset.y / size.height * renderedBitmap.height)
                                                            .toInt().coerceIn(0, renderedBitmap.height - 1)
                                                        val picked = renderedBitmap.getPixel(px, py)
                                                        if (AndroidColor.alpha(picked) > 40) {
                                                            onAddSwatch(picked.toLong() and 0xFFFFFFFFL)
                                                            onUpdateStyle(true) { s ->
                                                                s.copy(backdropColorsCsv = IconRenderer.toHexString(picked) + "," + IconRenderer.parseColorsCsv(s.backdropColorsCsv).drop(1).joinToString(",") { IconRenderer.toHexString(it) }.ifEmpty { "#FFC8297D" })
                                                            }
                                                        }
                                                        eyedropperArmed = false
                                                    }
                                                }
                                            },
                                        contentScale = ContentScale.Fit,
                                    )
                                    if (eyedropperArmed) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "Tap any spot on the preview to sample color",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.primary,
                                        )
                                    }
                                    if (adaptivePreviewMode && bgOnlyBitmap != null && fgOnlyBitmap != null && monoBitmap != null) {
                                        Spacer(Modifier.height(14.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                            AdaptiveLayerMini("BG", bgOnlyBitmap)
                                            AdaptiveLayerMini("FG", fgOnlyBitmap)
                                            AdaptiveLayerMini("Mono", monoBitmap)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Size & Contrast Check Strip
                    Surface(
                        shape = FullPillShape,
                        color = colors.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Preview: 48–512 px",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                            )
                            Text(
                                text = IconRenderer.contrastBadge(contrastRatio),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (contrastRatio >= 4.5f) colors.success else colors.secondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    PillSlider(
                        label = "Preview Size",
                        valueText = "${previewSizePx.toInt()} px",
                        value = previewSizePx,
                        onValueChange = { previewSizePx = it },
                        valueRange = 48f..512f,
                    )
                }
            }

            // Style Presets Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BuiltInPresets.forEach { preset ->
                        PillChip(
                            text = preset.name,
                            selected = style.presetName == preset.name,
                            onClick = { onApplyPreset(preset) },
                        )
                    }
                }
            }

            // Studio Tool Tabs Pill
            item {
                Surface(
                    shape = FullPillShape,
                    color = colors.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pebbleShadow(8.dp, FullPillShape),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        EditorTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            Surface(
                                shape = FullPillShape,
                                color = if (selected) colors.primary else Color.Transparent,
                                modifier = Modifier
                                    .clip(FullPillShape)
                                    .clickable { activeTab = tab },
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Floating Controls Sheet (content depends on active tab)
            item {
                PebbleCard(shape = SoftCardShape, elevation = 12.dp, contentPadding = PaddingValues(20.dp)) {
                    when (activeTab) {
                        EditorTab.SOURCE -> SourceControls(
                            style = style,
                            uiState = uiState,
                            onChangeApp = { showAppPickerDialog = true },
                            onImportImage = onImportImage,
                            onUpdateStyle = onUpdateStyle,
                        )
                        EditorTab.BACKDROP -> BackdropControls(
                            style = style,
                            wallpaperPalette = wallpaperPalette,
                            savedSwatches = savedSwatches,
                            eyedropperArmed = eyedropperArmed,
                            onToggleEyedropper = { eyedropperArmed = !eyedropperArmed },
                            onAddSwatch = onAddSwatch,
                            onUpdateStyle = onUpdateStyle,
                            onPushUndo = onPushUndo,
                        )
                        EditorTab.GLYPH -> GlyphControls(
                            style = style,
                            savedSwatches = savedSwatches,
                            onUpdateStyle = onUpdateStyle,
                            onPushUndo = onPushUndo,
                        )
                        EditorTab.LAYERS -> LayersControls(
                            layers = uiState.editorLayers,
                            onUpdateLayers = onUpdateLayers,
                        )
                        EditorTab.EFFECTS -> EffectsControls(
                            style = style,
                            onUpdateStyle = onUpdateStyle,
                            onPushUndo = onPushUndo,
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    // Batch Style Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PillButton(
                            text = if (uiState.copiedStyle != null) "Paste Style" else "Copy Style",
                            onClick = { if (uiState.copiedStyle != null) onPasteStyle() else onCopyStyle() },
                            containerColor = colors.surfaceContainerLow,
                            contentColor = colors.onSurface,
                            elevation = 0.dp,
                            modifier = Modifier.weight(1f),
                        )
                        PillButton(
                            text = "Batch Apply",
                            onClick = { showBatchDialog = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        text = "Save & Create Another",
                        onClick = onSaveAndNew,
                        containerColor = colors.surfaceContainer,
                        contentColor = colors.primary,
                        elevation = 0.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Contextual Top Pill Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = PebbleSpacing.PageMargin, vertical = 12.dp)
                .align(Alignment.TopCenter),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .pebbleShadow(14.dp, FullPillShape),
                shape = FullPillShape,
                color = colors.surfaceContainerLowest.copy(alpha = 0.94f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showAppPickerDialog = true },
                    ) {
                        PillIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack,
                            size = 38.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = style.appLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = style.packageName,
                                style = MonoSmStyle,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PillIconButton(
                            icon = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Undo",
                            enabled = uiState.undoStack.isNotEmpty(),
                            onClick = onUndo,
                            size = 34.dp,
                        )
                        PillIconButton(
                            icon = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = "Redo",
                            enabled = uiState.redoStack.isNotEmpty(),
                            onClick = onRedo,
                            size = 34.dp,
                        )
                        PillButton(
                            text = "Save",
                            onClick = onSave,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            elevation = 6.dp,
                        )
                    }
                }
            }
        }
    }

    if (showBatchDialog) {
        BatchApplyDialog(
            apps = uiState.installedApps,
            onDismiss = { showBatchDialog = false },
            onApply = { selected ->
                showBatchDialog = false
                onBatchApply(selected)
            },
        )
    }

    if (showAppPickerDialog) {
        AlertDialog(
            onDismissRequest = { showAppPickerDialog = false },
            title = { Text("Choose App to Edit") },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(uiState.installedApps, key = { it.packageName }) { appInfo ->
                        Surface(
                            shape = FullPillShape,
                            color = colors.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(FullPillShape)
                                .clickable {
                                    showAppPickerDialog = false
                                    onSelectApp(appInfo)
                                },
                        ) {
                            Text(
                                text = appInfo.label,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppPickerDialog = false }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun AdaptiveLayerMini(label: String, bmp: android.graphics.Bitmap) {
    val colors = PebbleTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.surfaceContainerLow,
            modifier = Modifier.size(52.dp),
        ) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = label,
                modifier = Modifier.fillMaxSize().padding(4.dp),
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(label, style = MonoSmStyle, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun SourceControls(
    style: IconStyle,
    uiState: MainUiState,
    onChangeApp: () -> Unit,
    onImportImage: () -> Unit,
    onUpdateStyle: (Boolean, (IconStyle) -> IconStyle) -> Unit,
) {
    val colors = PebbleTheme.colors
    var emojiText by remember(style.sourceEmojiText) { mutableStateOf(style.sourceEmojiText ?: "✨") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Icon Source", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PillChip("Original", style.sourceType == "ORIGINAL", { onUpdateStyle(true) { it.copy(sourceType = "ORIGINAL") } })
            PillChip("Glyph", style.sourceType == "GLYPH", { onUpdateStyle(true) { it.copy(sourceType = "GLYPH", sourceGlyphKey = it.sourceGlyphKey ?: "spark") } })
            PillChip("Emoji/Text", style.sourceType == "EMOJI", { onUpdateStyle(true) { it.copy(sourceType = "EMOJI", sourceEmojiText = emojiText) } })
            PillChip("Gallery PNG", style.sourceType == "IMAGE", onImportImage, icon = Icons.Rounded.Image)
        }

        PillButton(
            text = "Switch App (${style.appLabel})",
            onClick = onChangeApp,
            containerColor = colors.surfaceContainerLow,
            contentColor = colors.onSurface,
            elevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        )

        if (style.sourceType == "GLYPH") {
            Text("Built-in Glyph Library", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BuiltInGlyphs.forEach { g ->
                    val selected = style.sourceGlyphKey == g.key
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) colors.primary else colors.surfaceContainerLow,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onUpdateStyle(true) { it.copy(sourceGlyphKey = g.key) } },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(g.symbol, style = MaterialTheme.typography.titleMedium, color = if (selected) colors.onPrimary else colors.onSurface)
                        }
                    }
                }
            }
        }

        if (style.sourceType == "EMOJI") {
            OutlinedTextField(
                value = emojiText,
                onValueChange = { v ->
                    emojiText = v.take(3)
                    onUpdateStyle(true) { it.copy(sourceEmojiText = emojiText) }
                },
                label = { Text("Emoji or short text") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (uiState.loadedPacks.isNotEmpty()) {
            Text("Matched Pack Icons", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                uiState.loadedPacks.forEach { pack ->
                    val match = pack.matches[style.packageName]
                    if (match != null) {
                        PillChip(
                            text = pack.entity.name,
                            selected = style.sourceType == "PACK" && style.sourcePackId == pack.entity.packId,
                            onClick = {
                                onUpdateStyle(true) {
                                    it.copy(
                                        sourceType = "PACK",
                                        sourcePackId = pack.entity.packId,
                                        sourceDrawableName = match.drawableName,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackdropControls(
    style: IconStyle,
    wallpaperPalette: List<Int>,
    savedSwatches: List<Long>,
    eyedropperArmed: Boolean,
    onToggleEyedropper: () -> Unit,
    onAddSwatch: (Long) -> Unit,
    onUpdateStyle: (Boolean, (IconStyle) -> IconStyle) -> Unit,
    onPushUndo: () -> Unit,
) {
    val colors = PebbleTheme.colors
    val currentColors = remember(style.backdropColorsCsv) { IconRenderer.parseColorsCsv(style.backdropColorsCsv) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Icon Shape", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("PEBBLE" to "Pebble", "ROUNDED" to "Rounded", "CIRCLE" to "Circle", "TEARDROP" to "Teardrop", "ORIGINAL" to "Original")
                .forEach { (key, label) ->
                    PillChip(label, style.shapeType == key, { onUpdateStyle(true) { it.copy(shapeType = key) } })
                }
        }
        Text("Fill Type", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("SOLID" to "Solid", "GRADIENT" to "Gradient", "MESH" to "Mesh", "GLASS" to "Glass", "TRANSPARENT" to "None")
                .forEach { (key, label) ->
                    PillChip(label, style.backdropType == key, { onUpdateStyle(true) { it.copy(backdropType = key) } })
                }
        }

        if (style.backdropType == "GRADIENT") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("LINEAR" to "Linear", "RADIAL" to "Radial", "SWEEP" to "Sweep").forEach { (key, label) ->
                    PillChip(label, style.gradientStyle == key, { onUpdateStyle(true) { it.copy(gradientStyle = key) } })
                }
            }
            PillSlider(
                label = "Gradient Angle",
                valueText = "${style.gradientAngleDeg.toInt()}°",
                value = style.gradientAngleDeg,
                onValueChange = { a -> onUpdateStyle(false) { it.copy(gradientAngleDeg = a) } },
                onValueChangeFinished = onPushUndo,
                valueRange = 0f..360f,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Wallpaper Palette", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Text("Material You", style = MonoSmStyle, color = colors.onSurfaceVariant)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            wallpaperPalette.forEach { argb ->
                val isPrimary = currentColors.firstOrNull() == argb
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .then(if (isPrimary) Modifier.border(3.dp, colors.primary, CircleShape) else Modifier)
                        .clickable {
                            val hex = IconRenderer.toHexString(argb)
                            val rest = currentColors.drop(1).map { IconRenderer.toHexString(it) }
                            val updated = (listOf(hex) + rest).take(4).joinToString(",")
                            onUpdateStyle(true) { it.copy(backdropColorsCsv = updated) }
                        },
                )
            }
            PillIconButton(
                icon = Icons.Rounded.Colorize,
                contentDescription = "Eyedropper",
                onClick = onToggleEyedropper,
                containerColor = if (eyedropperArmed) colors.primary else colors.surfaceContainerLow,
                contentColor = if (eyedropperArmed) colors.onPrimary else colors.onSurface,
            )
        }

        Text("Saved Swatches (tap to append stop)", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            savedSwatches.forEach { argbLong ->
                val argb = argbLong.toInt()
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .clickable {
                            val hex = IconRenderer.toHexString(argb)
                            val updated = if (style.backdropType == "SOLID") {
                                hex
                            } else {
                                (currentColors.takeLast(1).map { IconRenderer.toHexString(it) } + hex).distinct().take(4).joinToString(",")
                            }
                            onUpdateStyle(true) { it.copy(backdropColorsCsv = updated) }
                        },
                )
            }
            PillButton(
                text = "+ Save",
                onClick = { onAddSwatch(currentColors.first().toLong() and 0xFFFFFFFFL) },
                containerColor = colors.surfaceContainer,
                contentColor = colors.onSurface,
                elevation = 0.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            )
        }

        PillSlider(
            label = "Inner Glow",
            valueText = "${(style.innerGlow * 100).toInt()}%",
            value = style.innerGlow,
            onValueChange = { v -> onUpdateStyle(false) { it.copy(innerGlow = v) } },
            onValueChangeFinished = onPushUndo,
        )
        PillSlider(
            label = "Glass Blur",
            valueText = "${style.glassBlur.toInt()} dp",
            value = style.glassBlur,
            onValueChange = { v -> onUpdateStyle(false) { it.copy(glassBlur = v) } },
            onValueChangeFinished = onPushUndo,
            valueRange = 0f..32f,
            activeColor = colors.tertiaryContainer,
        )
    }
}

@Composable
private fun GlyphControls(
    style: IconStyle,
    savedSwatches: List<Long>,
    onUpdateStyle: (Boolean, (IconStyle) -> IconStyle) -> Unit,
    onPushUndo: () -> Unit,
) {
    val colors = PebbleTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Enable Glyph Tint", style = MaterialTheme.typography.labelLarge)
            Switch(
                checked = style.glyphTintEnabled,
                onCheckedChange = { enabled -> onUpdateStyle(true) { it.copy(glyphTintEnabled = enabled) } },
            )
        }
        if (style.glyphTintEnabled) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (listOf(0xFFFFFFFFL, 0xFF191B23L) + savedSwatches).distinct().forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(hex.toInt()))
                            .border(
                                if (style.glyphTintHex == hex) 3.dp else 1.dp,
                                if (style.glyphTintHex == hex) colors.primary else colors.outlineVariant,
                                CircleShape,
                            )
                            .clickable { onUpdateStyle(true) { it.copy(glyphTintHex = hex) } },
                    )
                }
            }
        }
        PillSlider("Scale", "${(style.glyphScale * 100).toInt()}%", style.glyphScale, { v -> onUpdateStyle(false) { it.copy(glyphScale = v) } }, valueRange = 0.25f..1.25f, onValueChangeFinished = onPushUndo)
        PillSlider("Offset X", "${(style.glyphOffsetX * 100).toInt()}%", style.glyphOffsetX, { v -> onUpdateStyle(false) { it.copy(glyphOffsetX = v) } }, valueRange = -1f..1f, onValueChangeFinished = onPushUndo)
        PillSlider("Offset Y", "${(style.glyphOffsetY * 100).toInt()}%", style.glyphOffsetY, { v -> onUpdateStyle(false) { it.copy(glyphOffsetY = v) } }, valueRange = -1f..1f, onValueChangeFinished = onPushUndo)
        PillSlider("Rotation", "${style.glyphRotation.toInt()}°", style.glyphRotation, { v -> onUpdateStyle(false) { it.copy(glyphRotation = v) } }, valueRange = -180f..180f, onValueChangeFinished = onPushUndo)
        PillSlider("Opacity", "${(style.glyphOpacity * 100).toInt()}%", style.glyphOpacity, { v -> onUpdateStyle(false) { it.copy(glyphOpacity = v) } }, valueRange = 0.1f..1f, onValueChangeFinished = onPushUndo)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillChip("Flip H", style.glyphFlipX, { onUpdateStyle(true) { it.copy(glyphFlipX = !it.glyphFlipX) } })
            PillChip("Flip V", style.glyphFlipY, { onUpdateStyle(true) { it.copy(glyphFlipY = !it.glyphFlipY) } })
        }
    }
}

@Composable
private fun LayersControls(
    layers: List<LayerEntity>,
    onUpdateLayers: (List<LayerEntity>) -> Unit,
) {
    val colors = PebbleTheme.colors
    val blendModes = listOf("SRC_OVER", "MULTIPLY", "SCREEN", "OVERLAY", "DARKEN", "LIGHTEN")

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Layer Stack", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        layers.forEachIndexed { idx, layer ->
            Surface(
                shape = MediumCardShape,
                color = colors.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(layer.name, style = MaterialTheme.typography.titleMedium)
                            Text(layer.blendModeName, style = MonoSmStyle, color = colors.primary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            PillIconButton(
                                icon = if (layer.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = "Toggle visibility",
                                enabled = !layer.locked,
                                onClick = {
                                    onUpdateLayers(layers.toMutableList().also { it[idx] = layer.copy(visible = !layer.visible) })
                                },
                                size = 32.dp,
                            )
                            PillIconButton(
                                icon = if (layer.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = "Toggle lock",
                                onClick = {
                                    onUpdateLayers(layers.toMutableList().also { it[idx] = layer.copy(locked = !layer.locked) })
                                },
                                size = 32.dp,
                            )
                            PillIconButton(
                                icon = Icons.Rounded.ArrowUpward,
                                contentDescription = "Move layer up",
                                enabled = idx > 0 && !layer.locked,
                                onClick = {
                                    val copy = layers.toMutableList()
                                    val item = copy.removeAt(idx)
                                    copy.add(idx - 1, item)
                                    onUpdateLayers(copy)
                                },
                                size = 32.dp,
                            )
                            PillIconButton(
                                icon = Icons.Rounded.ArrowDownward,
                                contentDescription = "Move layer down",
                                enabled = idx < layers.lastIndex && !layer.locked,
                                onClick = {
                                    val copy = layers.toMutableList()
                                    val item = copy.removeAt(idx)
                                    copy.add(idx + 1, item)
                                    onUpdateLayers(copy)
                                },
                                size = 32.dp,
                            )
                        }
                    }
                    if (!layer.locked) {
                        PillSlider(
                            label = "Opacity",
                            valueText = "${(layer.opacity * 100).toInt()}%",
                            value = layer.opacity,
                            onValueChange = { v ->
                                onUpdateLayers(layers.toMutableList().also { it[idx] = layer.copy(opacity = v) })
                            },
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            blendModes.forEach { mode ->
                                PillChip(
                                    text = mode,
                                    selected = layer.blendModeName == mode,
                                    onClick = {
                                        onUpdateLayers(layers.toMutableList().also { it[idx] = layer.copy(blendModeName = mode) })
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EffectsControls(
    style: IconStyle,
    onUpdateStyle: (Boolean, (IconStyle) -> IconStyle) -> Unit,
    onPushUndo: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PillSlider("Drop Shadow", "${(style.dropShadow * 100).toInt()}%", style.dropShadow, { v -> onUpdateStyle(false) { it.copy(dropShadow = v) } }, onValueChangeFinished = onPushUndo)
        PillSlider("Inner Glow", "${(style.innerGlow * 100).toInt()}%", style.innerGlow, { v -> onUpdateStyle(false) { it.copy(innerGlow = v) } }, onValueChangeFinished = onPushUndo)
        PillSlider("Glass Blur", "${style.glassBlur.toInt()} dp", style.glassBlur, { v -> onUpdateStyle(false) { it.copy(glassBlur = v) } }, valueRange = 0f..32f, onValueChangeFinished = onPushUndo)
        PillSlider("Noise / Grain", "${(style.noiseGrain * 100).toInt()}%", style.noiseGrain, { v -> onUpdateStyle(false) { it.copy(noiseGrain = v) } }, onValueChangeFinished = onPushUndo)
        PillSlider("Outline Ring", "${(style.outlineWidth * 100).toInt()}%", style.outlineWidth, { v -> onUpdateStyle(false) { it.copy(outlineWidth = v) } }, valueRange = 0f..0.4f, onValueChangeFinished = onPushUndo)
        PillSlider("Duotone Desaturate", "${(style.duotoneAmount * 100).toInt()}%", style.duotoneAmount, { v -> onUpdateStyle(false) { it.copy(duotoneAmount = v) } }, onValueChangeFinished = onPushUndo)
        PillSlider("3D Bevel Highlight", "${(style.bevelHighlight * 100).toInt()}%", style.bevelHighlight, { v -> onUpdateStyle(false) { it.copy(bevelHighlight = v) } }, onValueChangeFinished = onPushUndo)
    }
}

@Composable
private fun AppPickerView(
    apps: List<InstalledAppInfo>,
    mascotEnabled: Boolean,
    onBack: () -> Unit,
    onPickApp: (InstalledAppInfo) -> Unit,
    onCreateCustomNew: () -> Unit,
) {
    val colors = PebbleTheme.colors
    var search by remember { mutableStateOf("") }
    val filtered = remember(apps, search) {
        apps.filter {
            search.isBlank() || it.label.contains(search, ignoreCase = true) || it.packageName.contains(search, ignoreCase = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 16.dp, start = PebbleSpacing.PageMargin, end = PebbleSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PebbleCard(shape = SoftCardShape, elevation = 10.dp, contentPadding = PaddingValues(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    com.pebble.icons.ui.components.MuseMascot(
                        state = com.pebble.icons.ui.components.MuseState.WAVE,
                        size = 58.dp,
                        enabled = mascotEnabled,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Create or Edit Icon", style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                        Text("Pick any app below or create a fresh custom icon.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(10.dp))
                PillButton(
                    text = "Create Blank Custom Icon",
                    onClick = onCreateCustomNew,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            PillSearchBar(
                query = search,
                onQueryChange = { search = it },
                placeholder = "Search installed apps…",
            )
            LazyColumn(
                contentPadding = PaddingValues(bottom = 128.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.packageName }) { appInfo ->
                    PebbleCard(
                        shape = FullPillShape,
                        elevation = 6.dp,
                        onClick = { onPickApp(appInfo) },
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(appInfo.label, style = MaterialTheme.typography.titleMedium, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(appInfo.packageName, style = MonoSmStyle, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            PillButton(
                                text = "Edit",
                                onClick = { onPickApp(appInfo) },
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary,
                                elevation = 0.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchApplyDialog(
    apps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onApply: (Set<String>) -> Unit,
) {
    val colors = PebbleTheme.colors
    var selected by remember { mutableStateOf(setOf<String>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceContainerLowest,
        titleContentColor = colors.onSurface,
        textContentColor = colors.onSurface,
        title = { Text("Batch Apply Style (${selected.size})") },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { selected = apps.take(20).map { it.packageName }.toSet() }) {
                        Text("First 20")
                    }
                    TextButton(onClick = { selected = emptySet() }) {
                        Text("Clear")
                    }
                }
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    items(apps, key = { it.packageName }) { appInfo ->
                        val checked = appInfo.packageName in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (checked) selected - appInfo.packageName else selected + appInfo.packageName
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selected = if (it) selected + appInfo.packageName else selected - appInfo.packageName
                                },
                            )
                            Text(appInfo.label, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = selected.isNotEmpty(), onClick = { onApply(selected) }) {
                Text("Apply to ${selected.size}")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
