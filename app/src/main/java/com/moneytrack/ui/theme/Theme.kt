package com.moneytrack.ui.theme

import android.content.Context
import android.os.PowerManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneytrack.data.preferences.AppThemeMode
import com.moneytrack.data.preferences.UserSettingsState

// Semantic Financial Colors
val IncomeGreenLight = Color(0xFF0E7A5D)
val IncomeGreenDark = Color(0xFF34D399)
val ExpenseRedLight = Color(0xFFC8324B)
val ExpenseRedDark = Color(0xFFFB7185)
val TransferBlueLight = Color(0xFF2563EB)
val TransferBlueDark = Color(0xFF60A5FA)
val WarningAmberLight = Color(0xFFB46512)
val WarningAmberDark = Color(0xFFFBBF24)

@Immutable
data class GlassTokens(
    val isDark: Boolean,
    val useOpaqueFallback: Boolean,
    // Background gradient & ambient glow orbs
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    // Frosted glass panel surfaces
    val cardFill: Color,
    val rowFill: Color,
    val sheetFill: Color,
    val tabBarFill: Color,
    val borderColor: Color,
    val topHighlight: Color,
    val shadowColor: Color,
    // Text hierarchy
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    // Accent & hero card gradient
    val accentStart: Color,
    val accentEnd: Color,
    val heroStart: Color,
    val heroEnd: Color,
    // Semantic pills & tiles
    val incomePillBg: Color,
    val incomePillText: Color,
    val expensePillBg: Color,
    val expensePillText: Color,
    val tileIncomeBg: Color,
    val tileExpenseBg: Color,
    val tileCardDueBg: Color,
    // Radii & spacing
    val cardRadius: Dp = 24.dp,
    val sheetRadius: Dp = 32.dp,
    val fieldRadius: Dp = 16.dp,
    val tileRadius: Dp = 18.dp,
    val pillRadius: Dp = 14.dp,
    val buttonRadius: Dp = 24.dp,
    val screenPadding: Dp = 16.dp,
    val blockGap: Dp = 14.dp,
    val cardPadding: Dp = 16.dp
)

val LocalGlassTokens = staticCompositionLocalOf {
    buildGlassTokens(isDark = false, settings = UserSettingsState(), lowPower = false)
}

