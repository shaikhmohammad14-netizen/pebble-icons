package com.pebble.icons.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pebble.icons.ui.theme.AccentTint
import com.pebble.icons.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.pebbleDataStore: DataStore<Preferences> by preferencesDataStore(name = "pebble_settings")

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentTint: AccentTint = AccentTint.COBALT,
    val mascotEnabled: Boolean = true,
    val bootAnimationEnabled: Boolean = true,
    val animationSpeed: Float = 1.0f,
    val hapticsEnabled: Boolean = true,
    val defaultLauncherPackage: String = "",
    val packPriorityOrder: List<String> = emptyList(),
    val savedSwatches: List<Long> = listOf(
        0xFF2563EBL,
        0xFFFEA619L,
        0xFFC8297DL,
        0xFF15803DL,
        0xFF2E3039L,
        0xFF7C3AEDL,
    ),
    // Home Screen category
    val homeIconSizeDp: Int = 56,
    val homeShowLabels: Boolean = true,
    val homeDefaultShape: String = "PEBBLE",
    val homeSelectedPackId: String = "",
    // Lock Screen category
    val lockClockStyle: String = "PILL", // PILL, STACK, GLASS, SERIF
    val lockClockColorHex: Long = 0xFFFFFFFFL,
    val lockClockScale: Float = 1.0f,
    // Wallpaper category
    val favoriteWallpapers: Set<String> = emptySet(),
    val recentWallpapers: List<String> = emptyList(),
    val lastHomeWallpaperId: String = "",
    val lastLockWallpaperId: String = "",
    // Accessibility & MUSE controls
    val reduceMotionOverride: Boolean = false,
    val museEyeTrackingEnabled: Boolean = true,
    val museBlinkEnabled: Boolean = true,
    // Update check
    val lastCheckedUpdateMs: Long = 0L,
    val latestAvailableVersion: String = "",
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_TINT = stringPreferencesKey("accent_tint")
        val MASCOT_ENABLED = booleanPreferencesKey("mascot_enabled")
        val BOOT_ANIM_ENABLED = booleanPreferencesKey("boot_anim_enabled")
        val ANIM_SPEED = floatPreferencesKey("anim_speed")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DEFAULT_LAUNCHER = stringPreferencesKey("default_launcher")
        val PACK_PRIORITY = stringPreferencesKey("pack_priority")
        val SAVED_SWATCHES = stringPreferencesKey("saved_swatches")

        val HOME_ICON_SIZE = intPreferencesKey("home_icon_size")
        val HOME_SHOW_LABELS = booleanPreferencesKey("home_show_labels")
        val HOME_DEFAULT_SHAPE = stringPreferencesKey("home_default_shape")
        val HOME_SELECTED_PACK = stringPreferencesKey("home_selected_pack")

        val LOCK_CLOCK_STYLE = stringPreferencesKey("lock_clock_style")
        val LOCK_CLOCK_COLOR = longPreferencesKey("lock_clock_color")
        val LOCK_CLOCK_SCALE = floatPreferencesKey("lock_clock_scale")

        val FAV_WALLPAPERS = stringPreferencesKey("fav_wallpapers")
        val RECENT_WALLPAPERS = stringPreferencesKey("recent_wallpapers")
        val LAST_HOME_WP = stringPreferencesKey("last_home_wp")
        val LAST_LOCK_WP = stringPreferencesKey("last_lock_wp")

        val REDUCE_MOTION_OVERRIDE = booleanPreferencesKey("reduce_motion_override")
        val MUSE_EYE_TRACKING = booleanPreferencesKey("muse_eye_tracking")
        val MUSE_BLINK = booleanPreferencesKey("muse_blink")

        val LAST_UPDATE_CHECK = longPreferencesKey("last_update_check")
        val LATEST_VERSION = stringPreferencesKey("latest_version")
    }

    val settings: Flow<UserSettings> = context.pebbleDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM
        val accent = prefs[Keys.ACCENT_TINT]?.let { runCatching { AccentTint.valueOf(it) }.getOrNull() } ?: AccentTint.COBALT
        val priority = prefs[Keys.PACK_PRIORITY]?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
        val swatches = prefs[Keys.SAVED_SWATCHES]
            ?.split(",")
            ?.mapNotNull { it.trim().toLongOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?: UserSettings().savedSwatches
        UserSettings(
            themeMode = theme,
            accentTint = accent,
            mascotEnabled = prefs[Keys.MASCOT_ENABLED] ?: true,
            bootAnimationEnabled = prefs[Keys.BOOT_ANIM_ENABLED] ?: true,
            animationSpeed = prefs[Keys.ANIM_SPEED] ?: 1.0f,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            defaultLauncherPackage = prefs[Keys.DEFAULT_LAUNCHER] ?: "",
            packPriorityOrder = priority,
            savedSwatches = swatches,
            homeIconSizeDp = prefs[Keys.HOME_ICON_SIZE] ?: 56,
            homeShowLabels = prefs[Keys.HOME_SHOW_LABELS] ?: true,
            homeDefaultShape = prefs[Keys.HOME_DEFAULT_SHAPE] ?: "PEBBLE",
            homeSelectedPackId = prefs[Keys.HOME_SELECTED_PACK] ?: "",
            lockClockStyle = prefs[Keys.LOCK_CLOCK_STYLE] ?: "PILL",
            lockClockColorHex = prefs[Keys.LOCK_CLOCK_COLOR] ?: 0xFFFFFFFFL,
            lockClockScale = prefs[Keys.LOCK_CLOCK_SCALE] ?: 1.0f,
            favoriteWallpapers = prefs[Keys.FAV_WALLPAPERS]?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            recentWallpapers = prefs[Keys.RECENT_WALLPAPERS]?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
            lastHomeWallpaperId = prefs[Keys.LAST_HOME_WP] ?: "",
            lastLockWallpaperId = prefs[Keys.LAST_LOCK_WP] ?: "",
            reduceMotionOverride = prefs[Keys.REDUCE_MOTION_OVERRIDE] ?: false,
            museEyeTrackingEnabled = prefs[Keys.MUSE_EYE_TRACKING] ?: true,
            museBlinkEnabled = prefs[Keys.MUSE_BLINK] ?: true,
            lastCheckedUpdateMs = prefs[Keys.LAST_UPDATE_CHECK] ?: 0L,
            latestAvailableVersion = prefs[Keys.LATEST_VERSION] ?: "",
        )
    }

    suspend fun getSnapshot(): UserSettings = settings.first()

    suspend fun setThemeMode(mode: ThemeMode) { context.pebbleDataStore.edit { it[Keys.THEME_MODE] = mode.name } }
    suspend fun setAccentTint(accent: AccentTint) { context.pebbleDataStore.edit { it[Keys.ACCENT_TINT] = accent.name } }
    suspend fun setMascotEnabled(enabled: Boolean) { context.pebbleDataStore.edit { it[Keys.MASCOT_ENABLED] = enabled } }
    suspend fun setBootAnimationEnabled(enabled: Boolean) { context.pebbleDataStore.edit { it[Keys.BOOT_ANIM_ENABLED] = enabled } }
    suspend fun setAnimationSpeed(speed: Float) { context.pebbleDataStore.edit { it[Keys.ANIM_SPEED] = speed.coerceIn(0.5f, 2.0f) } }
    suspend fun setHapticsEnabled(enabled: Boolean) { context.pebbleDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled } }
    suspend fun setDefaultLauncher(pkg: String) { context.pebbleDataStore.edit { it[Keys.DEFAULT_LAUNCHER] = pkg } }
    suspend fun setPackPriorityOrder(order: List<String>) { context.pebbleDataStore.edit { it[Keys.PACK_PRIORITY] = order.joinToString(",") } }

    suspend fun setHomeIconSize(dp: Int) { context.pebbleDataStore.edit { it[Keys.HOME_ICON_SIZE] = dp.coerceIn(44, 72) } }
    suspend fun setHomeShowLabels(show: Boolean) { context.pebbleDataStore.edit { it[Keys.HOME_SHOW_LABELS] = show } }
    suspend fun setHomeDefaultShape(shape: String) { context.pebbleDataStore.edit { it[Keys.HOME_DEFAULT_SHAPE] = shape } }
    suspend fun setHomeSelectedPack(packId: String) { context.pebbleDataStore.edit { it[Keys.HOME_SELECTED_PACK] = packId } }

    suspend fun setLockClockStyle(style: String) { context.pebbleDataStore.edit { it[Keys.LOCK_CLOCK_STYLE] = style } }
    suspend fun setLockClockColor(argb: Long) { context.pebbleDataStore.edit { it[Keys.LOCK_CLOCK_COLOR] = argb } }
    suspend fun setLockClockScale(scale: Float) { context.pebbleDataStore.edit { it[Keys.LOCK_CLOCK_SCALE] = scale.coerceIn(0.75f, 1.35f) } }

    suspend fun toggleFavoriteWallpaper(id: String) {
        context.pebbleDataStore.edit { prefs ->
            val current = prefs[Keys.FAV_WALLPAPERS]?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            if (!current.add(id)) current.remove(id)
            prefs[Keys.FAV_WALLPAPERS] = current.joinToString(",")
        }
    }

    suspend fun recordWallpaperApplied(id: String, target: String) {
        context.pebbleDataStore.edit { prefs ->
            val recent = prefs[Keys.RECENT_WALLPAPERS]?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
            val updated = (listOf(id) + recent.filter { it != id }).take(12)
            prefs[Keys.RECENT_WALLPAPERS] = updated.joinToString(",")
            if (target == "HOME" || target == "BOTH") prefs[Keys.LAST_HOME_WP] = id
            if (target == "LOCK" || target == "BOTH") prefs[Keys.LAST_LOCK_WP] = id
        }
    }

    suspend fun setReduceMotionOverride(enabled: Boolean) { context.pebbleDataStore.edit { it[Keys.REDUCE_MOTION_OVERRIDE] = enabled } }
    suspend fun setMuseEyeTracking(enabled: Boolean) { context.pebbleDataStore.edit { it[Keys.MUSE_EYE_TRACKING] = enabled } }
    suspend fun setMuseBlink(enabled: Boolean) { context.pebbleDataStore.edit { it[Keys.MUSE_BLINK] = enabled } }

    suspend fun setUpdateCheckResult(latestVersion: String) {
        context.pebbleDataStore.edit {
            it[Keys.LAST_UPDATE_CHECK] = System.currentTimeMillis()
            it[Keys.LATEST_VERSION] = latestVersion
        }
    }

    suspend fun addSwatch(argb: Long) {
        context.pebbleDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_SWATCHES]
                ?.split(",")
                ?.mapNotNull { it.trim().toLongOrNull() }
                ?: UserSettings().savedSwatches
            val updated = (listOf(argb) + current.filter { it != argb }).take(12)
            prefs[Keys.SAVED_SWATCHES] = updated.joinToString(",")
        }
    }

    suspend fun resetCustomizationPreferences() {
        context.pebbleDataStore.edit { prefs ->
            prefs.remove(Keys.HOME_ICON_SIZE)
            prefs.remove(Keys.HOME_SHOW_LABELS)
            prefs.remove(Keys.HOME_DEFAULT_SHAPE)
            prefs.remove(Keys.HOME_SELECTED_PACK)
            prefs.remove(Keys.LOCK_CLOCK_STYLE)
            prefs.remove(Keys.LOCK_CLOCK_COLOR)
            prefs.remove(Keys.LOCK_CLOCK_SCALE)
            prefs.remove(Keys.PACK_PRIORITY)
        }
    }
}
