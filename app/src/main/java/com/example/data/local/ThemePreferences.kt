package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tb_po_prefs")

enum class UiLightPreset(val label: String) {
    BALANCED("Balanced"),
    SOFT_WARM("Soft Warm"),
    COOL_CRISP("Cool Crisp"),
    NIGHT_COMFORT("Dim Comfort");

    companion object {
        fun fromName(raw: String?): UiLightPreset {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BALANCED
        }

        fun defaultsFor(preset: UiLightPreset): UiLightSettings = when (preset) {
            BALANCED -> UiLightSettings(
                preset = BALANCED,
                whiteBalance = 0.62f,
                glowIntensity = 0.72f,
                warmth = 0.54f,
                glareReduction = true
            )
            SOFT_WARM -> UiLightSettings(
                preset = SOFT_WARM,
                whiteBalance = 0.54f,
                glowIntensity = 0.64f,
                warmth = 0.80f,
                glareReduction = true
            )
            COOL_CRISP -> UiLightSettings(
                preset = COOL_CRISP,
                whiteBalance = 0.78f,
                glowIntensity = 0.86f,
                warmth = 0.28f,
                glareReduction = false
            )
            NIGHT_COMFORT -> UiLightSettings(
                preset = NIGHT_COMFORT,
                whiteBalance = 0.42f,
                glowIntensity = 0.48f,
                warmth = 0.66f,
                glareReduction = true
            )
        }
    }
}

data class UiLightSettings(
    val preset: UiLightPreset = UiLightPreset.BALANCED,
    val whiteBalance: Float = 0.62f,
    val glowIntensity: Float = 0.72f,
    val warmth: Float = 0.54f,
    val glareReduction: Boolean = true
)

class ThemePreferences(private val context: Context) {
    private val keyDarkMode = booleanPreferencesKey("is_dark_mode")
    private val keyLightPreset = stringPreferencesKey("ui_light_preset")
    private val keyWhiteBalance = floatPreferencesKey("ui_white_balance")
    private val keyGlowIntensity = floatPreferencesKey("ui_glow_intensity")
    private val keyWarmth = floatPreferencesKey("ui_warmth")
    private val keyGlareReduction = booleanPreferencesKey("ui_glare_reduction")

    val isDarkModeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyDarkMode] ?: true
    }

    val uiLightSettingsFlow: Flow<UiLightSettings> = context.dataStore.data.map { prefs ->
        UiLightSettings(
            preset = UiLightPreset.fromName(prefs[keyLightPreset]),
            whiteBalance = (prefs[keyWhiteBalance] ?: 0.62f).coerceIn(0.25f, 1.0f),
            glowIntensity = (prefs[keyGlowIntensity] ?: 0.72f).coerceIn(0.20f, 1.0f),
            warmth = (prefs[keyWarmth] ?: 0.54f).coerceIn(0.0f, 1.0f),
            glareReduction = prefs[keyGlareReduction] ?: true
        )
    }

    suspend fun setDarkMode(isDark: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[keyDarkMode] = isDark
        }
    }

    suspend fun saveUiLightSettings(settings: UiLightSettings) {
        context.dataStore.edit { prefs ->
            prefs[keyLightPreset] = settings.preset.name
            prefs[keyWhiteBalance] = settings.whiteBalance.coerceIn(0.25f, 1.0f)
            prefs[keyGlowIntensity] = settings.glowIntensity.coerceIn(0.20f, 1.0f)
            prefs[keyWarmth] = settings.warmth.coerceIn(0.0f, 1.0f)
            prefs[keyGlareReduction] = settings.glareReduction
        }
    }
}
