package com.pebble.icons.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.pebble.icons.BuildConfig
import com.pebble.icons.data.UserSettings
import com.pebble.icons.ui.components.FloatingTopBar
import com.pebble.icons.ui.components.FullPillShape
import com.pebble.icons.ui.components.MediumCardShape
import com.pebble.icons.ui.components.MuseMascot
import com.pebble.icons.ui.components.MuseState
import com.pebble.icons.ui.components.PebbleCard
import com.pebble.icons.ui.components.PillButton
import com.pebble.icons.ui.components.PillChip
import com.pebble.icons.ui.components.PillSlider
import com.pebble.icons.ui.components.SectionHeader
import com.pebble.icons.ui.components.SoftCardShape
import com.pebble.icons.ui.theme.AccentTint
import com.pebble.icons.ui.theme.MonoSmStyle
import com.pebble.icons.ui.theme.PebbleSpacing
import com.pebble.icons.ui.theme.PebbleTheme
import com.pebble.icons.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    settings: UserSettings,
    savedIconCount: Int,
    storageUsageMb: Float,
    checkingUpdate: Boolean,
    updateStatusMessage: String?,
    onOpenIcons: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenLockSettings: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenLauncherSettings: () -> Unit,
    onOpenApplyExport: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentTintChange: (AccentTint) -> Unit,
    onMascotEnabledChange: (Boolean) -> Unit,
    onBootAnimChange: (Boolean) -> Unit,
    onMuseEyeTrackingChange: (Boolean) -> Unit,
    onMuseBlinkChange: (Boolean) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    onAnimationSpeedChange: (Float) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onResetCustomization: () -> Unit,
    onCheckUpdates: () -> Unit,
) {
    val colors = PebbleTheme.colors
    var showResetDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 96.dp, bottom = 132.dp, start = PebbleSpacing.PageMargin, end = PebbleSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // DIRECT ICONS ACCESS (prominent card inside Settings!)
            item {
                PebbleCard(shape = SoftCardShape, elevation = 12.dp, onClick = onOpenIcons) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        MuseMascot(MuseState.IDLE, size = 60.dp, enabled = settings.mascotEnabled)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Icons", style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                            Text(
                                "Manage all $savedIconCount custom icons, categories, duplicates & APK export",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = colors.primary)
                    }
                }
            }

            // Personalization Categories: Home Screen, Lock Screen, Wallpaper, Preferred Launcher
            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    SectionHeader("Personalization")
                    Spacer(Modifier.height(10.dp))
                    SettingsNavRow("Home Screen", "Icon size, labels, shape & active pack", Icons.Rounded.Home, colors.primary, onOpenHomeSettings)
                    SettingsNavRow("Lock Screen", "Clock style previews, tint & compatibility", Icons.Rounded.Lock, colors.secondary, onOpenLockSettings)
                    SettingsNavRow("Wallpaper", "Browse, import, crop & set Home / Lock", Icons.Rounded.Wallpaper, colors.tertiary, onOpenWallpapers)
                    SettingsNavRow("Preferred Launcher", "Compatible launchers, apply & troubleshooting", Icons.Rounded.RocketLaunch, colors.success, onOpenLauncherSettings)
                }
            }

            // Appearance (Light / Dark / System + Accent)
            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    SectionHeader("Appearance")
                    Spacer(Modifier.height(10.dp))
                    Text("Theme Mode", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            PillChip(mode.label, settings.themeMode == mode, { onThemeModeChange(mode) })
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Accent Tint", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AccentTint.entries.forEach { tint ->
                            val selected = settings.accentTint == tint
                            val swatch = if (colors.isDark) tint.darkPrimary else tint.lightPrimary
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(if (selected) 3.dp else 1.dp, if (selected) colors.onSurface else colors.outlineVariant, CircleShape)
                                        .clickable { onAccentTintChange(tint) },
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(tint.label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // MUSE Mascot, Motion & Accessibility
            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AccessibilityNew, null, tint = colors.primary)
                        Text("MUSE, Motion & Accessibility", style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                    }
                    Spacer(Modifier.height(8.dp))
                    SettingSwitchRow("Show 3D MUSE Mascot", "Replaces with static logo when turned off", settings.mascotEnabled, onMascotEnabledChange)
                    SettingSwitchRow("Natural Blinking", "Subtle periodic blinks when idle", settings.museBlinkEnabled, onMuseBlinkChange)
                    SettingSwitchRow("Touch Eye Tracking", "MUSE subtly tracks gestures near her", settings.museEyeTrackingEnabled, onMuseEyeTrackingChange)
                    SettingSwitchRow("Boot & Exit Animations", "Splash wave on open and goodbye on exit", settings.bootAnimationEnabled, onBootAnimChange)
                    SettingSwitchRow("Reduce Motion", "Force calm fades regardless of system setting", settings.reduceMotionOverride, onReduceMotionChange)
                    SettingSwitchRow("Haptic Feedback", "Gentle tactile pulse on pill controls", settings.hapticsEnabled, onHapticsChange)
                    Spacer(Modifier.height(6.dp))
                    PillSlider(
                        label = "Animation Speed",
                        valueText = "${String.format("%.1f", settings.animationSpeed)}×",
                        value = settings.animationSpeed,
                        onValueChange = onAnimationSpeedChange,
                        valueRange = 0.5f..2.0f,
                    )
                }
            }

            // Storage, Export & Reset
            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    SectionHeader("Storage & Data")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "App assets & exports: ${String.format("%.1f", storageUsageMb)} MB",
                        style = MonoSmStyle,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PillButton(
                            text = "Clear Cache",
                            icon = Icons.Rounded.DeleteSweep,
                            onClick = onClearCache,
                            containerColor = colors.surfaceContainer,
                            contentColor = colors.onSurface,
                            elevation = 0.dp,
                            modifier = Modifier.weight(1f),
                        )
                        PillButton(
                            text = "Import / Export",
                            icon = Icons.Rounded.RocketLaunch,
                            onClick = onOpenApplyExport,
                            containerColor = colors.surfaceContainer,
                            contentColor = colors.primary,
                            elevation = 0.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        text = "Reset All Customization",
                        icon = Icons.Rounded.RestartAlt,
                        onClick = { showResetDialog = true },
                        containerColor = colors.errorContainer.copy(alpha = 0.72f),
                        contentColor = colors.error,
                        elevation = 0.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Privacy, Updates & About
            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.PrivacyTip, null, tint = colors.success)
                        Text("Privacy & About Pebble", style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", style = MonoSmStyle, color = colors.primary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "No ads, no analytics, no accounts. All icons, wallpapers, and APK exports stay locally on your phone. Network is used only if you tap Check for Updates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    PillButton(
                        text = if (checkingUpdate) "Checking…" else "Check for Updates",
                        icon = Icons.Rounded.SystemUpdate,
                        enabled = !checkingUpdate,
                        onClick = onCheckUpdates,
                        containerColor = colors.surfaceContainer,
                        contentColor = colors.onSurface,
                        elevation = 0.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (!updateStatusMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(updateStatusMessage, style = MonoSmStyle, color = colors.primary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Info, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Text("Fonts: Plus Jakarta Sans, Rubik, Red Hat Mono (SIL OFL 1.1)", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                }
            }
        }

        FloatingTopBar(
            title = "Settings",
            leadingIcon = Icons.Rounded.Settings,
            leadingContainerColor = colors.primary,
            leadingContentColor = colors.onPrimary,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = colors.surfaceContainerLowest,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant,
            title = { Text("Reset Customization?") },
            text = { Text("Clears all saved icon styles, rendered PNGs, and Home/Lock customization preferences. Installed apps and packs are untouched.") },
            confirmButton = {
                TextButton(onClick = { showResetDialog = false; onResetCustomization() }) {
                    Text("Reset", color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
) {
    val colors = PebbleTheme.colors
    Surface(
        shape = MediumCardShape,
        color = colors.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.glassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(MediumCardShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(iconTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, maxLines = 1)
                }
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = PebbleTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
