package com.moneytrack.data.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppAccentColor(
    val label: String,
    val startHex: Int,
    val endHex: Int
) {
    EMERALD("Warm Emerald", 0xFF1F6E58.toInt(), 0xFF2E8B6E.toInt()),
    GOLD("Obsidian Gold", 0xFFD4A24C.toInt(), 0xFFE8C37A.toInt()),
    OCEAN("Deep Teal", 0xFF1B6B7A.toInt(), 0xFF2C8FA1.toInt()),
    TERRACOTTA("Warm Clay", 0xFFB8563D.toInt(), 0xFFD47259.toInt()),
    SLATE("Executive Slate", 0xFF3D5265.toInt(), 0xFF58728A.toInt())
}

enum class AppIconStyle(
    val label: String,
    val aliasSuffix: String
) {
    DEFAULT("Classic", ".MainActivityDefault"),
    WARM_IVORY("Warm Ivory", ".MainActivityWarmIvory"),
    MIDNIGHT_GLASS("Midnight Glass", ".MainActivityMidnightGlass"),
    CORAL_GOLD("Coral Gold", ".MainActivityCoralGold"),
    SAGE_EMERALD("Sage Emerald", ".MainActivitySageEmerald")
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
    val iconStyle: AppIconStyle = AppIconStyle.DEFAULT,
    val customAccentHex: Long = 0L,
    val customPrimaryTextHex: Long = 0L,
    val customSecondaryTextHex: Long = 0L,
    val customCardSurfaceHex: Long = 0L,
    val isPrivacyMasked: Boolean = false,
    val secureAppSwitcher: Boolean = false,
    val pinCode: String = "",
    val biometricEnabled: Boolean = false,
    val userName: String = "",
    val profilePhotoPath: String = "",
    val backupEmail: String = "",
    val autoCheckUpdates: Boolean = true,
    val dismissedUpdateTag: String = "",
    val calendarMode: CalendarSpanMode = CalendarSpanMode.MONTHLY,
    val lastUsedAccountId: Long = 0L
)

