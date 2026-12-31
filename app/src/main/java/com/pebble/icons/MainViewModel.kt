package com.pebble.icons

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pebble.icons.data.AppliedState
import com.pebble.icons.data.IconStyle
import com.pebble.icons.data.InstalledAppInfo
import com.pebble.icons.data.LayerEntity
import com.pebble.icons.data.PackEntity
import com.pebble.icons.data.UserSettings
import com.pebble.icons.export.ApkExportResult
import com.pebble.icons.export.DetectedLauncher
import com.pebble.icons.export.RealApkPackBuilder
import com.pebble.icons.iconpack.IconMatchResult
import com.pebble.icons.iconpack.IconMatcher
import com.pebble.icons.iconpack.LoadedPackData
import com.pebble.icons.render.BuiltInPresets
import com.pebble.icons.render.IconRenderer
import com.pebble.icons.render.StylePreset
import com.pebble.icons.ui.components.MuseState
import com.pebble.icons.ui.components.MuseTips
import com.pebble.icons.ui.theme.AccentTint
import com.pebble.icons.ui.theme.ThemeMode
import com.pebble.icons.ui.wallpapers.WallpaperItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class AutoThemeProgress(
    val running: Boolean = false,
    val current: Int = 0,
    val total: Int = 0,
    val currentAppLabel: String = "",
)

data class EditorSnapshot(
    val style: IconStyle,
    val layers: List<LayerEntity>,
)

data class ApkExportState(
    val running: Boolean = false,
    val progress: Float = 0f,
    val status: String = "",
    val error: String? = null,
    val lastResult: ApkExportResult? = null,
)

