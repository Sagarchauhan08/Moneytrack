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
    val startHex: String,
    val endHex: String
) {
    EMERALD("Warm Emerald", "#1F6E58", "#2E8B6E"),
    GOLD("Obsidian Gold", "#D4A24C", "#E8C37A"),
    OCEAN("Deep Teal", "#1B6B7A", "#2C8FA1"),
    TERRACOTTA("Warm Clay", "#B8563D", "#D47259"),
    SLATE("Executive Slate", "#3D5265", "#58728A")
}

enum class AppIconStyle(
    val label: String,
    val aliasSuffix: String
) {
    DEFAULT("Classic", ".MainActivityDefault"),
    LIGHT("Light Glass", ".MainActivityLight"),
    DARK("Dark Obsidian", ".MainActivityDark"),
    GOLD("Gold Edition", ".MainActivityGold"),
    EMERALD("Emerald", ".MainActivityEmerald")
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
    val customAccentHex: String? = null,
    val customPrimaryTextHex: String? = null,
    val customSecondaryTextHex: String? = null,
    val customCardSurfaceHex: String? = null,
    val isPrivacyMasked: Boolean = false,
    val secureAppSwitcher: Boolean = false,
    val pinCode: String? = null,
    val biometricEnabled: Boolean = false,
    val userName: String = "",
    val profilePhotoPath: String? = null,
    val backupEmail: String? = null,
    val autoCheckUpdates: Boolean = true,
    val dismissedUpdateTag: String? = null,
    val calendarMode: CalendarSpanMode = CalendarSpanMode.MONTHLY,
    val lastUsedAccountId: Long? = null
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
        val lastAccount = prefs.getLong(KEY_LAST_ACCOUNT_ID, -1L)

        return UserSettingsState(
            themeMode = AppThemeMode.entries.firstOrNull { it.name == themeName } ?: AppThemeMode.LIGHT,
            accentColor = AppAccentColor.entries.firstOrNull { it.name == accentName } ?: AppAccentColor.EMERALD,
            iconStyle = AppIconStyle.entries.firstOrNull { it.name == iconName } ?: AppIconStyle.DEFAULT,
            customAccentHex = prefs.getString(KEY_CUSTOM_ACCENT_HEX, null),
            customPrimaryTextHex = prefs.getString(KEY_CUSTOM_PRIMARY_TEXT_HEX, null),
            customSecondaryTextHex = prefs.getString(KEY_CUSTOM_SECONDARY_TEXT_HEX, null),
            customCardSurfaceHex = prefs.getString(KEY_CUSTOM_CARD_SURFACE_HEX, null),
            isPrivacyMasked = prefs.getBoolean(KEY_PRIVACY_MASKED, false),
            secureAppSwitcher = prefs.getBoolean(KEY_SECURE_APP_SWITCHER, false),
            pinCode = prefs.getString(KEY_PIN_CODE, null),
            biometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false),
            userName = prefs.getString(KEY_USER_NAME, "") ?: "",
            profilePhotoPath = prefs.getString(KEY_PROFILE_PHOTO_PATH, null),
            backupEmail = prefs.getString(KEY_BACKUP_EMAIL, null),
            autoCheckUpdates = prefs.getBoolean(KEY_AUTO_CHECK_UPDATES, true),
            dismissedUpdateTag = prefs.getString(KEY_DISMISSED_UPDATE_TAG, null),
            calendarMode = CalendarSpanMode.entries.firstOrNull { it.name == calendarName } ?: CalendarSpanMode.MONTHLY,
            lastUsedAccountId = if (lastAccount > 0L) lastAccount else null
        )
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _state.update { it.copy(themeMode = mode) }
    }

    fun setAccentColor(color: AppAccentColor) {
        prefs.edit()
            .putString(KEY_ACCENT_COLOR, color.name)
            .remove(KEY_CUSTOM_ACCENT_HEX)
            .apply()
        _state.update { it.copy(accentColor = color, customAccentHex = null) }
    }

    fun setIconStyle(style: AppIconStyle) {
        prefs.edit().putString(KEY_ICON_STYLE, style.name).apply()
        _state.update { it.copy(iconStyle = style) }
    }

    fun setCustomAccentHex(hex: String?) {
        val clean = hex?.takeIf { it.isNotBlank() }
        prefs.edit().putString(KEY_CUSTOM_ACCENT_HEX, clean).apply()
        _state.update { it.copy(customAccentHex = clean) }
    }

    fun setCustomPrimaryTextHex(hex: String?) {
        val clean = hex?.takeIf { it.isNotBlank() }
        prefs.edit().putString(KEY_CUSTOM_PRIMARY_TEXT_HEX, clean).apply()
        _state.update { it.copy(customPrimaryTextHex = clean) }
    }

    fun setCustomSecondaryTextHex(hex: String?) {
        val clean = hex?.takeIf { it.isNotBlank() }
        prefs.edit().putString(KEY_CUSTOM_SECONDARY_TEXT_HEX, clean).apply()
        _state.update { it.copy(customSecondaryTextHex = clean) }
    }

    fun setCustomCardSurfaceHex(hex: String?) {
        val clean = hex?.takeIf { it.isNotBlank() }
        prefs.edit().putString(KEY_CUSTOM_CARD_SURFACE_HEX, clean).apply()
        _state.update { it.copy(customCardSurfaceHex = clean) }
    }

    fun resetCustomColors() {
        prefs.edit()
            .remove(KEY_CUSTOM_ACCENT_HEX)
            .remove(KEY_CUSTOM_PRIMARY_TEXT_HEX)
            .remove(KEY_CUSTOM_SECONDARY_TEXT_HEX)
            .remove(KEY_CUSTOM_CARD_SURFACE_HEX)
            .apply()
        _state.update {
            it.copy(
                customAccentHex = null,
                customPrimaryTextHex = null,
                customSecondaryTextHex = null,
                customCardSurfaceHex = null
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
        val clean = pin?.takeIf { it.isNotBlank() }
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
        prefs.edit().putString(KEY_PROFILE_PHOTO_PATH, path).apply()
        _state.update { it.copy(profilePhotoPath = path) }
    }

    fun setBackupEmail(email: String?) {
        val clean = email?.takeIf { it.isNotBlank() }
        prefs.edit().putString(KEY_BACKUP_EMAIL, clean).apply()
        _state.update { it.copy(backupEmail = clean) }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CHECK_UPDATES, enabled).apply()
        _state.update { it.copy(autoCheckUpdates = enabled) }
    }

    fun setDismissedUpdateTag(tag: String?) {
        prefs.edit().putString(KEY_DISMISSED_UPDATE_TAG, tag).apply()
        _state.update { it.copy(dismissedUpdateTag = tag) }
    }

    fun setCalendarMode(mode: CalendarSpanMode) {
        prefs.edit().putString(KEY_CALENDAR_MODE, mode.name).apply()
        _state.update { it.copy(calendarMode = mode) }
    }

    fun setLastUsedAccountId(accountId: Long?) {
        if (accountId != null && accountId > 0L) {
            prefs.edit().putLong(KEY_LAST_ACCOUNT_ID, accountId).apply()
        } else {
            prefs.edit().remove(KEY_LAST_ACCOUNT_ID).apply()
        }
        _state.update { it.copy(lastUsedAccountId = accountId) }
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
