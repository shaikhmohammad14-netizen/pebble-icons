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
import com.pebble.icons.ui.packs.PacksScreen
import com.pebble.icons.ui.settings.SettingsScreen
import com.pebble.icons.ui.theme.PebbleIconsTheme
import com.pebble.icons.ui.theme.PebbleTheme
import kotlinx.coroutines.delay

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
    val zipImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importZipPack(uri)
    }

    val imageImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) viewModel.importSourceImageForEditor(uri)
    }

    val pebbleImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importPebbleOrBackup(uri)
    }

    val backupCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.writeBackupToUri(uri)
    }

    // Back press on Home plays Pebb goodbye animation then exits cleanly.
    BackHandler(enabled = currentRoute == NavTab.HOME.route && !uiState.bootVisible && !uiState.isExiting) {
        viewModel.triggerExit(onFinishApp)
    }

    // Auto-dismiss transient toast pills
    LaunchedEffect(uiState.toastMessage) {
        if (uiState.toastMessage != null) {
            delay(2800L)
            viewModel.dismissToast()
        }
    }

    fun navigateToTab(tab: NavTab) {
        if (currentRoute == tab.route) return
        navController.navigate(tab.route) {
            popUpTo(NavTab.HOME.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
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
                            val match = uiState.installedApps.firstOrNull { it.packageName == style.packageName }
                            if (match != null) {
                                viewModel.openEditorForApp(match)
                                navigateToTab(NavTab.CREATE)
                            }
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
                            navigateToTab(NavTab.CREATE)
                        },
                        onEditUnmatchedApp = { appInfo ->
                            viewModel.openEditorForApp(appInfo)
                            navigateToTab(NavTab.CREATE)
                        },
                    )
                }

                composable(NavTab.CREATE.route) {
                    IconEditorScreen(
                        uiState = uiState,
                        savedSwatches = settings.savedSwatches,
                        resolveSourceBitmap = viewModel::resolveSourceBitmap,
                        onBack = { navigateToTab(NavTab.HOME) },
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
                        onSave = viewModel::saveEditorIcon,
                        onBatchApply = viewModel::batchApplyCurrentStyle,
                    )
                }

                composable(NavTab.APPLY.route) {
                    ApplyScreen(
                        uiState = uiState,
                        customStyles = customStyles,
                        mascotEnabled = settings.mascotEnabled,
                        onApplyToLauncher = viewModel::applyToLauncher,
                        onPinShortcut = viewModel::pinShortcut,
                        onExportZip = viewModel::exportIconPackZip,
                        onSharePebble = viewModel::sharePebbleRecipes,
                        onImportPebble = { pebbleImportLauncher.launch(arrayOf("application/json", "*/*")) },
                        onBackup = { backupCreateLauncher.launch("pebble_backup.pebble") },
                        onRestore = { pebbleImportLauncher.launch(arrayOf("application/json", "*/*")) },
                    )
                }

                composable(NavTab.SETTINGS.route) {
                    SettingsScreen(
                        settings = settings,
                        launchers = uiState.launchers,
                        onThemeModeChange = viewModel::setThemeMode,
                        onAccentTintChange = viewModel::setAccentTint,
                        onMascotEnabledChange = viewModel::setMascotEnabled,
                        onBootAnimChange = viewModel::setBootAnimationEnabled,
                        onAnimationSpeedChange = viewModel::setAnimationSpeed,
                        onHapticsChange = viewModel::setHapticsEnabled,
                        onDefaultLauncherChange = viewModel::setDefaultLauncher,
                        onClearCache = viewModel::clearIconCache,
                    )
                }
            }

            // Floating Bottom Pill Navigation
            if (!uiState.bootVisible && !uiState.isExiting) {
                FloatingPillNavBar(
                    currentRoute = currentRoute,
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

            // Boot Splash Overlay (Pebb drop + wave + real loading progress pill)
            BootSplashOverlay(
                visible = uiState.bootVisible,
                progress = uiState.bootProgress,
                statusText = uiState.bootStatus,
                mascotEnabled = settings.mascotEnabled,
                onSkip = viewModel::skipBoot,
            )

            // Goodbye Exit Overlay
            ExitGoodbyeOverlay(
                visible = uiState.isExiting,
                mascotEnabled = settings.mascotEnabled,
            )
        }
    }
}
