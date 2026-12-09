package com.moneytrack.data.preferences

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppAccentColor(val label: String, val primaryHex: Long, val containerHex: Long) {
    EMERALD("Emerald", 0xFF059669, 0xFFD1FAE5),
    ROYAL_BLUE("Royal Blue", 0xFF2563EB, 0xFFDBEAFE),
    INDIGO("Indigo", 0xFF4F46E5, 0xFFE0E7FF),
    TEAL("Teal", 0xFF0D9488, 0xFFCCFBF1),
    AMBER("Gold", 0xFFD97706, 0xFFFEF3C7),
    CORAL("Coral", 0xFFE11D48, 0xFFFFE4E6)
}

enum class CalendarSpanMode(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    YEARLY("Yearly")
}

data class UserSettingsState(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val accentColor: AppAccentColor = AppAccentColor.EMERALD,
    val blurIntensity: Float = 0f,
    val isPrivacyMasked: Boolean = false,
    val pinCode: String = "",
    val biometricEnabled: Boolean = false,
    val backupEmail: String = "",
    val defaultCalendarMode: CalendarSpanMode = CalendarSpanMode.MONTHLY
)

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("moneytrack_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<UserSettingsState> = _state.asStateFlow()

    private fun load(): UserSettingsState {
        val theme = runCatching {
            AppThemeMode.valueOf(prefs.getString("theme_mode", AppThemeMode.LIGHT.name)!!)
        }.getOrDefault(AppThemeMode.LIGHT)

        val accent = runCatching {
            AppAccentColor.valueOf(prefs.getString("accent_color", AppAccentColor.EMERALD.name)!!)
        }.getOrDefault(AppAccentColor.EMERALD)

        val calMode = runCatching {
            CalendarSpanMode.valueOf(prefs.getString("cal_mode", CalendarSpanMode.MONTHLY.name)!!)
        }.getOrDefault(CalendarSpanMode.MONTHLY)

        return UserSettingsState(
            themeMode = theme,
            accentColor = accent,
            blurIntensity = prefs.getFloat("blur_intensity", 0f),
            isPrivacyMasked = prefs.getBoolean("privacy_masked", false),
            pinCode = prefs.getString("pin_code", "") ?: "",
            biometricEnabled = prefs.getBoolean("biometric_enabled", false),
            backupEmail = prefs.getString("backup_email", "") ?: "",
            defaultCalendarMode = calMode
        )
    }

    private fun update(block: (UserSettingsState) -> UserSettingsState) {
        val next = block(_state.value)
        _state.value = next
        prefs.edit()
            .putString("theme_mode", next.themeMode.name)
            .putString("accent_color", next.accentColor.name)
            .putFloat("blur_intensity", next.blurIntensity)
            .putBoolean("privacy_masked", next.isPrivacyMasked)
            .putString("pin_code", next.pinCode)
            .putBoolean("biometric_enabled", next.biometricEnabled)
            .putString("backup_email", next.backupEmail)
            .putString("cal_mode", next.defaultCalendarMode.name)
            .apply()
    }

    fun setThemeMode(mode: AppThemeMode) = update { it.copy(themeMode = mode) }
    fun setAccentColor(color: AppAccentColor) = update { it.copy(accentColor = color) }
    fun setBlurIntensity(value: Float) = update { it.copy(blurIntensity = value.coerceIn(0f, 1f)) }
    fun togglePrivacyMask() = update { it.copy(isPrivacyMasked = !it.isPrivacyMasked) }
    fun setPinCode(pin: String) = update { it.copy(pinCode = pin) }
    fun setBiometricEnabled(enabled: Boolean) = update { it.copy(biometricEnabled = enabled) }
    fun setBackupEmail(email: String) = update { it.copy(backupEmail = email.trim()) }
    fun setCalendarMode(mode: CalendarSpanMode) = update { it.copy(defaultCalendarMode = mode) }
}
// END
