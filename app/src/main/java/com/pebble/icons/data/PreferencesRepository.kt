package com.pebble.icons.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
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
        )
    }

    suspend fun getSnapshot(): UserSettings = settings.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.pebbleDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentTint(accent: AccentTint) {
        context.pebbleDataStore.edit { it[Keys.ACCENT_TINT] = accent.name }
    }

    suspend fun setMascotEnabled(enabled: Boolean) {
        context.pebbleDataStore.edit { it[Keys.MASCOT_ENABLED] = enabled }
    }

    suspend fun setBootAnimationEnabled(enabled: Boolean) {
        context.pebbleDataStore.edit { it[Keys.BOOT_ANIM_ENABLED] = enabled }
    }

    suspend fun setAnimationSpeed(speed: Float) {
        context.pebbleDataStore.edit { it[Keys.ANIM_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.pebbleDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setDefaultLauncher(pkg: String) {
        context.pebbleDataStore.edit { it[Keys.DEFAULT_LAUNCHER] = pkg }
    }

    suspend fun setPackPriorityOrder(order: List<String>) {
        context.pebbleDataStore.edit { it[Keys.PACK_PRIORITY] = order.joinToString(",") }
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
}
