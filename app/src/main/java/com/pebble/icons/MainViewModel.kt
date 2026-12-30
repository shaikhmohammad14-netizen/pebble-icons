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
import com.pebble.icons.export.DetectedLauncher
import com.pebble.icons.iconpack.IconMatchResult
import com.pebble.icons.iconpack.IconMatcher
import com.pebble.icons.iconpack.LoadedPackData
import com.pebble.icons.render.BuiltInPresets
import com.pebble.icons.render.IconRenderer
import com.pebble.icons.render.StylePreset
import com.pebble.icons.ui.components.PebbState
import com.pebble.icons.ui.components.PebbTips
import com.pebble.icons.ui.theme.AccentTint
import com.pebble.icons.ui.theme.ThemeMode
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
import java.io.File
import java.io.FileOutputStream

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

data class MainUiState(
    val bootVisible: Boolean = true,
    val bootProgress: Float = 0.1f,
    val bootStatus: String = "Starting studio…",
    val isExiting: Boolean = false,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val packs: List<PackEntity> = emptyList(),
    val loadedPacks: List<LoadedPackData> = emptyList(),
    val unmatchedApps: List<InstalledAppInfo> = emptyList(),
    val launchers: List<DetectedLauncher> = emptyList(),
    val pebbState: PebbState = PebbState.IDLE,
    val tipIndex: Int = 0,
    val tipBanner: String? = null,
    val toastMessage: String? = null,
    val autoThemeProgress: AutoThemeProgress = AutoThemeProgress(),
    val selectedPackId: String? = null,
    val lastExportUri: Uri? = null,
    // Editor live state
    val editingApp: InstalledAppInfo? = null,
    val editorStyle: IconStyle? = null,
    val editorLayers: List<LayerEntity> = emptyList(),
    val undoStack: List<EditorSnapshot> = emptyList(),
    val redoStack: List<EditorSnapshot> = emptyList(),
    val copiedStyle: IconStyle? = null,
    val isScanning: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PebbleApplication
    private val container = app.container
    private val db = container.database
    private val prefs = container.preferences
    val appScanner = container.appScanner
    val packEngine = container.packEngine
    val exportManager = container.exportManager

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

            _uiState.update { it.copy(bootProgress = 0.52f, bootStatus = "Scanning installed apps…") }
            val apps = appScanner.scanLaunchableApps()

            _uiState.update { it.copy(bootProgress = 0.78f, bootStatus = "Reading icon packs…") }
            val loaded = packEngine.scanAllPacks(apps, existingPacks, settings.packPriorityOrder)
            persistScannedPacks(loaded)
            val launchers = withContext(Dispatchers.IO) { exportManager.detectLaunchers() }
            val unmatched = computeUnmatched(apps, loaded, db.iconStyleDao().getAll())

            _uiState.update {
                it.copy(
                    bootProgress = 1f,
                    bootStatus = "Ready! ${apps.size} apps · ${loaded.size} packs",
                    installedApps = apps,
                    packs = loaded.map { p -> p.entity },
                    loadedPacks = loaded,
                    unmatchedApps = unmatched,
                    launchers = launchers,
                )
            }
            // Keep boot splash max ~2.5s total so Pebb finishes bounce cleanly
            val elapsed = System.currentTimeMillis() - startTime
            if (settings.bootAnimationEnabled && _uiState.value.bootVisible && elapsed < 1900L) {
                delay((1900L - elapsed).coerceAtMost(1100L))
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
        if (_uiState.value.pebbState == PebbState.SLEEP) {
            _uiState.update { it.copy(pebbState = PebbState.IDLE) }
        }
        sleepJob = viewModelScope.launch {
            delay(30_000L)
            if (_uiState.value.pebbState == PebbState.IDLE) {
                _uiState.update { it.copy(pebbState = PebbState.SLEEP) }
            }
        }
    }

    fun onPebbTap() {
        resetInactivityTimer()
        val nextIdx = (_uiState.value.tipIndex + 1) % PebbTips.size
        _uiState.update {
            it.copy(
                tipIndex = nextIdx,
                tipBanner = PebbTips[nextIdx],
                pebbState = PebbState.CHEER,
            )
        }
        scheduleMoodReset()
    }

    fun dismissTip() {
        _uiState.update { it.copy(tipBanner = null) }
    }

    fun dismissToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun flashMood(state: PebbState, message: String? = null) {
        _uiState.update { it.copy(pebbState = state, toastMessage = message ?: it.toastMessage) }
        scheduleMoodReset()
    }

    private fun scheduleMoodReset() {
        moodResetJob?.cancel()
        moodResetJob = viewModelScope.launch {
            delay(2200L)
            _uiState.update {
                if (it.pebbState == PebbState.CHEER || it.pebbState == PebbState.SAD) {
                    it.copy(pebbState = PebbState.IDLE)
                } else it
            }
        }
    }

    fun triggerExit(onFinished: () -> Unit) {
        if (_uiState.value.isExiting) return
        _uiState.update { it.copy(isExiting = true, pebbState = PebbState.BYE) }
        viewModelScope.launch {
            // Save any unsaved editor draft if open
            val style = _uiState.value.editorStyle
            if (style != null) {
                saveEditorIconInternal(style, _uiState.value.editorLayers)
            }
            val duration = if (userSettings.value.bootAnimationEnabled) 750L else 180L
            delay(duration)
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
                    toastMessage = "Scanned ${apps.size} apps and ${loaded.size} packs.",
                )
            }
        }
    }

    private suspend fun persistScannedPacks(loaded: List<LoadedPackData>) = withContext(Dispatchers.IO) {
        val installedIds = loaded.filter { !it.entity.isZipImport }.map { it.entity.packId }
        if (installedIds.isEmpty()) {
            db.packDao().deleteAllInstalled()
        } else {
            db.packDao().pruneMissingInstalled(installedIds)
        }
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

    // ---- PACKS ----
    fun selectPack(packId: String?) {
        _uiState.update { it.copy(selectedPackId = packId) }
    }

    fun importZipPack(uri: Uri) {
        viewModelScope.launch {
            val res = packEngine.importZipPack(uri, _uiState.value.installedApps)
            res.onSuccess { loaded ->
                withContext(Dispatchers.IO) {
                    db.packDao().upsert(loaded.entity)
                }
                val newOrder = userSettings.value.packPriorityOrder + loaded.entity.packId
                prefs.setPackPriorityOrder(newOrder.distinct())
                refreshAll()
                flashMood(PebbState.CHEER, "Imported ${loaded.entity.name} (${loaded.entity.iconCount} icons)!")
            }.onFailure { err ->
                flashMood(PebbState.SAD, "Import failed: ${err.message ?: "invalid zip"}")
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
            flashMood(PebbState.IDLE, "Removed ${pack.name}.")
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

    // ---- EDITOR ----
    fun openEditorForApp(appInfo: InstalledAppInfo, packOverride: Pair<String, String>? = null) {
        viewModelScope.launch {
            val existing = withContext(Dispatchers.IO) { db.iconStyleDao().getByPackage(appInfo.packageName) }
            val baseStyle = existing ?: IconStyle(
                packageName = appInfo.packageName,
                activityName = appInfo.activityName,
                appLabel = appInfo.label,
                presetName = "Glass Glow",
            )
            val style = if (packOverride != null) {
                baseStyle.copy(
                    sourceType = "PACK",
                    sourcePackId = packOverride.first,
                    sourceDrawableName = packOverride.second,
                )
            } else {
                baseStyle
            }
            val layers = withContext(Dispatchers.IO) {
                db.layerDao().getLayersForApp(appInfo.packageName)
                    .ifEmpty { IconRenderer.defaultLayers(appInfo.packageName) }
            }
            _uiState.update {
                it.copy(
                    editingApp = appInfo,
                    editorStyle = style,
                    editorLayers = layers,
                    undoStack = emptyList(),
                    redoStack = emptyList(),
                )
            }
        }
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
                        val scaled = if (bmp.width > 512 || bmp.height > 512) {
                            Bitmap.createScaledBitmap(bmp, 512, 512, true)
                        } else bmp
                        FileOutputStream(file).use { out ->
                            scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                    } ?: error("Cannot read image")
                    file.absolutePath
                }.getOrNull()
            }
            if (savedPath != null) {
                updateEditorStyle { it.copy(sourceType = "IMAGE", sourceImagePath = savedPath) }
                flashMood(PebbState.CHEER, "Loaded custom image!")
            } else {
                flashMood(PebbState.SAD, "Could not decode image.")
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
        _uiState.update { it.copy(copiedStyle = current, toastMessage = "Style copied! Paste or Batch Apply anytime.") }
    }

    fun pasteCopiedStyle() {
        val copied = _uiState.value.copiedStyle ?: return
        updateEditorStyle { s ->
            s.copy(
                presetName = copied.presetName,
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

    fun saveEditorIcon() {
        val style = _uiState.value.editorStyle ?: return
        val layers = _uiState.value.editorLayers
        viewModelScope.launch {
            saveEditorIconInternal(style, layers)
            val unmatched = computeUnmatched(_uiState.value.installedApps, _uiState.value.loadedPacks, db.iconStyleDao().getAll())
            _uiState.update { it.copy(unmatchedApps = unmatched) }
            flashMood(PebbState.CHEER, "Saved ${style.appLabel} (512 px)!")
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
                if (it.editorStyle?.packageName == finalStyle.packageName) {
                    it.copy(editorStyle = finalStyle)
                } else it
            }
        }

    fun batchApplyCurrentStyle(targetPackages: Set<String>) {
        val template = _uiState.value.editorStyle ?: return
        val templateLayers = _uiState.value.editorLayers
        if (targetPackages.isEmpty()) return
        viewModelScope.launch {
            val appsByPkg = _uiState.value.installedApps.associateBy { it.packageName }
            _uiState.update {
                it.copy(autoThemeProgress = AutoThemeProgress(true, 0, targetPackages.size, "Applying style…"))
            }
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
                _uiState.update {
                    it.copy(autoThemeProgress = AutoThemeProgress(true, done, targetPackages.size, appInfo.label))
                }
            }
            val unmatched = computeUnmatched(_uiState.value.installedApps, _uiState.value.loadedPacks, db.iconStyleDao().getAll())
            _uiState.update {
                it.copy(
                    autoThemeProgress = AutoThemeProgress(false),
                    unmatchedApps = unmatched,
                )
            }
            flashMood(PebbState.CHEER, "Batch applied style to $done apps!")
        }
    }

    fun autoThemeAll(presetId: String = "glass_glow") {
        if (_uiState.value.autoThemeProgress.running) return
        val apps = _uiState.value.installedApps
        if (apps.isEmpty()) {
            flashMood(PebbState.THINK, "No launchable apps detected yet.")
            return
        }
        val preset = BuiltInPresets.firstOrNull { it.id == presetId } ?: BuiltInPresets.first()
        val packs = _uiState.value.loadedPacks

        autoThemeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(autoThemeProgress = AutoThemeProgress(true, 0, apps.size, "Matching packs…"))
            }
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
                _uiState.update {
                    it.copy(autoThemeProgress = AutoThemeProgress(true, themedCount, apps.size, appInfo.label))
                }
            }
            val unmatched = computeUnmatched(apps, packs, db.iconStyleDao().getAll())
            _uiState.update {
                it.copy(
                    autoThemeProgress = AutoThemeProgress(false),
                    unmatchedApps = unmatched,
                )
            }
            flashMood(PebbState.CHEER, "Auto-themed $themedCount apps!")
        }
    }

    fun cancelAutoTheme() {
        autoThemeJob?.cancel()
        _uiState.update {
            it.copy(
                autoThemeProgress = AutoThemeProgress(false),
                toastMessage = "Auto-Theme paused.",
            )
        }
    }

    fun resolveSourceBitmap(style: IconStyle, sizePx: Int = 256): Bitmap? {
        return when (style.sourceType) {
            "PACK" -> {
                val packId = style.sourcePackId
                val drawable = style.sourceDrawableName
                if (!packId.isNullOrBlank() && !drawable.isNullOrBlank()) {
                    packEngine.loadPackIconBitmap(packId, drawable, sizePx)
                } else {
                    appScanner.getAppIconBitmap(style.packageName, sizePx)
                }
            }
            "IMAGE" -> {
                style.sourceImagePath?.let { path ->
                    val f = File(path)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
                } ?: appScanner.getAppIconBitmap(style.packageName, sizePx)
            }
            else -> appScanner.getAppIconBitmap(style.packageName, sizePx)
        }
    }

    // ---- APPLY & EXPORT ----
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
                        ),
                    )
                }
                flashMood(PebbState.CHEER, msg)
            }.onFailure { err ->
                flashMood(PebbState.SAD, err.message ?: "Could not pin shortcut.")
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
                    ),
                )
            }
            flashMood(PebbState.CHEER, msg)
        }
    }

    fun exportIconPackZip(shareAfter: Boolean = false) {
        viewModelScope.launch {
            val styles = customStyles.value
            if (styles.isEmpty()) {
                flashMood(PebbState.THINK, "Create or Auto-Theme at least one icon first.")
                return@launch
            }
            exportManager.exportIconPackZip(styles).onSuccess { (msg, uri) ->
                _uiState.update { it.copy(lastExportUri = uri) }
                if (shareAfter && uri != null) {
                    exportManager.shareUri(uri, "application/zip", "Share Pebble Icons Pack")
                }
                flashMood(PebbState.CHEER, msg)
            }.onFailure { err ->
                flashMood(PebbState.SAD, "Export failed: ${err.message}")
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
                flashMood(PebbState.CHEER, "Shared ${styles.size} recipes as .pebble!")
            }.onFailure { err ->
                flashMood(PebbState.SAD, "Share failed: ${err.message}")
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
            res.onSuccess { count ->
                flashMood(PebbState.CHEER, "Backed up $count recipes!")
            }.onFailure { err ->
                flashMood(PebbState.SAD, "Backup failed: ${err.message}")
            }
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
            res.onSuccess { count ->
                flashMood(PebbState.CHEER, "Restored $count icon recipes!")
            }.onFailure { err ->
                flashMood(PebbState.SAD, "Import failed: ${err.message}")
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

    fun clearIconCache() {
        appScanner.clearCache()
        packEngine.clearBitmapCache()
        flashMood(PebbState.IDLE, "Cleared icon preview cache.")
    }
}
