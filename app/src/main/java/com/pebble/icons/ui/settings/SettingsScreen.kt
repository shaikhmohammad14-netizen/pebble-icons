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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pebble.icons.data.UserSettings
import com.pebble.icons.export.DetectedLauncher
import com.pebble.icons.ui.components.FloatingTopBar
import com.pebble.icons.ui.components.FullPillShape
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
    launchers: List<DetectedLauncher>,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentTintChange: (AccentTint) -> Unit,
    onMascotEnabledChange: (Boolean) -> Unit,
    onBootAnimChange: (Boolean) -> Unit,
    onAnimationSpeedChange: (Float) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onDefaultLauncherChange: (String) -> Unit,
    onClearCache: () -> Unit,
) {
    val colors = PebbleTheme.colors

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
            // Appearance
            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    SectionHeader(title = "Appearance")
                    Spacer(Modifier.height(12.dp))
                    Text("Theme Mode", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            PillChip(
                                text = mode.label,
                                selected = settings.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Accent Tint", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AccentTint.entries.forEach { tint ->
                            val selected = settings.accentTint == tint
                            val swatch = if (colors.isDark) tint.darkPrimary else tint.lightPrimary
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            if (selected) 3.dp else 1.dp,
                                            if (selected) colors.onSurface else colors.outlineVariant,
                                            CircleShape,
                                        )
                                        .clickable { onAccentTintChange(tint) },
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(tint.label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Mascot & Motion
            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    SectionHeader(title = "Pebb & Motion")
                    Spacer(Modifier.height(8.dp))
                    SettingSwitchRow(
                        title = "Show Pebb Mascot",
                        subtitle = "Replace with static studio logo when off",
                        checked = settings.mascotEnabled,
                        onCheckedChange = onMascotEnabledChange,
                    )
                    SettingSwitchRow(
                        title = "Boot & Exit Animation",
                        subtitle = "Pebb wave splash on cold open and goodbye on exit",
                        checked = settings.bootAnimationEnabled,
                        onCheckedChange = onBootAnimChange,
                    )
                    SettingSwitchRow(
                        title = "Haptic Feedback",
                        subtitle = "Gentle tactile pulse on pill taps",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = onHapticsChange,
                    )
                    Spacer(Modifier.height(8.dp))
                    PillSlider(
                        label = "Animation Speed",
                        valueText = "${String.format("%.1f", settings.animationSpeed)}×",
                        value = settings.animationSpeed,
                        onValueChange = onAnimationSpeedChange,
                        valueRange = 0.5f..2.0f,
                    )
                }
            }

            // Default Launcher
            if (launchers.isNotEmpty()) {
                item {
                    PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                        SectionHeader(title = "Preferred Launcher")
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            launchers.forEach { launcher ->
                                val selected = settings.defaultLauncherPackage == launcher.packageName ||
                                    (settings.defaultLauncherPackage.isBlank() && launcher.isDefault)
                                Surface(
                                    shape = FullPillShape,
                                    color = if (selected) colors.primary.copy(alpha = 0.14f) else colors.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(FullPillShape)
                                        .clickable { onDefaultLauncherChange(launcher.packageName) },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(launcher.label, style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                                        Text(
                                            if (selected) "Selected" else "Choose",
                                            style = MonoSmStyle,
                                            color = if (selected) colors.primary else colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Storage & Cache
            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    SectionHeader(title = "Storage")
                    Spacer(Modifier.height(10.dp))
                    PillButton(
                        text = "Clear Icon Cache",
                        icon = Icons.Rounded.DeleteSweep,
                        onClick = onClearCache,
                        containerColor = colors.surfaceContainer,
                        contentColor = colors.onSurface,
                        elevation = 0.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // About & Licenses
            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colors.primary,
                        )
                        Text("About Pebble Icons", style = MaterialTheme.typography.headlineMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Version 1.0.0 · Personal Offline Studio", style = MonoSmStyle, color = colors.primary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Ad-free, fully offline, zero tracking, no accounts. Fonts: Plus Jakarta Sans, Rubik, Red Hat Mono (SIL OFL 1.1). Built with Kotlin, Jetpack Compose, Material 3, Room, and DataStore.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Note: On-device installable icon-pack APK building is out of scope for v1; export Icon Pack API .zip archives or pin shortcuts directly.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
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
