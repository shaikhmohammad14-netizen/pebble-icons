package com.pebble.icons.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class PebbleMotionConfig(
    val reduceMotion: Boolean = false,
    val speedMultiplier: Float = 1.0f,
    val hapticsEnabled: Boolean = true,
    val museEyeTracking: Boolean = true,
    val museBlink: Boolean = true,
) {
    fun duration(baseMs: Int): Int =
        if (reduceMotion) 90 else (baseMs / speedMultiplier.coerceIn(0.4f, 2.5f)).toInt().coerceAtLeast(60)
}

object PebbleSpacing {
    val GutterXs = 4.dp
    val GutterSm = 8.dp
    val GutterMd = 12.dp
    val GutterLg = 16.dp
    val GutterXl = 24.dp
    val Section = 28.dp
    val PageMargin = 20.dp
}

val PebbleShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

val LocalPebbleColors = staticCompositionLocalOf { LightPebbleColors }
val LocalPebbleMotion = staticCompositionLocalOf { PebbleMotionConfig() }

object PebbleTheme {
    val colors: PebbleColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPebbleColors.current

    val motion: PebbleMotionConfig
        @Composable
        @ReadOnlyComposable
        get() = LocalPebbleMotion.current
}

@Composable
fun PebbleIconsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentTint: AccentTint = AccentTint.COBALT,
    animationSpeed: Float = 1.0f,
    hapticsEnabled: Boolean = true,
    reduceMotionOverride: Boolean = false,
    museEyeTracking: Boolean = true,
    museBlink: Boolean = true,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val systemReduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    val colors = remember(useDark, accentTint) {
        (if (useDark) DarkPebbleColors else LightPebbleColors).withAccent(accentTint)
    }
    val motion = remember(systemReduceMotion, reduceMotionOverride, animationSpeed, hapticsEnabled, museEyeTracking, museBlink) {
        PebbleMotionConfig(
            reduceMotion = systemReduceMotion || reduceMotionOverride,
            speedMultiplier = animationSpeed,
            hapticsEnabled = hapticsEnabled,
            museEyeTracking = museEyeTracking,
            museBlink = museBlink,
        )
    }

    CompositionLocalProvider(
        LocalPebbleColors provides colors,
        LocalPebbleMotion provides motion,
    ) {
        MaterialTheme(
            colorScheme = colors.toMaterialColorScheme(),
            typography = PebbleTypography,
            shapes = PebbleShapes,
            content = content,
        )
    }
}
