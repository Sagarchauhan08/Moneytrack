package com.moneytrack.data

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
import com.moneytrack.ui.theme.MoneyTrackPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Top-level singleton delegate prevents multiple DataStore instances for the same file
private val Context.moneyTrackDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "moneytrack_preferences"
)

data class ThemeAppearanceState(
    val preset: MoneyTrackPreset = MoneyTrackPreset.WARM_SAND,
    val followSystemDark: Boolean = false,
    val customAccentColor: Color? = null,
    val customTextColor: Color? = null,
    val customPhraseBgColor: Color? = null
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val FOLLOW_SYSTEM_DARK = booleanPreferencesKey("follow_system_dark")
        val CUSTOM_ACCENT_ARGB = intPreferencesKey("custom_accent_argb")
        val CUSTOM_TEXT_ARGB = intPreferencesKey("custom_text_argb")
        val CUSTOM_PHRASE_BG_ARGB = intPreferencesKey("custom_phrase_bg_argb")
    }

    val themeAppearanceFlow: Flow<ThemeAppearanceState> = context.moneyTrackDataStore.data.map { prefs ->
        val savedName = prefs[Keys.THEME_PRESET]
        val preset = savedName?.let { name ->
            MoneyTrackPreset.entries.firstOrNull { it.name == name }
        } ?: MoneyTrackPreset.WARM_SAND

        ThemeAppearanceState(
            preset = preset,
            followSystemDark = prefs[Keys.FOLLOW_SYSTEM_DARK] ?: false,
            customAccentColor = prefs[Keys.CUSTOM_ACCENT_ARGB]?.let { Color(it) },
            customTextColor = prefs[Keys.CUSTOM_TEXT_ARGB]?.let { Color(it) },
            customPhraseBgColor = prefs[Keys.CUSTOM_PHRASE_BG_ARGB]?.let { Color(it) }
        )
    }

    suspend fun setThemePreset(preset: MoneyTrackPreset) {
        context.moneyTrackDataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET] = preset.name
            // Turn off system override when user explicitly picks a preset
            prefs[Keys.FOLLOW_SYSTEM_DARK] = false
        }
    }

    suspend fun setFollowSystemDark(follow: Boolean) {
        context.moneyTrackDataStore.edit { prefs ->
            prefs[Keys.FOLLOW_SYSTEM_DARK] = follow
        }
    }

    suspend fun setCustomColors(
        accent: Color?,
        text: Color?,
        phraseBg: Color?
    ) {
        context.moneyTrackDataStore.edit { prefs ->
            if (accent != null) prefs[Keys.CUSTOM_ACCENT_ARGB] = accent.toArgb()
            else prefs.remove(Keys.CUSTOM_ACCENT_ARGB)

            if (text != null) prefs[Keys.CUSTOM_TEXT_ARGB] = text.toArgb()
            else prefs.remove(Keys.CUSTOM_TEXT_ARGB)

            if (phraseBg != null) prefs[Keys.CUSTOM_PHRASE_BG_ARGB] = phraseBg.toArgb()
            else prefs.remove(Keys.CUSTOM_PHRASE_BG_ARGB)
        }
    }

    suspend fun resetCustomOverrides() {
        setCustomColors(accent = null, text = null, phraseBg = null)
    }
}