data class MainUiState(
    val bootVisible: Boolean = true,
    val bootProgress: Float = 0.1f,
    val bootStatus: String = "Waking MUSE…",
    val isExiting: Boolean = false,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val packs: List<PackEntity> = emptyList(),
    val loadedPacks: List<LoadedPackData> = emptyList(),
    val unmatchedApps: List<InstalledAppInfo> = emptyList(),
    val launchers: List<DetectedLauncher> = emptyList(),
    val pebbState: MuseState = MuseState.IDLE,
    val tipIndex: Int = 0,
    val tipBanner: String? = null,
    val toastMessage: String? = null,
    val autoThemeProgress: AutoThemeProgress = AutoThemeProgress(),
    val apkExportState: ApkExportState = ApkExportState(),
    val selectedPackId: String? = null,
    val lastExportUri: Uri? = null,
    // Editor live state with unique session id so consecutive creates/edits NEVER stick
    val editorSessionId: Int = 0,
    val editingApp: InstalledAppInfo? = null,
    val editorStyle: IconStyle? = null,
    val editorLayers: List<LayerEntity> = emptyList(),
    val undoStack: List<EditorSnapshot> = emptyList(),
    val redoStack: List<EditorSnapshot> = emptyList(),
    val copiedStyle: IconStyle? = null,
    val isScanning: Boolean = false,
    val customWallpapers: List<WallpaperItem> = emptyList(),
    val storageUsageMb: Float = 0f,
    val checkingUpdate: Boolean = false,
    val updateStatusMessage: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PebbleApplication
    private val container = app.container
    private val db = container.database
    private val prefs = container.preferences
    val appScanner = container.appScanner
    val packEngine = container.packEngine
    val exportManager = container.exportManager
    val apkBuilder = RealApkPackBuilder(app)

    val userSettings: StateFlow<UserSettings> = prefs.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val customStyles: StateFlow<List<IconStyle>> = db.iconStyleDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val appliedState: StateFlow<AppliedState?> = db.appliedStateDao().observe()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var autoThemeJob: Job? = null
    private var sleepJob: Job? = null
    private var moodResetJob: Job? = null
    private var bootCompleted = false

    init {
        startBootLoad()
        resetInactivityTimer()
    }

    private fun startBootLoad() {
        viewModelScope.launch {
            val settings = prefs.getSnapshot()
            if (!settings.bootAnimationEnabled) {
                _uiState.update { it.copy(bootVisible = false) }
            }
            val startTime = System.currentTimeMillis()
            _uiState.update { it.copy(bootProgress = 0.25f, bootStatus = "Opening recipe database…") }
            val existingPacks = withContext(Dispatchers.IO) { db.packDao().getAll() }

            _uiState.update { it.copy(bootProgress = 0.50f, bootStatus = "Scanning installed apps…") }
            val apps = appScanner.scanLaunchableApps()

            _uiState.update { it.copy(bootProgress = 0.76f, bootStatus = "Reading icon packs & wallpapers…") }
            val loaded = packEngine.scanAllPacks(apps, existingPacks, settings.packPriorityOrder)
            persistScannedPacks(loaded)
            val launchers = withContext(Dispatchers.IO) { exportManager.detectLaunchers() }
            val unmatched = computeUnmatched(apps, loaded, db.iconStyleDao().getAll())
            val customWps = loadCustomWallpapers()
            val storageMb = computeStorageUsageMb()

            _uiState.update {
                it.copy(
                    bootProgress = 1f,
                    bootStatus = "Ready! ${apps.size} apps · ${loaded.size} packs",
                    installedApps = apps,
                    packs = loaded.map { p -> p.entity },
                    loadedPacks = loaded,
                    unmatchedApps = unmatched,
                    launchers = launchers,
                    customWallpapers = customWps,
                    storageUsageMb = storageMb,
                )
            }
            val elapsed = System.currentTimeMillis() - startTime
            if (settings.bootAnimationEnabled && _uiState.value.bootVisible && elapsed < 1700L) {
                delay((1700L - elapsed).coerceAtMost(950L))
            }
            bootCompleted = true
            _uiState.update { it.copy(bootVisible = false) }
        }
    }

    fun skipBoot() {
        _uiState.update { it.copy(bootVisible = false) }
    }

    fun onWarmResume() {
        if (bootCompleted) {
            _uiState.update { it.copy(bootVisible = false) }
        }
        resetInactivityTimer()
    }

    fun resetInactivityTimer() {
        sleepJob?.cancel()
        if (_uiState.value.pebbState == MuseState.SLEEP) {
            _uiState.update { it.copy(pebbState = MuseState.IDLE) }
        }
        sleepJob = viewModelScope.launch {
            delay(30_000L)
            if (_uiState.value.pebbState == MuseState.IDLE) {
                _uiState.update { it.copy(pebbState = MuseState.SLEEP) }
            }
        }
    }

    fun onPebbTap() {
        resetInactivityTimer()
        val nextIdx = (_uiState.value.tipIndex + 1) % MuseTips.size
        _uiState.update {
            it.copy(
                tipIndex = nextIdx,
                tipBanner = MuseTips[nextIdx],
                pebbState = MuseState.HAPPY,
            )
        }
        scheduleMoodReset()
    }

    fun dismissTip() = _uiState.update { it.copy(tipBanner = null) }
    fun dismissToast() = _uiState.update { it.copy(toastMessage = null) }

    private fun flashMood(state: MuseState, message: String? = null) {
        _uiState.update { it.copy(pebbState = state, toastMessage = message ?: it.toastMessage) }
        scheduleMoodReset()
    }

    private fun scheduleMoodReset() {
        moodResetJob?.cancel()
        moodResetJob = viewModelScope.launch {
            delay(2300L)
            _uiState.update {
                if (it.pebbState in setOf(MuseState.CHEER, MuseState.HAPPY, MuseState.CREATE, MuseState.SAD, MuseState.WAVE)) {
                    it.copy(pebbState = MuseState.IDLE)
                } else it
            }
        }
    }

    fun triggerExit(onFinished: () -> Unit) {
        if (_uiState.value.isExiting) return
        _uiState.update { it.copy(isExiting = true, pebbState = MuseState.BYE) }
        viewModelScope.launch {
            val style = _uiState.value.editorStyle
            if (style != null) {
                saveEditorIconInternal(style, _uiState.value.editorLayers)
            }
            delay(if (userSettings.value.bootAnimationEnabled) 680L else 160L)
            onFinished()
        }
    }

    fun refreshAll() {
        if (_uiState.value.isScanning) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val settings = prefs.getSnapshot()
            val apps = appScanner.scanLaunchableApps()
            val existingPacks = withContext(Dispatchers.IO) { db.packDao().getAll() }
            val loaded = packEngine.scanAllPacks(apps, existingPacks, settings.packPriorityOrder)
            persistScannedPacks(loaded)
            val launchers = withContext(Dispatchers.IO) { exportManager.detectLaunchers() }
            val unmatched = computeUnmatched(apps, loaded, db.iconStyleDao().getAll())
            _uiState.update {
                it.copy(
                    isScanning = false,
                    installedApps = apps,
                    packs = loaded.map { p -> p.entity },
                    loadedPacks = loaded,
                    unmatchedApps = unmatched,
                    launchers = launchers,
                    storageUsageMb = computeStorageUsageMb(),
                    toastMessage = "Scanned ${apps.size} apps and ${loaded.size} packs.",
                )
            }
        }
    }

    private suspend fun persistScannedPacks(loaded: List<LoadedPackData>) = withContext(Dispatchers.IO) {
        val installedIds = loaded.filter { !it.entity.isZipImport }.map { it.entity.packId }
        if (installedIds.isEmpty()) db.packDao().deleteAllInstalled()
        else db.packDao().pruneMissingInstalled(installedIds)
        db.packDao().upsertAll(loaded.map { it.entity })
    }

    private fun computeUnmatched(
        apps: List<InstalledAppInfo>,
        packs: List<LoadedPackData>,
        styles: List<IconStyle>,
    ): List<InstalledAppInfo> {
        val covered = HashSet<String>()
        styles.forEach { covered += it.packageName }
        packs.forEach { pack -> covered.addAll(pack.matches.keys) }
        return apps.filter { it.packageName !in covered }
    }

    private suspend fun computeStorageUsageMb(): Float = withContext(Dispatchers.IO) {
        val totalBytes = listOf("rendered_icons", "exported_apks", "imported_packs", "source_images", "wallpapers")
            .sumOf { dirName ->
                val d = File(app.filesDir, dirName)
                if (d.exists()) d.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
            }
        totalBytes / (1024f * 1024f)
    }

    // ---- PACKS ----
    fun selectPack(packId: String?) = _uiState.update { it.copy(selectedPackId = packId) }

    fun importZipPack(uri: Uri) {
        viewModelScope.launch {
            packEngine.importZipPack(uri, _uiState.value.installedApps).onSuccess { loaded ->
                withContext(Dispatchers.IO) { db.packDao().upsert(loaded.entity) }
                prefs.setPackPriorityOrder((userSettings.value.packPriorityOrder + loaded.entity.packId).distinct())
                refreshAll()
                flashMood(MuseState.CHEER, "Imported ${loaded.entity.name} (${loaded.entity.iconCount} icons)!")
            }.onFailure { err ->
                flashMood(MuseState.SAD, "Import failed: ${err.message ?: "invalid zip"}")
            }
        }
    }

    fun deletePack(pack: PackEntity) {
        if (!pack.isZipImport) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                packEngine.deleteZipPackFiles(pack)
                db.packDao().deleteById(pack.packId)
            }
            refreshAll()
            flashMood(MuseState.IDLE, "Removed ${pack.name}.")
        }
    }

    fun movePackPriority(packId: String, delta: Int) {
        viewModelScope.launch {
            val current = _uiState.value.packs.toMutableList()
            val idx = current.indexOfFirst { it.packId == packId }
            val target = idx + delta
            if (idx !in current.indices || target !in current.indices) return@launch
            val item = current.removeAt(idx)
            current.add(target, item)
            val reindexed = current.mapIndexed { i, p -> p.copy(priorityOrder = i) }
            val loadedMap = _uiState.value.loadedPacks.associateBy { it.entity.packId }
            _uiState.update {
                it.copy(
                    packs = reindexed,
                    loadedPacks = reindexed.mapNotNull { p -> loadedMap[p.packId]?.copy(entity = p) },
                )
            }
            withContext(Dispatchers.IO) {
                reindexed.forEach { db.packDao().updatePriority(it.packId, it.priorityOrder) }
            }
            prefs.setPackPriorityOrder(reindexed.map { it.packId })
        }
    }

    fun shareRequestList() {
        val text = IconMatcher.buildRequestListText(_uiState.value.unmatchedApps)
        exportManager.sharePlainText(text, "Share Icon Request List")
    }

    // ---- EDITOR (FIXED: clean session IDs, resets state when switching or creating consecutive icons!) ----
    fun clearEditor() {
        _uiState.update {
            it.copy(
                editingApp = null,
                editorStyle = null,
                editorLayers = emptyList(),
                undoStack = emptyList(),
                redoStack = emptyList(),
            )
        }
    }

    fun openEditorForApp(appInfo: InstalledAppInfo, packOverride: Pair<String, String>? = null) {
        viewModelScope.launch {
            val existing = withContext(Dispatchers.IO) { db.iconStyleDao().getByPackage(appInfo.packageName) }
            val defaultShape = userSettings.value.homeDefaultShape
            val baseStyle = existing ?: IconStyle(
                packageName = appInfo.packageName,
                activityName = appInfo.activityName,
                appLabel = appInfo.label,
                presetName = "Glass Glow",
                shapeType = defaultShape,
            )
            val style = if (packOverride != null) {
                baseStyle.copy(
                    sourceType = "PACK",
                    sourcePackId = packOverride.first,
                    sourceDrawableName = packOverride.second,
                )
            } else baseStyle
            val layers = withContext(Dispatchers.IO) {
                db.layerDao().getLayersForApp(appInfo.packageName)
                    .ifEmpty { IconRenderer.defaultLayers(appInfo.packageName) }
            }
            _uiState.update {
                it.copy(
                    editorSessionId = it.editorSessionId + 1,
                    editingApp = appInfo,
                    editorStyle = style,
                    editorLayers = layers,
                    undoStack = emptyList(),
                    redoStack = emptyList(),
                    pebbState = MuseState.CREATE,
                )
            }
            scheduleMoodReset()
        }
    }

    fun openEditorForStyle(style: IconStyle) {
        viewModelScope.launch {
            val layers = withContext(Dispatchers.IO) {
                db.layerDao().getLayersForApp(style.packageName)
                    .ifEmpty { IconRenderer.defaultLayers(style.packageName) }
            }
            val appInfo = _uiState.value.installedApps.firstOrNull { it.packageName == style.packageName }
                ?: InstalledAppInfo(style.packageName, style.activityName, style.appLabel)
            _uiState.update {
                it.copy(
                    editorSessionId = it.editorSessionId + 1,
                    editingApp = appInfo,
                    editorStyle = style,
                    editorLayers = layers,
                    undoStack = emptyList(),
                    redoStack = emptyList(),
                    pebbState = MuseState.CREATE,
                )
            }
            scheduleMoodReset()
        }
    }

    fun createNewCustomIcon(label: String = "New Icon") {
        val id = "custom.pebble.${UUID.randomUUID().toString().take(8)}"
        val appInfo = InstalledAppInfo(packageName = id, activityName = "$id.Main", label = label)
        val style = IconStyle(
            packageName = id,
            activityName = "$id.Main",
            appLabel = label,
            presetName = "Glass Glow",
            sourceType = "GLYPH",
            sourceGlyphKey = "spark",
            shapeType = userSettings.value.homeDefaultShape,
            category = "Custom",
        )
        _uiState.update {
            it.copy(
                editorSessionId = it.editorSessionId + 1,
                editingApp = appInfo,
                editorStyle = style,
                editorLayers = IconRenderer.defaultLayers(id),
                undoStack = emptyList(),
                redoStack = emptyList(),
                pebbState = MuseState.CREATE,
            )
        }
        scheduleMoodReset()
    }

    fun updateEditorStyle(pushUndo: Boolean = true, transform: (IconStyle) -> IconStyle) {
        _uiState.update { state ->
            val current = state.editorStyle ?: return@update state
            val updated = transform(current).copy(updatedAtMs = System.currentTimeMillis())
            if (updated == current) return@update state
            state.copy(
                editorStyle = updated,
                undoStack = if (pushUndo) (state.undoStack + EditorSnapshot(current, state.editorLayers)).takeLast(30) else state.undoStack,
                redoStack = if (pushUndo) emptyList() else state.redoStack,
            )
        }
    }

    fun pushUndoCheckpoint() {
        _uiState.update { state ->
            val current = state.editorStyle ?: return@update state
            state.copy(
                undoStack = (state.undoStack + EditorSnapshot(current, state.editorLayers)).takeLast(30),
                redoStack = emptyList(),
            )
        }
    }

    fun undoEdit() {
        _uiState.update { state ->
            val current = state.editorStyle ?: return@update state
            val prev = state.undoStack.lastOrNull() ?: return@update state
            state.copy(
                editorStyle = prev.style,
                editorLayers = prev.layers,
                undoStack = state.undoStack.dropLast(1),
                redoStack = (state.redoStack + EditorSnapshot(current, state.editorLayers)).takeLast(30),
            )
        }
    }

    fun redoEdit() {
        _uiState.update { state ->
            val current = state.editorStyle ?: return@update state
            val next = state.redoStack.lastOrNull() ?: return@update state
            state.copy(
                editorStyle = next.style,
                editorLayers = next.layers,
                redoStack = state.redoStack.dropLast(1),
                undoStack = (state.undoStack + EditorSnapshot(current, state.editorLayers)).takeLast(30),
            )
        }
    }

    fun updateLayers(newLayers: List<LayerEntity>) {
        _uiState.update { state ->
            val current = state.editorStyle ?: return@update state
            state.copy(
                editorLayers = newLayers.mapIndexed { i, l -> l.copy(sortOrder = i) },
                undoStack = (state.undoStack + EditorSnapshot(current, state.editorLayers)).takeLast(30),
                redoStack = emptyList(),
            )
        }
    }

    fun applyPresetToEditor(preset: StylePreset) {
        updateEditorStyle { s ->
            s.copy(
                presetName = preset.name,
                backdropType = preset.backdropType,
                gradientStyle = preset.gradientStyle,
                gradientAngleDeg = preset.gradientAngleDeg,
                backdropColorsCsv = preset.colorsCsv,
                glyphTintEnabled = preset.glyphTintEnabled,
                glyphTintHex = preset.glyphTintHex,
                dropShadow = preset.dropShadow,
                innerGlow = preset.innerGlow,
                glassBlur = preset.glassBlur,
                noiseGrain = preset.noiseGrain,
                outlineWidth = preset.outlineWidth,
                duotoneAmount = preset.duotoneAmount,
                bevelHighlight = preset.bevelHighlight,
            )
        }
    }

    fun importSourceImageForEditor(uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(app.filesDir, "source_images").apply { mkdirs() }
                    val file = File(dir, "img_${System.currentTimeMillis()}.png")
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        val bmp = BitmapFactory.decodeStream(input) ?: error("Unsupported image")
                        val scaled = if (bmp.width > 512 || bmp.height > 512) Bitmap.createScaledBitmap(bmp, 512, 512, true) else bmp
                        FileOutputStream(file).use { out -> scaled.compress(Bitmap.CompressFormat.PNG, 100, out) }
                    } ?: error("Cannot read image")
                    file.absolutePath
                }.getOrNull()
            }
            if (savedPath != null) {
                updateEditorStyle { it.copy(sourceType = "IMAGE", sourceImagePath = savedPath) }
                flashMood(MuseState.HAPPY, "Loaded custom image!")
            } else {
                flashMood(MuseState.SAD, "Could not decode image.")
            }
        }
    }

    fun addSavedSwatch(argb: Long) {
        viewModelScope.launch {
            prefs.addSwatch(argb)
            _uiState.update { it.copy(toastMessage = "Saved swatch ${IconRenderer.toHexString(argb.toInt())}") }
        }
    }

    fun copyCurrentStyle() {
        val current = _uiState.value.editorStyle ?: return
        _uiState.update { it.copy(copiedStyle = current, toastMessage = "Style copied!") }
    }

    fun pasteCopiedStyle() {
        val copied = _uiState.value.copiedStyle ?: return
        updateEditorStyle { s ->
            s.copy(
                presetName = copied.presetName,
                shapeType = copied.shapeType,
                backdropType = copied.backdropType,
                gradientStyle = copied.gradientStyle,
                gradientAngleDeg = copied.gradientAngleDeg,
                backdropColorsCsv = copied.backdropColorsCsv,
                glyphTintEnabled = copied.glyphTintEnabled,
                glyphTintHex = copied.glyphTintHex,
                glyphScale = copied.glyphScale,
                dropShadow = copied.dropShadow,
                innerGlow = copied.innerGlow,
                glassBlur = copied.glassBlur,
                noiseGrain = copied.noiseGrain,
                outlineWidth = copied.outlineWidth,
                outlineColorHex = copied.outlineColorHex,
                duotoneAmount = copied.duotoneAmount,
                bevelHighlight = copied.bevelHighlight,
            )
        }
    }

    fun saveEditorIcon(andClearForNext: Boolean = false) {
        val style = _uiState.value.editorStyle ?: return
        val layers = _uiState.value.editorLayers
        viewModelScope.launch {
            saveEditorIconInternal(style, layers)
            val unmatched = computeUnmatched(_uiState.value.installedApps, _uiState.value.loadedPacks, db.iconStyleDao().getAll())
            _uiState.update {
                it.copy(
                    unmatchedApps = unmatched,
                    storageUsageMb = computeStorageUsageMb(),
                )
            }
            if (andClearForNext) clearEditor()
            flashMood(MuseState.CHEER, "Saved ${style.appLabel} (512 px)!")
        }
    }

    private suspend fun saveEditorIconInternal(style: IconStyle, layers: List<LayerEntity>) =
        withContext(Dispatchers.IO) {
            val source = resolveSourceBitmap(style, 512)
            val rendered = IconRenderer.render(style, layers, source, sizePx = 512)
            val path = IconRenderer.saveRenderedPng(app, style.packageName, rendered)
            val finalStyle = style.copy(renderedPngPath = path, updatedAtMs = System.currentTimeMillis())
            db.iconStyleDao().upsert(finalStyle)
            db.layerDao().replaceForApp(finalStyle.packageName, layers)
            _uiState.update {
                if (it.editorStyle?.packageName == finalStyle.packageName) it.copy(editorStyle = finalStyle) else it
            }
        }

    // ---- ICON LIBRARY MANAGEMENT ----
    fun toggleIconFavorite(style: IconStyle) = viewModelScope.launch(Dispatchers.IO) {
        db.iconStyleDao().setFavorite(style.packageName, !style.isFavorite)
    }

    fun renameIcon(style: IconStyle, newLabel: String) = viewModelScope.launch(Dispatchers.IO) {
        db.iconStyleDao().rename(style.packageName, newLabel)
        _uiState.update { it.copy(toastMessage = "Renamed to $newLabel") }
    }

    fun setIconCategory(style: IconStyle, category: String) = viewModelScope.launch(Dispatchers.IO) {
        db.iconStyleDao().setCategory(style.packageName, category)
    }

    fun duplicateIcon(style: IconStyle) = viewModelScope.launch(Dispatchers.IO) {
        val newId = "${style.packageName}.copy_${System.currentTimeMillis() % 10000}"
        val layers = db.layerDao().getLayersForApp(style.packageName)
        val copy = style.copy(
            packageName = newId,
            appLabel = "${style.appLabel} Copy",
            updatedAtMs = System.currentTimeMillis(),
        )
        saveEditorIconInternal(copy, layers.map { it.copy(id = 0, ownerPackage = newId) })
        flashMood(MuseState.HAPPY, "Duplicated ${style.appLabel}!")
    }

    fun deleteIcons(packageNames: List<String>) = viewModelScope.launch(Dispatchers.IO) {
        packageNames.forEach { pkg ->
            val s = db.iconStyleDao().getByPackage(pkg)
            s?.renderedPngPath?.let { runCatching { File(it).delete() } }
        }
        db.iconStyleDao().deleteByPackages(packageNames)
        val unmatched = computeUnmatched(_uiState.value.installedApps, _uiState.value.loadedPacks, db.iconStyleDao().getAll())
        _uiState.update { it.copy(unmatchedApps = unmatched, storageUsageMb = computeStorageUsageMb()) }
        flashMood(MuseState.IDLE, "Deleted ${packageNames.size} icon(s).")
    }

    fun batchApplyCurrentStyle(targetPackages: Set<String>) {
        val template = _uiState.value.editorStyle ?: return
        val templateLayers = _uiState.value.editorLayers
        if (targetPackages.isEmpty()) return
        viewModelScope.launch {
            val appsByPkg = _uiState.value.installedApps.associateBy { it.packageName }
            _uiState.update { it.copy(autoThemeProgress = AutoThemeProgress(true, 0, targetPackages.size, "Applying style…")) }
            var done = 0
            targetPackages.forEach { pkg ->
                val appInfo = appsByPkg[pkg] ?: return@forEach
                val newStyle = template.copy(
                    packageName = pkg,
                    activityName = appInfo.activityName,
                    appLabel = appInfo.label,
                    sourceType = "ORIGINAL",
                    sourcePackId = null,
                    sourceDrawableName = null,
                    sourceImagePath = null,
                    updatedAtMs = System.currentTimeMillis(),
                )
                saveEditorIconInternal(newStyle, templateLayers.map { it.copy(id = 0, ownerPackage = pkg) })
                done++
                _uiState.update { it.copy(autoThemeProgress = AutoThemeProgress(true, done, targetPackages.size, appInfo.label)) }
            }
            val unmatched = computeUnmatched(_uiState.value.installedApps, _uiState.value.loadedPacks, db.iconStyleDao().getAll())
            _uiState.update { it.copy(autoThemeProgress = AutoThemeProgress(false), unmatchedApps = unmatched) }
            flashMood(MuseState.CHEER, "Batch applied style to $done apps!")
        }
    }

    fun autoThemeAll(presetId: String = "glass_glow") {
        if (_uiState.value.autoThemeProgress.running) return
        val apps = _uiState.value.installedApps
        if (apps.isEmpty()) {
            flashMood(MuseState.THINK, "No launchable apps detected yet.")
            return
        }
        val preset = BuiltInPresets.firstOrNull { it.id == presetId } ?: BuiltInPresets.first()
        val packs = _uiState.value.loadedPacks
        val shape = userSettings.value.homeDefaultShape

        autoThemeJob = viewModelScope.launch {
            _uiState.update { it.copy(autoThemeProgress = AutoThemeProgress(true, 0, apps.size, "Matching packs…")) }
            var themedCount = 0
            for (appInfo in apps) {
                if (!isActive) break
                val bestMatch: IconMatchResult? = packs.firstNotNullOfOrNull { it.matches[appInfo.packageName] }
                val style = if (bestMatch != null) {
                    IconStyle(
                        packageName = appInfo.packageName,
                        activityName = appInfo.activityName,
                        appLabel = appInfo.label,
                        presetName = packs.firstOrNull { it.entity.packId == bestMatch.packId }?.entity?.name ?: "Pack Match",
                        sourceType = "PACK",
                        sourcePackId = bestMatch.packId,
                        sourceDrawableName = bestMatch.drawableName,
                        backdropType = "TRANSPARENT",
                        shapeType = shape,
                        dropShadow = 0.25f,
                        innerGlow = 0f,
                        bevelHighlight = 0f,
                        glyphScale = 0.88f,
                    )
                } else {
                    IconStyle(
                        packageName = appInfo.packageName,
                        activityName = appInfo.activityName,
                        appLabel = appInfo.label,
                        presetName = preset.name,
                        sourceType = "ORIGINAL",
                        backdropType = preset.backdropType,
                        shapeType = shape,
                        gradientStyle = preset.gradientStyle,
                        gradientAngleDeg = preset.gradientAngleDeg,
                        backdropColorsCsv = preset.colorsCsv,
                        glyphTintEnabled = false,
                        glyphTintHex = preset.glyphTintHex,
                        dropShadow = preset.dropShadow,
                        innerGlow = preset.innerGlow,
                        glassBlur = preset.glassBlur,
                        noiseGrain = preset.noiseGrain,
                        outlineWidth = preset.outlineWidth,
                        duotoneAmount = preset.duotoneAmount,
                        bevelHighlight = preset.bevelHighlight,
                    )
                }
                saveEditorIconInternal(style, IconRenderer.defaultLayers(appInfo.packageName))
                themedCount++
                _uiState.update { it.copy(autoThemeProgress = AutoThemeProgress(true, themedCount, apps.size, appInfo.label)) }
            }
            val unmatched = computeUnmatched(apps, packs, db.iconStyleDao().getAll())
            _uiState.update { it.copy(autoThemeProgress = AutoThemeProgress(false), unmatchedApps = unmatched, storageUsageMb = computeStorageUsageMb()) }
            flashMood(MuseState.CHEER, "Auto-themed $themedCount apps!")
        }
    }

    fun cancelAutoTheme() {
        autoThemeJob?.cancel()
        _uiState.update { it.copy(autoThemeProgress = AutoThemeProgress(false), toastMessage = "Auto-Theme paused.") }
    }

    fun resolveSourceBitmap(style: IconStyle, sizePx: Int = 256): Bitmap? {
        return when (style.sourceType) {
            "PACK" -> {
                val packId = style.sourcePackId
                val drawable = style.sourceDrawableName
                if (!packId.isNullOrBlank() && !drawable.isNullOrBlank()) {
                    packEngine.loadPackIconBitmap(packId, drawable, sizePx)
                } else appScanner.getAppIconBitmap(style.packageName, sizePx)
            }
            "IMAGE" -> style.sourceImagePath?.let { File(it).takeIf(File::exists)?.let { f -> BitmapFactory.decodeFile(f.absolutePath) } }
                ?: appScanner.getAppIconBitmap(style.packageName, sizePx)
            else -> appScanner.getAppIconBitmap(style.packageName, sizePx)
        }
    }

    // ---- REAL STANDALONE APK EXPORT ----
    fun exportStandaloneApk(
        packName: String,
        versionName: String = "1.0.0",
        selectedStyles: List<IconStyle>? = null,
    ) {
        if (_uiState.value.apkExportState.running) return
        val targets = selectedStyles ?: customStyles.value
        if (targets.isEmpty()) {
            _uiState.update {
                it.copy(apkExportState = ApkExportState(error = "No icons to export. Create or Auto-Theme at least one icon first."))
            }
            flashMood(MuseState.THINK, "Create at least one icon before exporting an APK.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(apkExportState = ApkExportState(running = true, progress = 0.05f, status = "Preparing APK build…")) }
            val result = apkBuilder.buildAndExportApk(
                packName = packName,
                versionName = versionName.ifBlank { "1.0.0" },
                versionCode = ((System.currentTimeMillis() / 1000L) % 100_000L).toInt().coerceAtLeast(1),
                styles = targets,
                allActivitiesByPackage = appScanner.allActivitiesByPackage,
                onProgress = { p, msg ->
                    _uiState.update {
                        it.copy(apkExportState = it.apkExportState.copy(running = true, progress = p, status = msg))
                    }
                },
            )
            result.onSuccess { res ->
                _uiState.update {
                    it.copy(
                        apkExportState = ApkExportState(running = false, progress = 1f, status = res.downloadsNote, lastResult = res),
                        storageUsageMb = computeStorageUsageMb(),
                    )
                }
                flashMood(MuseState.CHEER, "APK built: ${res.fileName} (${res.fileSizeBytes / 1024} KB)")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(apkExportState = ApkExportState(running = false, progress = 0f, error = err.message ?: "APK generation failed."))
                }
                flashMood(MuseState.SAD, "APK export failed: ${err.message}")
            }
        }
    }

    fun saveLastApkToUri(uri: Uri) {
        val result = _uiState.value.apkExportState.lastResult ?: return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        result.localFile.inputStream().use { it.copyTo(out) }
                    } ?: error("Cannot write destination file")
                }
            }
            ok.onSuccess {
                flashMood(MuseState.CHEER, "Saved ${result.fileName} to chosen folder!")
            }.onFailure { err ->
                flashMood(MuseState.SAD, "Save failed: ${err.message}")
            }
        }
    }

    fun installLastApk() {
        val result = _uiState.value.apkExportState.lastResult ?: return
        apkBuilder.launchInstallApk(result.shareUri).onFailure { err ->
            flashMood(MuseState.SAD, "Could not launch installer: ${err.message}")
        }
    }

    fun shareLastApk() {
        val result = _uiState.value.apkExportState.lastResult ?: return
        exportManager.shareUri(result.shareUri, "application/vnd.android.package-archive", "Share Icon Pack APK")
    }

    // ---- APPLY & UNAPPLY ----
    fun pinShortcut(style: IconStyle) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                style.renderedPngPath?.let { File(it).takeIf(File::exists)?.let { f -> BitmapFactory.decodeFile(f.absolutePath) } }
                    ?: IconRenderer.render(style, emptyList(), resolveSourceBitmap(style, 256), 256)
            }
            exportManager.pinShortcutForApp(style, bmp).onSuccess { msg ->
                val current = appliedState.value ?: AppliedState()
                val pinned = (current.pinnedPackagesCsv.split(",").filter { it.isNotBlank() } + style.packageName).distinct()
                withContext(Dispatchers.IO) {
                    db.appliedStateDao().upsert(
                        current.copy(
                            lastAppliedAtMs = System.currentTimeMillis(),
                            lastLauncherName = "Pinned Shortcut",
                            appliedCount = pinned.size,
                            pinnedPackagesCsv = pinned.joinToString(","),
                            isApplied = true,
                        ),
                    )
                }
                flashMood(MuseState.CHEER, msg)
            }.onFailure { err ->
                flashMood(MuseState.SAD, err.message ?: "Could not pin shortcut.")
            }
        }
    }

    fun applyToLauncher(launcher: DetectedLauncher) {
        viewModelScope.launch {
            val installedPackPkg = _uiState.value.packs.firstOrNull { !it.isZipImport }?.packageName
            val msg = exportManager.launchLauncherIconSettings(launcher, installedPackPkg)
            val current = appliedState.value ?: AppliedState()
            withContext(Dispatchers.IO) {
                db.appliedStateDao().upsert(
                    current.copy(
                        lastAppliedAtMs = System.currentTimeMillis(),
                        lastLauncherName = launcher.label,
                        lastLauncherPackage = launcher.packageName,
                        isApplied = true,
                    ),
                )
            }
            flashMood(MuseState.CHEER, msg)
        }
    }

    fun unapplyAllIcons(restoreOriginals: Boolean) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val current = db.appliedStateDao().get() ?: AppliedState()
                db.appliedStateDao().upsert(
                    current.copy(
                        isApplied = false,
                        appliedCount = 0,
                        pinnedPackagesCsv = "",
                        lastLauncherName = if (restoreOriginals) "Restored Originals" else "Unapplied",
                        lastAppliedAtMs = System.currentTimeMillis(),
                    ),
                )
                if (restoreOriginals) {
                    val styles = db.iconStyleDao().getAll()
                    styles.forEach { s -> s.renderedPngPath?.let { runCatching { File(it).delete() } } }
                    db.iconStyleDao().deleteAll()
                }
            }
            val msg = if (restoreOriginals) {
                "Restored original icons! Switch back to Default Icons in your launcher and remove any pinned shortcuts."
            } else {
                "Marked all icons unapplied (saved recipes kept). Switch to Default Icons inside your launcher."
            }
            val unmatched = computeUnmatched(_uiState.value.installedApps, _uiState.value.loadedPacks, db.iconStyleDao().getAll())
            _uiState.update { it.copy(unmatchedApps = unmatched, storageUsageMb = computeStorageUsageMb()) }
            flashMood(MuseState.IDLE, msg)
        }
    }

    fun exportIconPackZip(shareAfter: Boolean = false) {
        viewModelScope.launch {
            val styles = customStyles.value
            if (styles.isEmpty()) {
                flashMood(MuseState.THINK, "Create at least one icon first.")
                return@launch
            }
            exportManager.exportIconPackZip(styles).onSuccess { (msg, uri) ->
                _uiState.update { it.copy(lastExportUri = uri) }
                if (shareAfter && uri != null) exportManager.shareUri(uri, "application/zip", "Share Pebble Icons ZIP")
                flashMood(MuseState.CHEER, msg)
            }.onFailure { err ->
                flashMood(MuseState.SAD, "Export failed: ${err.message}")
            }
        }
    }

    fun sharePebbleRecipes() {
        viewModelScope.launch {
            val styles = customStyles.value
            val layers = withContext(Dispatchers.IO) { db.layerDao().getAllLayers().groupBy { it.ownerPackage } }
            val json = exportManager.serializePebbleJson(styles, layers, userSettings.value.savedSwatches)
            exportManager.writePebbleShareFile(json).onSuccess { uri ->
                exportManager.shareUri(uri, "application/json", "Share .pebble Style File")
                flashMood(MuseState.CHEER, "Shared ${styles.size} recipes as .pebble!")
            }.onFailure { err ->
                flashMood(MuseState.SAD, "Share failed: ${err.message}")
            }
        }
    }

    fun writeBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val styles = db.iconStyleDao().getAll()
                    val layers = db.layerDao().getAllLayers().groupBy { it.ownerPackage }
                    val json = exportManager.serializePebbleJson(styles, layers, userSettings.value.savedSwatches)
                    app.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        ?: error("Could not write backup file.")
                    styles.size
                }
            }
            res.onSuccess { flashMood(MuseState.CHEER, "Backed up $it recipes!") }
                .onFailure { flashMood(MuseState.SAD, "Backup failed: ${it.message}") }
        }
    }

    fun importPebbleOrBackup(uri: Uri) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val text = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Could not open selected file.")
                    val (styles, layersMap) = exportManager.parsePebbleJson(text).getOrThrow()
                    styles.forEach { s ->
                        val src = resolveSourceBitmap(s, 512)
                        val layers = layersMap[s.packageName].orEmpty().ifEmpty { IconRenderer.defaultLayers(s.packageName) }
                        val bmp = IconRenderer.render(s, layers, src, 512)
                        val path = IconRenderer.saveRenderedPng(app, s.packageName, bmp)
                        db.iconStyleDao().upsert(s.copy(renderedPngPath = path))
                        db.layerDao().replaceForApp(s.packageName, layers)
                    }
                    styles.size
                }
            }
            res.onSuccess { flashMood(MuseState.CHEER, "Restored $it icon recipes!") }
                .onFailure { flashMood(MuseState.SAD, "Import failed: ${it.message}") }
        }
    }

    // ---- WALLPAPERS ----
    private fun loadCustomWallpapers(): List<WallpaperItem> {
        val dir = File(app.filesDir, "wallpapers")
        if (!dir.exists()) return emptyList()
        return dir.listFiles().orEmpty()
            .filter { it.isFile && it.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp") }
            .sortedByDescending { it.lastModified() }
            .map { f ->
                WallpaperItem(
                    id = "custom:${f.name}",
                    title = f.nameWithoutExtension.replace('_', ' ').take(20),
                    collection = "Custom",
                    customFilePath = f.absolutePath,
                )
            }
    }

    fun importCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(app.filesDir, "wallpapers").apply { mkdirs() }
                    val file = File(dir, "wall_${System.currentTimeMillis() % 100000}.jpg")
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        val bmp = BitmapFactory.decodeStream(input) ?: error("Unsupported image")
                        FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.JPEG, 92, out) }
                    } ?: error("Cannot read image")
                    file
                }
            }
            saved.onSuccess {
                _uiState.update { it.copy(customWallpapers = loadCustomWallpapers(), storageUsageMb = computeStorageUsageMb()) }
                flashMood(MuseState.HAPPY, "Imported wallpaper!")
            }.onFailure { err ->
                flashMood(MuseState.SAD, "Import failed: ${err.message}")
            }
        }
    }

    fun toggleWallpaperFavorite(id: String) = viewModelScope.launch { prefs.toggleFavoriteWallpaper(id) }

    fun onWallpaperApplied(id: String, target: String, message: String) {
        viewModelScope.launch {
            if (target == "ERROR") {
                flashMood(MuseState.SAD, message)
            } else {
                prefs.recordWallpaperApplied(id, target)
                flashMood(MuseState.CHEER, message)
            }
        }
    }

    // ---- SETTINGS ----
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun setAccentTint(accent: AccentTint) = viewModelScope.launch { prefs.setAccentTint(accent) }
    fun setMascotEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setMascotEnabled(enabled) }
    fun setBootAnimationEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setBootAnimationEnabled(enabled) }
    fun setAnimationSpeed(speed: Float) = viewModelScope.launch { prefs.setAnimationSpeed(speed) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setHapticsEnabled(enabled) }
    fun setDefaultLauncher(pkg: String) = viewModelScope.launch { prefs.setDefaultLauncher(pkg) }
    fun setHomeIconSize(dp: Int) = viewModelScope.launch { prefs.setHomeIconSize(dp) }
    fun setHomeShowLabels(show: Boolean) = viewModelScope.launch { prefs.setHomeShowLabels(show) }
    fun setHomeDefaultShape(shape: String) = viewModelScope.launch { prefs.setHomeDefaultShape(shape) }
    fun setHomeSelectedPack(packId: String) = viewModelScope.launch { prefs.setHomeSelectedPack(packId) }
    fun setLockClockStyle(style: String) = viewModelScope.launch { prefs.setLockClockStyle(style) }
    fun setLockClockColor(argb: Long) = viewModelScope.launch { prefs.setLockClockColor(argb) }
    fun setLockClockScale(scale: Float) = viewModelScope.launch { prefs.setLockClockScale(scale) }
    fun setReduceMotionOverride(enabled: Boolean) = viewModelScope.launch { prefs.setReduceMotionOverride(enabled) }
    fun setMuseEyeTracking(enabled: Boolean) = viewModelScope.launch { prefs.setMuseEyeTracking(enabled) }
    fun setMuseBlink(enabled: Boolean) = viewModelScope.launch { prefs.setMuseBlink(enabled) }

    fun resetAllCustomization() {
        viewModelScope.launch {
            prefs.resetCustomizationPreferences()
            unapplyAllIcons(restoreOriginals = true)
            flashMood(MuseState.IDLE, "Customization reset to defaults.")
        }
    }

    fun clearIconCache() {
        appScanner.clearCache()
        packEngine.clearBitmapCache()
        viewModelScope.launch {
            _uiState.update { it.copy(storageUsageMb = computeStorageUsageMb()) }
        }
        flashMood(MuseState.IDLE, "Cleared icon preview cache.")
    }

    fun checkForUpdates() {
        if (_uiState.value.checkingUpdate) return
        viewModelScope.launch {
            _uiState.update { it.copy(checkingUpdate = true, updateStatusMessage = "Checking GitHub Releases…") }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL("https://api.github.com/repos/shaikhmohammad14-netizen/pebble-icons/releases/latest").openConnection() as HttpURLConnection).apply {
                        connectTimeout = 8000
                        readTimeout = 8000
                        setRequestProperty("Accept", "application/vnd.github+json")
                    }
                    try {
                        if (conn.responseCode !in 200..299) error("GitHub returned HTTP ${conn.responseCode}")
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        JSONObject(body).optString("tag_name", "").removePrefix("v").ifBlank { error("No release tag found") }
                    } finally {
                        conn.disconnect()
                    }
                }
            }
            result.onSuccess { latest ->
                prefs.setUpdateCheckResult(latest)
                val upToDate = latest == BuildConfig.VERSION_NAME
                _uiState.update {
                    it.copy(
                        checkingUpdate = false,
                        updateStatusMessage = if (upToDate) "You're up to date (v${BuildConfig.VERSION_NAME})."
                        else "Update available: v$latest (installed v${BuildConfig.VERSION_NAME}).",
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        checkingUpdate = false,
                        updateStatusMessage = "Could not check updates: ${err.message ?: "offline"}",
                    )
                }
            }
        }
    }
}
