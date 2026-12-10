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

/**
 * Curated warm & refined luxury accent palette designed to pair with
 * Warm Alabaster/Ivory Light Glass and Deep Midnight Dark Glass.
 */
enum class AppAccentColor(
    val label: String,
    val startHex: Long,
    val endHex: Long,
    val containerLightHex: Long,
    val containerDarkHex: Long
) {
    TERRACOTTA_CORAL(
        label = "Warm Coral",
        startHex = 0xFFE85D75,
        endHex = 0xFFC8324B,
        containerLightHex = 0xFFFFE4E8,
        containerDarkHex = 0xFF4C1120
    ),
    CHAMPAGNE_GOLD(
        label = "Champagne Gold",
        startHex = 0xFFD98A2B,
        endHex = 0xFFB46512,
        containerLightHex = 0xFFFEF0D8,
        containerDarkHex = 0xFF452708
    ),
    SAGE_EMERALD(
        label = "Sage Emerald",
        startHex = 0xFF158063,
        endHex = 0xFF0A5C46,
        containerLightHex = 0xFFD6F3EA,
        containerDarkHex = 0xFF083629
    ),
    OCEAN_TEAL(
        label = "Ocean Teal",
        startHex = 0xFF148596,
        endHex = 0xFF0B6170,
        containerLightHex = 0xFFD5F2F6,
        containerDarkHex = 0xFF08333B
    ),
    ROYAL_SAPPHIRE(
        label = "Royal Sapphire",
        startHex = 0xFF3662D4,
        endHex = 0xFF2144A8,
        containerLightHex = 0xFFDEE7FF,
        containerDarkHex = 0xFF132459
    ),
    SOFT_PLUM(
        label = "Velvet Plum",
        startHex = 0xFF7E57C2,
        endHex = 0xFF5A379E,
        containerLightHex = 0xFFEDE4FF,
        containerDarkHex = 0xFF2E1A54
    )
}

/**
 * Switchable launcher icon styles. DEFAULT preserves the existing app icon untouched.
 */
enum class AppIconStyle(val label: String, val aliasSuffix: String?) {
    DEFAULT("Original Default", null),
    WARM_IVORY("Warm Ivory Light", ".LauncherAliasLight"),
    MIDNIGHT_GLASS("Midnight Dark", ".LauncherAliasDark"),
    CORAL_GOLD("Coral & Gold", ".LauncherAliasCoral"),
    SAGE_EMERALD("Sage Emerald", ".LauncherAliasEmerald")
}

enum class CalendarSpanMode(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    YEARLY("Yearly")
}

