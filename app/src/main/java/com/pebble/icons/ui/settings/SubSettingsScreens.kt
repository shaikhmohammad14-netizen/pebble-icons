package com.pebble.icons.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pebble.icons.data.PackEntity
import com.pebble.icons.data.UserSettings
import com.pebble.icons.export.DetectedLauncher
import com.pebble.icons.ui.components.FloatingTopBar
import com.pebble.icons.ui.components.FullPillShape
import com.pebble.icons.ui.components.MediumCardShape
import com.pebble.icons.ui.components.MuseMascot
import com.pebble.icons.ui.components.MuseState
import com.pebble.icons.ui.components.PebbleCard
import com.pebble.icons.ui.components.PillButton
import com.pebble.icons.ui.components.PillChip
import com.pebble.icons.ui.components.PillIconButton
import com.pebble.icons.ui.components.PillSlider
import com.pebble.icons.ui.components.SectionHeader
import com.pebble.icons.ui.components.SoftCardShape
import com.pebble.icons.ui.theme.MonoSmStyle
import com.pebble.icons.ui.theme.PebbleSpacing
import com.pebble.icons.ui.theme.PebbleTheme

@Composable
fun HomeScreenSettingsScreen(
    settings: UserSettings,
    packs: List<PackEntity>,
    onBack: () -> Unit,
    onIconSizeChange: (Int) -> Unit,
    onShowLabelsChange: (Boolean) -> Unit,
    onShapeChange: (String) -> Unit,
    onSelectedPackChange: (String) -> Unit,
    onOpenIcons: () -> Unit,
    onOpenWallpapers: () -> Unit,
) {
    val colors = PebbleTheme.colors
    val shapes = listOf("PEBBLE" to "Pebble", "ROUNDED" to "Rounded", "CIRCLE" to "Circle", "TEARDROP" to "Teardrop", "ORIGINAL" to "Original")

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 96.dp, bottom = 128.dp, start = PebbleSpacing.PageMargin, end = PebbleSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    SectionHeader("Live Icon Preview")
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val radius = when (settings.homeDefaultShape) {
                            "CIRCLE" -> 50
                            "ROUNDED" -> 20
                            "TEARDROP" -> 36
                            else -> 28
                        }
                        listOf(
                            Color(0xFF2563EB) to "Cam",
                            Color(0xFFC8297D) to "Music",
                            Color(0xFFFEA619) to "Notes",
                            Color(0xFF15803D) to "Maps",
                        ).forEach { (bg, lbl) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(settings.homeIconSizeDp.dp)
                                        .clip(RoundedCornerShape(radius))
                                        .background(Brush.linearGradient(listOf(bg, bg.copy(alpha = 0.72f)))),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(lbl.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                }
                                if (settings.homeShowLabels) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(lbl, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    SectionHeader("Home Screen Icons")
                    Spacer(Modifier.height(10.dp))
                    PillSlider(
                        label = "Icon Size (Preview & Export Default)",
                        valueText = "${settings.homeIconSizeDp} dp",
                        value = settings.homeIconSizeDp.toFloat(),
                        onValueChange = { onIconSizeChange(it.toInt()) },
                        valueRange = 44f..72f,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show Icon Labels", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text("Used in Pebble mock previews (launcher controls live desktop labels)", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                        Switch(checked = settings.homeShowLabels, onCheckedChange = onShowLabelsChange)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Default Icon Shape", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        shapes.forEach { (key, label) ->
                            PillChip(label, settings.homeDefaultShape == key, { onShapeChange(key) })
                        }
                    }
                }
            }

            if (packs.isNotEmpty()) {
                item {
                    PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                        SectionHeader("Active Icon Pack")
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            packs.forEach { p ->
                                PillChip(p.name, settings.homeSelectedPackId == p.packId, { onSelectedPackChange(p.packId) })
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    PillButton("Customize Icons", onClick = onOpenIcons, modifier = Modifier.weight(1f))
                    PillButton(
                        "Home Wallpaper",
                        icon = Icons.Rounded.Wallpaper,
                        onClick = onOpenWallpapers,
                        containerColor = colors.surfaceContainer,
                        contentColor = colors.onSurface,
                        elevation = 0.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                HonestCompatCard(
                    "Note: Android does not let third-party apps force live home screen grid size or icon label visibility inside OriginOS / Pixel Launcher. These preferences style Pebble's icons, mock previews, and exported packs; adjust desktop grid size inside your launcher settings where supported.",
                )
            }
        }

        FloatingTopBar(
            title = "Home Screen",
            leadingIcon = Icons.Rounded.Home,
            leadingContainerColor = colors.primary,
            leadingContentColor = colors.onPrimary,
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            PillIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack, size = 38.dp)
        }
    }
}