class AppPreferences(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences("moneytrack_user_settings", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<UserSettingsState> = _state.asStateFlow()

    private fun loadInitialState(): UserSettingsState {
        val themeName = prefs.getString(KEY_THEME_MODE, AppThemeMode.LIGHT.name)
        val accentName = prefs.getString(KEY_ACCENT_COLOR, AppAccentColor.EMERALD.name)
        val iconName = prefs.getString(KEY_ICON_STYLE, AppIconStyle.DEFAULT.name)
        val calendarName = prefs.getString(KEY_CALENDAR_MODE, CalendarSpanMode.MONTHLY.name)

        return UserSettingsState(
            themeMode = AppThemeMode.entries.firstOrNull { it.name == themeName } ?: AppThemeMode.LIGHT,
            accentColor = AppAccentColor.entries.firstOrNull { it.name == accentName } ?: AppAccentColor.EMERALD,
            iconStyle = AppIconStyle.entries.firstOrNull { it.name == iconName } ?: AppIconStyle.DEFAULT,
            customAccentHex = prefs.getLong(KEY_CUSTOM_ACCENT_HEX, 0L),
            customPrimaryTextHex = prefs.getLong(KEY_CUSTOM_PRIMARY_TEXT_HEX, 0L),
            customSecondaryTextHex = prefs.getLong(KEY_CUSTOM_SECONDARY_TEXT_HEX, 0L),
            customCardSurfaceHex = prefs.getLong(KEY_CUSTOM_CARD_SURFACE_HEX, 0L),
            isPrivacyMasked = prefs.getBoolean(KEY_PRIVACY_MASKED, false),
            secureAppSwitcher = prefs.getBoolean(KEY_SECURE_APP_SWITCHER, false),
            pinCode = prefs.getString(KEY_PIN_CODE, "") ?: "",
            biometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false),
            userName = prefs.getString(KEY_USER_NAME, "") ?: "",
            profilePhotoPath = prefs.getString(KEY_PROFILE_PHOTO_PATH, "") ?: "",
            backupEmail = prefs.getString(KEY_BACKUP_EMAIL, "") ?: "",
            autoCheckUpdates = prefs.getBoolean(KEY_AUTO_CHECK_UPDATES, true),
            dismissedUpdateTag = prefs.getString(KEY_DISMISSED_UPDATE_TAG, "") ?: "",
            calendarMode = CalendarSpanMode.entries.firstOrNull { it.name == calendarName } ?: CalendarSpanMode.MONTHLY,
            lastUsedAccountId = prefs.getLong(KEY_LAST_ACCOUNT_ID, 0L)
        )
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _state.update { it.copy(themeMode = mode) }
    }

    fun setAccentColor(color: AppAccentColor) {
        prefs.edit()
            .putString(KEY_ACCENT_COLOR, color.name)
            .putLong(KEY_CUSTOM_ACCENT_HEX, 0L)
            .apply()
        _state.update { it.copy(accentColor = color, customAccentHex = 0L) }
    }

    fun setIconStyle(style: AppIconStyle) {
        prefs.edit().putString(KEY_ICON_STYLE, style.name).apply()
        _state.update { it.copy(iconStyle = style) }
    }

    fun setCustomAccentHex(argb: Long) {
        prefs.edit().putLong(KEY_CUSTOM_ACCENT_HEX, argb).apply()
        _state.update { it.copy(customAccentHex = argb) }
    }

    fun setCustomPrimaryTextHex(argb: Long) {
        prefs.edit().putLong(KEY_CUSTOM_PRIMARY_TEXT_HEX, argb).apply()
        _state.update { it.copy(customPrimaryTextHex = argb) }
    }

    fun setCustomSecondaryTextHex(argb: Long) {
        prefs.edit().putLong(KEY_CUSTOM_SECONDARY_TEXT_HEX, argb).apply()
        _state.update { it.copy(customSecondaryTextHex = argb) }
    }

    fun setCustomCardSurfaceHex(argb: Long) {
        prefs.edit().putLong(KEY_CUSTOM_CARD_SURFACE_HEX, argb).apply()
        _state.update { it.copy(customCardSurfaceHex = argb) }
    }

    fun resetCustomColors() {
        prefs.edit()
            .putLong(KEY_CUSTOM_ACCENT_HEX, 0L)
            .putLong(KEY_CUSTOM_PRIMARY_TEXT_HEX, 0L)
            .putLong(KEY_CUSTOM_SECONDARY_TEXT_HEX, 0L)
            .putLong(KEY_CUSTOM_CARD_SURFACE_HEX, 0L)
            .apply()
        _state.update {
            it.copy(
                customAccentHex = 0L,
                customPrimaryTextHex = 0L,
                customSecondaryTextHex = 0L,
                customCardSurfaceHex = 0L
            )
        }
    }

    fun togglePrivacyMask() {
        val next = !_state.value.isPrivacyMasked
        prefs.edit().putBoolean(KEY_PRIVACY_MASKED, next).apply()
        _state.update { it.copy(isPrivacyMasked = next) }
    }

    fun setSecureAppSwitcher(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SECURE_APP_SWITCHER, enabled).apply()
        _state.update { it.copy(secureAppSwitcher = enabled) }
    }

    fun setPinCode(pin: String?) {
        val clean = pin ?: ""
        prefs.edit().putString(KEY_PIN_CODE, clean).apply()
        _state.update { it.copy(pinCode = clean) }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
        _state.update { it.copy(biometricEnabled = enabled) }
    }

    fun setUserName(name: String) {
        prefs.edit().putString(KEY_USER_NAME, name).apply()
        _state.update { it.copy(userName = name) }
    }

    fun setProfilePhotoPath(path: String?) {
        val clean = path ?: ""
        prefs.edit().putString(KEY_PROFILE_PHOTO_PATH, clean).apply()
        _state.update { it.copy(profilePhotoPath = clean) }
    }

    fun setBackupEmail(email: String?) {
        val clean = email ?: ""
        prefs.edit().putString(KEY_BACKUP_EMAIL, clean).apply()
        _state.update { it.copy(backupEmail = clean) }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CHECK_UPDATES, enabled).apply()
        _state.update { it.copy(autoCheckUpdates = enabled) }
    }

    fun setDismissedUpdateTag(tag: String?) {
        val clean = tag ?: ""
        prefs.edit().putString(KEY_DISMISSED_UPDATE_TAG, clean).apply()
        _state.update { it.copy(dismissedUpdateTag = clean) }
    }

    fun setCalendarMode(mode: CalendarSpanMode) {
        prefs.edit().putString(KEY_CALENDAR_MODE, mode.name).apply()
        _state.update { it.copy(calendarMode = mode) }
    }

    fun setLastUsedAccountId(accountId: Long?) {
        val id = accountId ?: 0L
        prefs.edit().putLong(KEY_LAST_ACCOUNT_ID, id).apply()
        _state.update { it.copy(lastUsedAccountId = id) }
    }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_ACCENT_COLOR = "accent_color"
        const val KEY_ICON_STYLE = "icon_style"
        const val KEY_CUSTOM_ACCENT_HEX = "custom_accent_hex"
        const val KEY_CUSTOM_PRIMARY_TEXT_HEX = "custom_primary_text_hex"
        const val KEY_CUSTOM_SECONDARY_TEXT_HEX = "custom_secondary_text_hex"
        const val KEY_CUSTOM_CARD_SURFACE_HEX = "custom_card_surface_hex"
        const val KEY_PRIVACY_MASKED = "privacy_masked"
        const val KEY_SECURE_APP_SWITCHER = "secure_app_switcher"
        const val KEY_PIN_CODE = "pin_code"
        const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        const val KEY_USER_NAME = "user_name"
        const val KEY_PROFILE_PHOTO_PATH = "profile_photo_path"
        const val KEY_BACKUP_EMAIL = "backup_email"
        const val KEY_AUTO_CHECK_UPDATES = "auto_check_updates"
        const val KEY_DISMISSED_UPDATE_TAG = "dismissed_update_tag"
        const val KEY_CALENDAR_MODE = "calendar_mode"
        const val KEY_LAST_ACCOUNT_ID = "last_used_account_id"
    }
}