data class UserSettingsState(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val accentColor: AppAccentColor = AppAccentColor.TERRACOTTA_CORAL,
    val iconStyle: AppIconStyle = AppIconStyle.DEFAULT,
    // Granular user color overrides (0L = use theme default)
    val customAccentHex: Long = 0L,
    val customPrimaryTextHex: Long = 0L,
    val customSecondaryTextHex: Long = 0L,
    val customCardSurfaceHex: Long = 0L,
    // Privacy & security
    val isPrivacyMasked: Boolean = false,
    val secureAppSwitcher: Boolean = false,
    val pinCode: String = "",
    val biometricEnabled: Boolean = false,
    // Profile
    val userName: String = "Sagar Chauhan",
    val profilePhotoPath: String = "",
    // Backup & calendar
    val backupEmail: String = "",
    val defaultCalendarMode: CalendarSpanMode = CalendarSpanMode.MONTHLY,
    val lastUsedAccountId: Long = -1L,
    // In-app update tracking
    val autoCheckUpdates: Boolean = true,
    val dismissedUpdateTag: String = "",
    val lastSeenWhatsNewVersion: String = ""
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
            AppAccentColor.valueOf(prefs.getString("accent_color", AppAccentColor.TERRACOTTA_CORAL.name)!!)
        }.getOrDefault(AppAccentColor.TERRACOTTA_CORAL)

        val iconStyle = runCatching {
            AppIconStyle.valueOf(prefs.getString("icon_style", AppIconStyle.DEFAULT.name)!!)
        }.getOrDefault(AppIconStyle.DEFAULT)

        val calMode = runCatching {
            CalendarSpanMode.valueOf(prefs.getString("cal_mode", CalendarSpanMode.MONTHLY.name)!!)
        }.getOrDefault(CalendarSpanMode.MONTHLY)

        return UserSettingsState(
            themeMode = theme,
            accentColor = accent,
            iconStyle = iconStyle,
            customAccentHex = prefs.getLong("custom_accent_hex", 0L),
            customPrimaryTextHex = prefs.getLong("custom_primary_text_hex", 0L),
            customSecondaryTextHex = prefs.getLong("custom_secondary_text_hex", 0L),
            customCardSurfaceHex = prefs.getLong("custom_card_surface_hex", 0L),
            isPrivacyMasked = prefs.getBoolean("privacy_masked", false),
            secureAppSwitcher = prefs.getBoolean("secure_app_switcher", false),
            pinCode = prefs.getString("pin_code", "") ?: "",
            biometricEnabled = prefs.getBoolean("biometric_enabled", false),
            userName = prefs.getString("user_name", "Sagar Chauhan") ?: "Sagar Chauhan",
            profilePhotoPath = prefs.getString("profile_photo_path", "") ?: "",
            backupEmail = prefs.getString("backup_email", "") ?: "",
            defaultCalendarMode = calMode,
            lastUsedAccountId = prefs.getLong("last_used_account_id", -1L),
            autoCheckUpdates = prefs.getBoolean("auto_check_updates", true),
            dismissedUpdateTag = prefs.getString("dismissed_update_tag", "") ?: "",
            lastSeenWhatsNewVersion = prefs.getString("last_seen_whats_new_version", "") ?: ""
        )
    }

    private fun update(block: (UserSettingsState) -> UserSettingsState) {
        val next = block(_state.value)
        _state.value = next
        prefs.edit()
            .putString("theme_mode", next.themeMode.name)
            .putString("accent_color", next.accentColor.name)
            .putString("icon_style", next.iconStyle.name)
            .putLong("custom_accent_hex", next.customAccentHex)
            .putLong("custom_primary_text_hex", next.customPrimaryTextHex)
            .putLong("custom_secondary_text_hex", next.customSecondaryTextHex)
            .putLong("custom_card_surface_hex", next.customCardSurfaceHex)
            .putBoolean("privacy_masked", next.isPrivacyMasked)
            .putBoolean("secure_app_switcher", next.secureAppSwitcher)
            .putString("pin_code", next.pinCode)
            .putBoolean("biometric_enabled", next.biometricEnabled)
            .putString("user_name", next.userName)
            .putString("profile_photo_path", next.profilePhotoPath)
            .putString("backup_email", next.backupEmail)
            .putString("cal_mode", next.defaultCalendarMode.name)
            .putLong("last_used_account_id", next.lastUsedAccountId)
            .putBoolean("auto_check_updates", next.autoCheckUpdates)
            .putString("dismissed_update_tag", next.dismissedUpdateTag)
            .putString("last_seen_whats_new_version", next.lastSeenWhatsNewVersion)
            .apply()
    }

    fun setThemeMode(mode: AppThemeMode) = update { it.copy(themeMode = mode) }
    fun setAccentColor(color: AppAccentColor) = update { it.copy(accentColor = color, customAccentHex = 0L) }
    fun setIconStyle(style: AppIconStyle) = update { it.copy(iconStyle = style) }
    fun setCustomAccentHex(hex: Long) = update { it.copy(customAccentHex = hex) }
    fun setCustomPrimaryTextHex(hex: Long) = update { it.copy(customPrimaryTextHex = hex) }
    fun setCustomSecondaryTextHex(hex: Long) = update { it.copy(customSecondaryTextHex = hex) }
    fun setCustomCardSurfaceHex(hex: Long) = update { it.copy(customCardSurfaceHex = hex) }

    fun resetCustomColors() = update {
        it.copy(
            customAccentHex = 0L,
            customPrimaryTextHex = 0L,
            customSecondaryTextHex = 0L,
            customCardSurfaceHex = 0L
        )
    }

    fun togglePrivacyMask() = update { it.copy(isPrivacyMasked = !it.isPrivacyMasked) }
    fun setSecureAppSwitcher(enabled: Boolean) = update { it.copy(secureAppSwitcher = enabled) }
    fun setPinCode(pin: String) = update { it.copy(pinCode = pin) }
    fun setBiometricEnabled(enabled: Boolean) = update { it.copy(biometricEnabled = enabled) }
    fun setUserName(name: String) = update { it.copy(userName = name.trim()) }
    fun setProfilePhotoPath(path: String) = update { it.copy(profilePhotoPath = path) }
    fun setBackupEmail(email: String) = update { it.copy(backupEmail = email.trim()) }
    fun setCalendarMode(mode: CalendarSpanMode) = update { it.copy(defaultCalendarMode = mode) }
    fun setLastUsedAccountId(id: Long) = update { it.copy(lastUsedAccountId = id) }
    fun setAutoCheckUpdates(enabled: Boolean) = update { it.copy(autoCheckUpdates = enabled) }
    fun setDismissedUpdateTag(tag: String) = update { it.copy(dismissedUpdateTag = tag) }
    fun setLastSeenWhatsNewVersion(version: String) = update { it.copy(lastSeenWhatsNewVersion = version) }
}
