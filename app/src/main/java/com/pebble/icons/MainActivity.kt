package com.pebble.icons

import android.os.Bundle
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pebble.icons.ui.apply.ApplyScreen
import com.pebble.icons.ui.components.AmbientPebbleBackground
import com.pebble.icons.ui.components.BootSplashOverlay
import com.pebble.icons.ui.components.ExitGoodbyeOverlay
import com.pebble.icons.ui.components.FloatingPillNavBar
import com.pebble.icons.ui.components.FullPillShape
import com.pebble.icons.ui.components.NavTab
import com.pebble.icons.ui.components.pebbleShadow
import com.pebble.icons.ui.editor.IconEditorScreen
import com.pebble.icons.ui.home.HomeScreen
import com.pebble.icons.ui.icons.IconLibraryScreen
import com.pebble.icons.ui.packs.PacksScreen
import com.pebble.icons.ui.settings.HomeScreenSettingsScreen
import com.pebble.icons.ui.settings.LauncherSettingsScreen
import com.pebble.icons.ui.settings.LockScreenSettingsScreen
import com.pebble.icons.ui.settings.SettingsScreen
import com.pebble.icons.ui.theme.PebbleIconsTheme
import com.pebble.icons.ui.theme.PebbleTheme
import com.pebble.icons.ui.wallpapers.WallpaperStudioScreen
import kotlinx.coroutines.delay