@Composable
fun LockScreenSettingsScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onClockStyleChange: (String) -> Unit,
    onClockColorChange: (Long) -> Unit,
    onClockScaleChange: (Float) -> Unit,
    onOpenWallpapers: () -> Unit,
) {
    val colors = PebbleTheme.colors
    val styles = listOf("PILL" to "Pebble Pill", "STACK" to "Minimal Stack", "GLASS" to "Glass Bold", "SERIF" to "Classic Serif")
    val tintSwatches = listOf(0xFFFFFFFFL, 0xFFB4C5FFL, 0xFFFFC168L, 0xFFFFA6C8L, 0xFF5CE18EL, 0xFF191B23L)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 96.dp, bottom = 128.dp, start = PebbleSpacing.PageMargin, end = PebbleSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                // Live Lock Screen Clock Preview Card
                Surface(
                    shape = SoftCardShape,
                    color = Color(0xFF0E1324),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF1A254B), Color(0xFF0E1324), Color(0xFF28163A)),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        val tint = Color(settings.lockClockColorHex.toInt())
                        val sc = settings.lockClockScale
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("WED, DEC 30", style = MonoSmStyle, color = tint.copy(alpha = 0.78f))
                            Spacer(Modifier.height(6.dp))
                            when (settings.lockClockStyle) {
                                "PILL" -> Surface(
                                    shape = FullPillShape,
                                    color = tint.copy(alpha = 0.16f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
                                ) {
                                    Text(
                                        "09:41",
                                        fontSize = (44f * sc).sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = tint,
                                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                                    )
                                }
                                "STACK" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("09", fontSize = (48f * sc).sp, fontWeight = FontWeight.Bold, color = tint, lineHeight = (46f * sc).sp)
                                    Text("41", fontSize = (48f * sc).sp, fontWeight = FontWeight.Light, color = tint.copy(alpha = 0.85f), lineHeight = (46f * sc).sp)
                                }
                                "SERIF" -> Text(
                                    "09:41",
                                    fontSize = (54f * sc).sp,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tint,
                                )
                                else -> Text(
                                    "09:41",
                                    fontSize = (54f * sc).sp,
                                    fontWeight = FontWeight.Black,
                                    color = tint,
                                )
                            }
                        }
                    }
                }
            }

            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    SectionHeader("Clock Style Preview")
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        styles.forEach { (key, label) ->
                            PillChip(label, settings.lockClockStyle == key, { onClockStyleChange(key) })
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Clock Color", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        tintSwatches.forEach { hex ->
                            val sel = settings.lockClockColorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex.toInt()))
                                    .border(if (sel) 3.dp else 1.dp, if (sel) colors.primary else colors.outlineVariant, CircleShape)
                                    .clickable { onClockColorChange(hex) },
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    PillSlider(
                        label = "Clock Scale",
                        valueText = "${(settings.lockClockScale * 100).toInt()}%",
                        value = settings.lockClockScale,
                        onValueChange = onClockScaleChange,
                        valueRange = 0.75f..1.35f,
                    )
                }
            }

            item {
                PillButton(
                    text = "Choose Lock Screen Wallpaper",
                    icon = Icons.Rounded.Wallpaper,
                    onClick = onOpenWallpapers,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                HonestCompatCard(
                    "Device compatibility: Lock screen wallpaper works directly on Android 8–16 (including OriginOS 7) via WallpaperManager. System lock screen clock typography is controlled by OriginOS Settings → Lock screen & wallpaper; use these previews to match your wallpaper tone and color palette.",
                )
            }
        }

        FloatingTopBar(
            title = "Lock Screen",
            leadingIcon = Icons.Rounded.Lock,
            leadingContainerColor = colors.secondaryContainer,
            leadingContentColor = colors.onSecondaryContainer,
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            PillIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack, size = 38.dp)
        }
    }
}

private data class SupportedLauncherSpec(
    val name: String,
    val packages: List<String>,
    val note: String,
)

