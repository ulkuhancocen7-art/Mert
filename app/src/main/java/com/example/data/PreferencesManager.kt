package com.example.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AppLanguage
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ZonePalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dalgaDataStore: DataStore<Preferences> by preferencesDataStore(name = "dalga_prefs")

data class UserPreferences(
    val language: AppLanguage = AppLanguage.TR,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val offlineMode: Boolean = false,
    val zonePalette: ZonePalette = ZonePalette.ContrastBlackWhite,
    val eqEnabled: Boolean = true,
    val eqPreset: String = "Normal",
    val eqBands: List<Int> = listOf(0, 0, 0, 0, 0), // -100..100 mapped to millibels
    val bassBoost: Int = 25, // 0..100
    val ownerName: String = "",
    val hapticsEnabled: Boolean = true,
    val keepScreenOnPlayer: Boolean = true
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
        val TOP_BAR_BG = intPreferencesKey("zone_top_bar_bg")
        val SEARCH_BG = intPreferencesKey("zone_search_bg")
        val CONTENT_BG = intPreferencesKey("zone_content_bg")
        val PLAYER_BG = intPreferencesKey("zone_player_bg")
        val BOTTOM_BAR_BG = intPreferencesKey("zone_bottom_bar_bg")
        val ACCENT = intPreferencesKey("zone_accent")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val OWNER_NAME = stringPreferencesKey("owner_name")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dalgaDataStore.data.map { prefs ->
        val defaultPalette = ZonePalette.ContrastBlackWhite
        val bandsRaw = prefs[Keys.EQ_BANDS] ?: "0,0,0,0,0"
        val bands = bandsRaw.split(",").mapNotNull { it.trim().toIntOrNull() }
            .let { if (it.size == 5) it else listOf(0, 0, 0, 0, 0) }
        UserPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: "tr"),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE] ?: "dark"),
            offlineMode = prefs[Keys.OFFLINE_MODE] ?: false,
            zonePalette = ZonePalette(
                topBarBg = prefs[Keys.TOP_BAR_BG]?.let { Color(it) } ?: defaultPalette.topBarBg,
                searchBg = prefs[Keys.SEARCH_BG]?.let { Color(it) } ?: defaultPalette.searchBg,
                contentBg = prefs[Keys.CONTENT_BG]?.let { Color(it) } ?: defaultPalette.contentBg,
                playerBg = prefs[Keys.PLAYER_BG]?.let { Color(it) } ?: defaultPalette.playerBg,
                bottomBarBg = prefs[Keys.BOTTOM_BAR_BG]?.let { Color(it) } ?: defaultPalette.bottomBarBg,
                accent = prefs[Keys.ACCENT]?.let { Color(it) } ?: defaultPalette.accent
            ),
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
            eqPreset = prefs[Keys.EQ_PRESET] ?: "Normal",
            eqBands = bands,
            bassBoost = prefs[Keys.BASS_BOOST] ?: 25,
            ownerName = prefs[Keys.OWNER_NAME] ?: "",
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            keepScreenOnPlayer = prefs[Keys.KEEP_SCREEN_ON] ?: true
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dalgaDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dalgaDataStore.edit {
            it[Keys.THEME_MODE] = mode.key
            val suggested = when (mode) {
                ThemeMode.DARK -> ZonePalette.MidnightStudio
                ThemeMode.LIGHT -> ZonePalette.DaylightMinimal
                ThemeMode.SYSTEM -> ZonePalette.ContrastBlackWhite
            }
            it[Keys.TOP_BAR_BG] = suggested.topBarBg.toArgb()
            it[Keys.SEARCH_BG] = suggested.searchBg.toArgb()
            it[Keys.CONTENT_BG] = suggested.contentBg.toArgb()
            it[Keys.PLAYER_BG] = suggested.playerBg.toArgb()
            it[Keys.BOTTOM_BAR_BG] = suggested.bottomBarBg.toArgb()
            it[Keys.ACCENT] = suggested.accent.toArgb()
        }
    }

    suspend fun setOfflineMode(offline: Boolean) {
        context.dalgaDataStore.edit { it[Keys.OFFLINE_MODE] = offline }
    }

    suspend fun setZonePalette(palette: ZonePalette) {
        context.dalgaDataStore.edit {
            it[Keys.TOP_BAR_BG] = palette.topBarBg.toArgb()
            it[Keys.SEARCH_BG] = palette.searchBg.toArgb()
            it[Keys.CONTENT_BG] = palette.contentBg.toArgb()
            it[Keys.PLAYER_BG] = palette.playerBg.toArgb()
            it[Keys.BOTTOM_BAR_BG] = palette.bottomBarBg.toArgb()
            it[Keys.ACCENT] = palette.accent.toArgb()
        }
    }

    suspend fun setEqSettings(
        enabled: Boolean,
        preset: String,
        bands: List<Int>,
        bassBoost: Int
    ) {
        context.dalgaDataStore.edit {
            it[Keys.EQ_ENABLED] = enabled
            it[Keys.EQ_PRESET] = preset
            it[Keys.EQ_BANDS] = bands.joinToString(",")
            it[Keys.BASS_BOOST] = bassBoost.coerceIn(0, 100)
        }
    }

    suspend fun setOwnerName(name: String) {
        context.dalgaDataStore.edit { it[Keys.OWNER_NAME] = name.trim() }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dalgaDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setKeepScreenOnPlayer(enabled: Boolean) {
        context.dalgaDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }
}