private object ExtraRoutes {
    const val ICONS = "icons"
    const val WALLPAPERS = "wallpapers"
    const val HOME_SETTINGS = "home_settings"
    const val LOCK_SETTINGS = "lock_settings"
    const val LAUNCHER_SETTINGS = "launcher_settings"
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.userSettings.collectAsStateWithLifecycle()
            PebbleIconsTheme(
                themeMode = settings.themeMode,
                accentTint = settings.accentTint,
                animationSpeed = settings.animationSpeed,
                hapticsEnabled = settings.hapticsEnabled,
                reduceMotionOverride = settings.reduceMotionOverride,
                museEyeTracking = settings.museEyeTrackingEnabled,
                museBlink = settings.museBlinkEnabled,
            ) {
                PebbleRootApp(
                    viewModel = viewModel,
                    onFinishApp = { finishAndRemoveTask() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onWarmResume()
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        viewModel.resetInactivityTimer()
        return super.dispatchTouchEvent(ev)
    }
}

@Composable
private fun PebbleRootApp(
    viewModel: MainViewModel,
    onFinishApp: () -> Unit,
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    val customStyles by viewModel.customStyles.collectAsStateWithLifecycle()
    val appliedState by viewModel.appliedState.collectAsStateWithLifecycle()

    // SAF Activity launchers
    val zipImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importZipPack(uri)
    }
    val imageImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.importSourceImageForEditor(uri)
    }
    val wallpaperImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.importCustomWallpaper(uri)
    }
    val pebbleImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importPebbleOrBackup(uri)
    }
    val backupCreateLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.writeBackupToUri(uri)
    }
    val apkSaveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.android.package-archive"),
    ) { uri ->
        if (uri != null) viewModel.saveLastApkToUri(uri)
    }

    // Back press on Home plays MUSE goodbye animation then exits cleanly.
    BackHandler(enabled = currentRoute == NavTab.HOME.route && !uiState.bootVisible && !uiState.isExiting) {
        viewModel.triggerExit(onFinishApp)
    }

    LaunchedEffect(uiState.toastMessage) {
        if (uiState.toastMessage != null) {
            delay(3000L)
            viewModel.dismissToast()
        }
    }

    fun navigateToTab(tab: NavTab) {
        // When explicitly tapping the Create tab pill, clear any stale editing session
        // so the user can always create or pick ANY icon consecutively without getting stuck.
        if (tab == NavTab.CREATE) {
            viewModel.clearEditor()
        }
        if (currentRoute == tab.route) return
        navController.navigate(tab.route) {
            popUpTo(NavTab.HOME.route) { saveState = false }
            launchSingleTop = true
        }
    }

    fun navigateToExtra(route: String) {
        if (currentRoute == route) return
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    fun openEditorRoute() {
        navController.navigate(NavTab.CREATE.route) {
            launchSingleTop = true
        }
    }

    AmbientPebbleBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = NavTab.HOME.route,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(NavTab.HOME.route) {
                    HomeScreen(
                        uiState = uiState,
                        customStyles = customStyles,
                        appliedState = appliedState,
                        mascotEnabled = settings.mascotEnabled,
                        onPebbTap = viewModel::onPebbTap,
                        onAutoThemeAll = { viewModel.autoThemeAll() },
                        onCancelAutoTheme = viewModel::cancelAutoTheme,
                        onNewIcon = { navigateToTab(NavTab.CREATE) },
                        onImportPack = { zipImportLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                        onGoApply = { navigateToTab(NavTab.APPLY) },
                        onGoPacks = { navigateToTab(NavTab.PACKS) },
                        onGoSettings = { navigateToTab(NavTab.SETTINGS) },
                        onOpenRecentStyle = { style ->
                            viewModel.openEditorForStyle(style)
                            openEditorRoute()
                        },
                        onExitApp = { viewModel.triggerExit(onFinishApp) },
                    )
                }

                composable(NavTab.PACKS.route) {
                    PacksScreen(
                        uiState = uiState,
                        packEngine = viewModel.packEngine,
                        mascotEnabled = settings.mascotEnabled,
                        onImportZip = { zipImportLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                        onRefreshPacks = viewModel::refreshAll,
                        onSelectPack = viewModel::selectPack,
                        onMovePriority = viewModel::movePackPriority,
                        onDeletePack = viewModel::deletePack,
                        onShareRequestList = viewModel::shareRequestList,
                        onEditAppWithPackIcon = { appInfo, packId, drawable ->
                            viewModel.selectPack(null)
                            viewModel.openEditorForApp(appInfo, packId to drawable)
                            openEditorRoute()
                        },
                        onEditUnmatchedApp = { appInfo ->
                            viewModel.openEditorForApp(appInfo)
                            openEditorRoute()
                        },
                    )
                }

                composable(NavTab.CREATE.route) {
                    IconEditorScreen(
                        uiState = uiState,
                        savedSwatches = settings.savedSwatches,
                        resolveSourceBitmap = viewModel::resolveSourceBitmap,
                        onBack = {
                            if (uiState.editorStyle != null) {
                                viewModel.clearEditor()
                            } else {
                                navController.popBackStack()
                            }
                        },
                        onSelectApp = viewModel::openEditorForApp,
                        onUpdateStyle = viewModel::updateEditorStyle,
                        onPushUndo = viewModel::pushUndoCheckpoint,
                        onUndo = viewModel::undoEdit,
                        onRedo = viewModel::redoEdit,
                        onUpdateLayers = viewModel::updateLayers,
                        onApplyPreset = viewModel::applyPresetToEditor,
                        onImportImage = { imageImportLauncher.launch("image/*") },
                        onAddSwatch = viewModel::addSavedSwatch,
                        onCopyStyle = viewModel::copyCurrentStyle,
                        onPasteStyle = viewModel::pasteCopiedStyle,
                        onSave = { viewModel.saveEditorIcon(andClearForNext = false) },
                        onSaveAndNew = { viewModel.saveEditorIcon(andClearForNext = true) },
                        onCreateCustomNew = { viewModel.createNewCustomIcon() },
                        onBatchApply = viewModel::batchApplyCurrentStyle,
                        mascotEnabled = settings.mascotEnabled,
                    )
                }

                composable(NavTab.APPLY.route) {
                    ApplyScreen(
                        uiState = uiState,
                        customStyles = customStyles,
                        appliedState = appliedState,
                        mascotEnabled = settings.mascotEnabled,
                        onApplyToLauncher = viewModel::applyToLauncher,
                        onUnapplyAll = viewModel::unapplyAllIcons,
                        onPinShortcut = viewModel::pinShortcut,
                        onExportStandaloneApk = { name, ver -> viewModel.exportStandaloneApk(name, ver) },
                        onSaveApkToFiles = {
                            val fname = uiState.apkExportState.lastResult?.fileName ?: "PebblePack.apk"
                            apkSaveLauncher.launch(fname)
                        },
                        onShareApk = viewModel::shareLastApk,
                        onInstallApk = viewModel::installLastApk,
                        onExportZip = viewModel::exportIconPackZip,
                        onSharePebble = viewModel::sharePebbleRecipes,
                        onImportPebble = { pebbleImportLauncher.launch(arrayOf("application/json", "*/*")) },
                        onBackup = { backupCreateLauncher.launch("pebble_backup.pebble") },
                        onRestore = { pebbleImportLauncher.launch(arrayOf("application/json", "*/*")) },
                        onOpenLauncherSettings = { navigateToExtra(ExtraRoutes.LAUNCHER_SETTINGS) },
                    )
                }

                composable(NavTab.SETTINGS.route) {
                    SettingsScreen(
                        settings = settings,
                        savedIconCount = customStyles.size,
                        storageUsageMb = uiState.storageUsageMb,
                        checkingUpdate = uiState.checkingUpdate,
                        updateStatusMessage = uiState.updateStatusMessage,
                        onOpenIcons = { navigateToExtra(ExtraRoutes.ICONS) },
                        onOpenHomeSettings = { navigateToExtra(ExtraRoutes.HOME_SETTINGS) },
                        onOpenLockSettings = { navigateToExtra(ExtraRoutes.LOCK_SETTINGS) },
                        onOpenWallpapers = { navigateToExtra(ExtraRoutes.WALLPAPERS) },
                        onOpenLauncherSettings = { navigateToExtra(ExtraRoutes.LAUNCHER_SETTINGS) },
                        onOpenApplyExport = { navigateToTab(NavTab.APPLY) },
                        onThemeModeChange = viewModel::setThemeMode,
                        onAccentTintChange = viewModel::setAccentTint,
                        onMascotEnabledChange = viewModel::setMascotEnabled,
                        onBootAnimChange = viewModel::setBootAnimationEnabled,
                        onMuseEyeTrackingChange = viewModel::setMuseEyeTracking,
                        onMuseBlinkChange = viewModel::setMuseBlink,
                        onReduceMotionChange = viewModel::setReduceMotionOverride,
                        onAnimationSpeedChange = viewModel::setAnimationSpeed,
                        onHapticsChange = viewModel::setHapticsEnabled,
                        onClearCache = viewModel::clearIconCache,
                        onResetCustomization = viewModel::resetAllCustomization,
                        onCheckUpdates = viewModel::checkForUpdates,
                    )
                }

                // Direct Icons Management Hub (opened from Settings -> Icons)
                composable(ExtraRoutes.ICONS) {
                    IconLibraryScreen(
                        customStyles = customStyles,
                        mascotEnabled = settings.mascotEnabled,
                        onBack = { navController.popBackStack() },
                        onCreateNew = {
                            viewModel.clearEditor()
                            openEditorRoute()
                        },
                        onEditIcon = { style ->
                            viewModel.openEditorForStyle(style)
                            openEditorRoute()
                        },
                        onToggleFavorite = viewModel::toggleIconFavorite,
                        onDuplicateIcon = viewModel::duplicateIcon,
                        onRenameIcon = viewModel::renameIcon,
                        onSetCategory = viewModel::setIconCategory,
                        onDeleteIcons = viewModel::deleteIcons,
                        onExportSelectedApk = { selected ->
                            viewModel.exportStandaloneApk("Selected Pebble Icons", "1.0.0", selected)
                            navigateToTab(NavTab.APPLY)
                        },
                        onExportCompleteApk = {
                            viewModel.exportStandaloneApk("My Pebble Pack", "1.0.0", customStyles)
                            navigateToTab(NavTab.APPLY)
                        },
                    )
                }

                composable(ExtraRoutes.WALLPAPERS) {
                    WallpaperStudioScreen(
                        settings = settings,
                        customWallpapers = uiState.customWallpapers,
                        mascotEnabled = settings.mascotEnabled,
                        onBack = { navController.popBackStack() },
                        onImportWallpaper = { wallpaperImportLauncher.launch("image/*") },
                        onToggleFavorite = viewModel::toggleWallpaperFavorite,
                        onAppliedWallpaper = viewModel::onWallpaperApplied,
                    )
                }

                composable(ExtraRoutes.HOME_SETTINGS) {
                    HomeScreenSettingsScreen(
                        settings = settings,
                        packs = uiState.packs,
                        onBack = { navController.popBackStack() },
                        onIconSizeChange = viewModel::setHomeIconSize,
                        onShowLabelsChange = viewModel::setHomeShowLabels,
                        onShapeChange = viewModel::setHomeDefaultShape,
                        onSelectedPackChange = viewModel::setHomeSelectedPack,
                        onOpenIcons = { navigateToExtra(ExtraRoutes.ICONS) },
                        onOpenWallpapers = { navigateToExtra(ExtraRoutes.WALLPAPERS) },
                    )
                }

                composable(ExtraRoutes.LOCK_SETTINGS) {
                    LockScreenSettingsScreen(
                        settings = settings,
                        onBack = { navController.popBackStack() },
                        onClockStyleChange = viewModel::setLockClockStyle,
                        onClockColorChange = viewModel::setLockClockColor,
                        onClockScaleChange = viewModel::setLockClockScale,
                        onOpenWallpapers = { navigateToExtra(ExtraRoutes.WALLPAPERS) },
                    )
                }

                composable(ExtraRoutes.LAUNCHER_SETTINGS) {
                    LauncherSettingsScreen(
                        settings = settings,
                        launchers = uiState.launchers,
                        mascotEnabled = settings.mascotEnabled,
                        onBack = { navController.popBackStack() },
                        onSelectPreferred = viewModel::setDefaultLauncher,
                        onApplyToLauncher = viewModel::applyToLauncher,
                    )
                }
            }

            // Floating Bottom Pill Navigation
            if (!uiState.bootVisible && !uiState.isExiting) {
                FloatingPillNavBar(
                    currentRoute = when (currentRoute) {
                        ExtraRoutes.ICONS, ExtraRoutes.WALLPAPERS, ExtraRoutes.HOME_SETTINGS,
                        ExtraRoutes.LOCK_SETTINGS, ExtraRoutes.LAUNCHER_SETTINGS -> NavTab.SETTINGS.route
                        else -> currentRoute
                    },
                    onSelect = ::navigateToTab,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            // Transient Toast Pill
            AnimatedVisibility(
                visible = uiState.toastMessage != null && !uiState.bootVisible && !uiState.isExiting,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 112.dp, start = 24.dp, end = 24.dp),
            ) {
                val colors = PebbleTheme.colors
                Surface(
                    shape = FullPillShape,
                    color = colors.inverseSurface,
                    contentColor = colors.inverseOnSurface,
                    modifier = Modifier.pebbleShadow(14.dp, FullPillShape),
                ) {
                    Text(
                        text = uiState.toastMessage.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }
            }

            BootSplashOverlay(
                visible = uiState.bootVisible,
                progress = uiState.bootProgress,
                statusText = uiState.bootStatus,
                mascotEnabled = settings.mascotEnabled,
                onSkip = viewModel::skipBoot,
            )

            ExitGoodbyeOverlay(
                visible = uiState.isExiting,
                mascotEnabled = settings.mascotEnabled,
            )
        }
    }
}