private val SupportedLauncherDirectory = listOf(
    SupportedLauncherSpec("Lawnchair", listOf("app.lawnchair", "app.lawnchair.play", "app.lawnchair.nightly", "ch.deletescape.lawnchair.plah"), "Full Icon Pack API"),
    SupportedLauncherSpec("Nova Launcher", listOf("com.teslacoilsw.launcher"), "Direct apply intent"),
    SupportedLauncherSpec("Niagara Launcher", listOf("bitpit.launcher"), "Icon Pack API"),
    SupportedLauncherSpec("Smart Launcher", listOf("ginlemon.flowerfree", "ginlemon.flowerpro"), "Icon Pack API"),
    SupportedLauncherSpec("Action Launcher", listOf("com.actionlauncher.playstore"), "Icon Pack API"),
    SupportedLauncherSpec("Hyperion", listOf("projekt.launcher"), "Icon Pack API"),
    SupportedLauncherSpec("Apex Launcher", listOf("com.anddoes.launcher"), "Icon Pack API"),
)

@Composable
fun LauncherSettingsScreen(
    settings: UserSettings,
    launchers: List<DetectedLauncher>,
    mascotEnabled: Boolean,
    onBack: () -> Unit,
    onSelectPreferred: (String) -> Unit,
    onApplyToLauncher: (DetectedLauncher) -> Unit,
) {
    val colors = PebbleTheme.colors
    // Explicitly filter out the generic OEM/system launcher from the selectable "Preferred" list
    // per user request ("REMOVE the confusing System Home Screen option").
    val compatibleInstalled = launchers.filter { it.supportsIconPackApi }
    val defaultLauncher = launchers.firstOrNull { it.isDefault }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 96.dp, bottom = 128.dp, start = PebbleSpacing.PageMargin, end = PebbleSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        MuseMascot(
                            state = if (compatibleInstalled.isNotEmpty()) MuseState.HAPPY else MuseState.THINK,
                            size = 64.dp,
                            enabled = mascotEnabled,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Current Default Launcher", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                            Text(
                                defaultLauncher?.label ?: "Unknown",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                if (defaultLauncher?.supportsIconPackApi == true) "Supports third-party icon packs"
                                else "Install a compatible launcher below or use Pinned Shortcuts",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    SectionHeader("Installed Compatible Launchers")
                    Spacer(Modifier.height(10.dp))
                    if (compatibleInstalled.isEmpty()) {
                        Text(
                            "No Icon Pack API launchers (Lawnchair, Nova, Niagara, Smart Launcher, etc.) are installed yet. You can still pin custom-icon shortcuts straight to your home screen from Apply.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            compatibleInstalled.forEach { launcher ->
                                val selected = settings.defaultLauncherPackage == launcher.packageName
                                Surface(
                                    shape = MediumCardShape,
                                    color = if (selected) colors.primary.copy(alpha = if (colors.isDark) 0.22f else 0.10f) else colors.surfaceContainerLow,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) colors.primary else colors.glassBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MediumCardShape)
                                        .clickable { onSelectPreferred(launcher.packageName) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(launcher.label, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                                                if (selected) {
                                                    Icon(Icons.Rounded.CheckCircle, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            Text(launcher.packageName, style = MonoSmStyle, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        PillButton(
                                            text = "Apply",
                                            onClick = { onApplyToLauncher(launcher) },
                                            containerColor = if (selected) colors.primary else colors.surfaceContainer,
                                            contentColor = if (selected) colors.onPrimary else colors.onSurface,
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

            item {
                PebbleCard(shape = SoftCardShape, elevation = 10.dp) {
                    SectionHeader("Supported Launchers")
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SupportedLauncherDirectory.forEach { spec ->
                            val isInstalled = launchers.any { it.packageName in spec.packages }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(spec.name, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                                    Text(spec.note, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                                }
                                Surface(
                                    shape = FullPillShape,
                                    color = if (isInstalled) colors.success.copy(alpha = 0.16f) else colors.surfaceContainer,
                                ) {
                                    Text(
                                        if (isInstalled) "Installed" else "Not installed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isInstalled) colors.success else colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                HonestCompatCard(
                    "Troubleshooting:\n1. Export your icons as a standalone APK from Apply → Export APK, then install it.\n2. Open Lawnchair / Nova / Niagara → Settings → Icon Pack and pick your installed Pebble pack.\n3. If icons look stale after updating, restart the launcher or clear its icon cache.\n4. On OriginOS default launcher, use Pin Shortcut from Apply.",
                )
            }
        }

        FloatingTopBar(
            title = "Preferred Launcher",
            leadingIcon = Icons.Rounded.RocketLaunch,
            leadingContainerColor = colors.primary,
            leadingContentColor = colors.onPrimary,
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            PillIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack, size = 38.dp)
        }
    }
}

@Composable
private fun HonestCompatCard(text: String) {
    val colors = PebbleTheme.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.glassBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(Icons.Rounded.Info, null, tint = colors.primary, modifier = Modifier.size(18.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
    }
}