fun buildGlassTokens(
    isDark: Boolean,
    settings: UserSettingsState,
    lowPower: Boolean
): GlassTokens {
    val accent = settings.accentColor
    val accentStart = if (settings.customAccentHex != 0L) {
        Color(settings.customAccentHex)
    } else {
        Color(accent.startHex)
    }
    val accentEnd = if (settings.customAccentHex != 0L) {
        Color(settings.customAccentHex).copy(alpha = 0.86f)
    } else {
        Color(accent.endHex)
    }

    val customCard = if (settings.customCardSurfaceHex != 0L) Color(settings.customCardSurfaceHex) else null
    val customTextPrimary = if (settings.customPrimaryTextHex != 0L) Color(settings.customPrimaryTextHex) else null
    val customTextSecondary = if (settings.customSecondaryTextHex != 0L) Color(settings.customSecondaryTextHex) else null

    // If the user explicitly chose a light card surface while in Dark mode (or vice versa),
    // ensure card surfaces have enough alpha so the chosen tint actually shows clearly.
    val cardIsLight = customCard?.let { it.luminance() > 0.5f } ?: !isDark

    return if (!isDark) {
        val resolvedTextPrimary = customTextPrimary
            ?: if (customCard != null && !cardIsLight) Color(0xFFF8FAFC) else Color(0xFF1C1917)
        val resolvedTextSecondary = customTextSecondary
            ?: if (customCard != null && !cardIsLight) Color(0xFFE2E8F0) else Color(0xFF57534E)

        GlassTokens(
            isDark = false,
            useOpaqueFallback = lowPower,
            bgTop = Color(0xFFFAF7F2),
            bgMid = Color(0xFFF4EFE6),
            bgBottom = Color(0xFFEDE5D8),
            orbPrimary = accentStart.copy(alpha = 0.16f),
            orbSecondary = Color(0xFFE7C79E).copy(alpha = 0.24f),
            orbTertiary = Color(0xFFD5E2DC).copy(alpha = 0.26f),
            cardFill = customCard?.copy(alpha = if (lowPower) 0.96f else 0.88f)
                ?: Color(0xFFFFFDF9).copy(alpha = if (lowPower) 0.96f else 0.82f),
            rowFill = customCard?.copy(alpha = 0.78f) ?: Color(0xFFFFFCF7).copy(alpha = 0.72f),
            sheetFill = customCard?.copy(alpha = 0.98f) ?: Color(0xFFFCF9F4).copy(alpha = 0.97f),
            tabBarFill = customCard?.copy(alpha = 0.94f) ?: Color(0xFFFFFDF9).copy(alpha = 0.92f),
            borderColor = Color(0xFFE2D8C8).copy(alpha = 0.90f),
            topHighlight = Color.White.copy(alpha = 0.90f),
            shadowColor = Color(0xFF4A3F32).copy(alpha = 0.08f),
            textPrimary = resolvedTextPrimary,
            textSecondary = resolvedTextSecondary,
            textMuted = resolvedTextSecondary.copy(alpha = 0.75f),
            accentStart = accentStart,
            accentEnd = accentEnd,
            heroStart = accentStart.copy(alpha = 0.92f),
            heroEnd = accentEnd.copy(alpha = 0.96f),
            incomePillBg = Color(0xFF10B981).copy(alpha = 0.14f),
            incomePillText = Color(0xFF065F46),
            expensePillBg = Color(0xFFE11D48).copy(alpha = 0.12f),
            expensePillText = Color(0xFF9F1239),
            tileIncomeBg = Color.White.copy(alpha = 0.22f),
            tileExpenseBg = Color.White.copy(alpha = 0.16f),
            tileCardDueBg = Color.White.copy(alpha = 0.20f)
        )
    } else {
        val resolvedTextPrimary = customTextPrimary
            ?: if (customCard != null && cardIsLight) Color(0xFF1C1917) else Color(0xFFF8FAFC)
        val resolvedTextSecondary = customTextSecondary
            ?: if (customCard != null && cardIsLight) Color(0xFF44403C) else Color.White.copy(alpha = 0.82f)

        GlassTokens(
            isDark = true,
            useOpaqueFallback = lowPower,
            bgTop = Color(0xFF1A1445),
            bgMid = Color(0xFF0F2A4A),
            bgBottom = Color(0xFF0B3A47),
            orbPrimary = accentStart.copy(alpha = 0.34f),
            orbSecondary = Color(0xFF3B82F6).copy(alpha = 0.30f),
            orbTertiary = Color(0xFF8B5CF6).copy(alpha = 0.30f),
            cardFill = customCard?.copy(alpha = if (lowPower) 0.94f else 0.84f)
                ?: if (lowPower) Color(0xFF1E2A4A).copy(alpha = 0.90f) else Color.White.copy(alpha = 0.14f),
            rowFill = customCard?.copy(alpha = 0.72f)
                ?: if (lowPower) Color(0xFF1A2542).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.09f),
            sheetFill = customCard?.copy(alpha = 0.96f) ?: Color(0xFF13203C).copy(alpha = 0.96f),
            tabBarFill = customCard?.copy(alpha = 0.92f) ?: Color(0xFF162442).copy(alpha = 0.92f),
            borderColor = if (customCard != null && cardIsLight) Color(0xFFD6CEC2).copy(alpha = 0.85f)
                else Color.White.copy(alpha = 0.24f),
            topHighlight = Color.White.copy(alpha = 0.30f),
            shadowColor = Color.Black.copy(alpha = 0.22f),
            textPrimary = resolvedTextPrimary,
            textSecondary = resolvedTextSecondary,
            textMuted = resolvedTextSecondary.copy(alpha = 0.70f),
            accentStart = accentStart,
            accentEnd = accentEnd,
            heroStart = accentStart.copy(alpha = 0.74f),
            heroEnd = accentEnd.copy(alpha = 0.62f),
            incomePillBg = Color(0xFF10B981).copy(alpha = 0.22f),
            incomePillText = Color(0xFF7EF0C0),
            expensePillBg = Color(0xFFFB4A6B).copy(alpha = 0.28f),
            expensePillText = Color(0xFFFFC0CC),
            tileIncomeBg = Color(0xFF34D399).copy(alpha = 0.28f),
            tileExpenseBg = Color.White.copy(alpha = 0.20f),
            tileCardDueBg = Color(0xFF8B5CF6).copy(alpha = 0.36f)
        )
    }
}

private val MoneyTrackTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun MoneyTrackTheme(
    settings: UserSettingsState = UserSettingsState(),
    darkThemeOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = darkThemeOverride ?: when (settings.themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val isPowerSave = remember(context) {
        runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isPowerSaveMode == true
        }.getOrDefault(false)
    }

    val tokens = remember(isDark, settings, isPowerSave) {
        buildGlassTokens(isDark = isDark, settings = settings, lowPower = isPowerSave)
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = tokens.accentStart,
            onPrimary = Color.White,
            primaryContainer = Color(settings.accentColor.containerDarkHex),
            onPrimaryContainer = Color(0xFFF8FAFC),
            background = tokens.bgTop,
            onBackground = tokens.textPrimary,
            surface = tokens.sheetFill,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.rowFill,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.borderColor,
            error = ExpenseRedDark,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = tokens.accentStart,
            onPrimary = Color.White,
            primaryContainer = Color(settings.accentColor.containerLightHex),
            onPrimaryContainer = Color(0xFF1C1917),
            background = tokens.bgTop,
            onBackground = tokens.textPrimary,
            surface = tokens.sheetFill,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.rowFill,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.borderColor,
            error = ExpenseRedLight,
            onError = Color.White
        )
    }

    CompositionLocalProvider(LocalGlassTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MoneyTrackTypography,
            content = content
        )
    }
}
