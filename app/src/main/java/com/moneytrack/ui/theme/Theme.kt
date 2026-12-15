package com.moneytrack.ui.theme

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.moneytrack.data.preferences.AppThemeMode
import com.moneytrack.data.preferences.UserSettingsState

@Immutable
data class GlassTokens(
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val cardFill: Color,
    val rowFill: Color,
    val sheetFill: Color,
    val tabBarFill: Color,
    val borderColor: Color,
    val shadowColor: Color,
    val topHighlight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentStart: Color,
    val accentEnd: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val incomePillBg: Color,
    val incomePillText: Color,
    val expensePillBg: Color,
    val expensePillText: Color,
    val tileIncomeBg: Color,
    val tileExpenseBg: Color,
    val tileCardDueBg: Color,
    val isDark: Boolean
)

val LocalGlassTokens = staticCompositionLocalOf {
    GlassTokens(
        bgTop = Color(0xFFF8F6F1),
        bgMid = Color(0xFFF4F1EA),
        bgBottom = Color(0xFFEEEAE0),
        orbPrimary = Color(0x241F6E58),
        orbSecondary = Color(0x1FD4A24C),
        orbTertiary = Color(0x1A2E8B6E),
        cardFill = Color(0xECFFFFFF),
        rowFill = Color(0xF5FAF8F3),
        sheetFill = Color(0xFAFFFDF9),
        tabBarFill = Color(0xF5FDFCF9),
        borderColor = Color(0x181A1916),
        shadowColor = Color(0x141A1916),
        topHighlight = Color(0xB3FFFFFF),
        textPrimary = Color(0xFF1A1916),
        textSecondary = Color(0xFF57534B),
        textMuted = Color(0xFF8A8479),
        accentStart = Color(0xFF1F6E58),
        accentEnd = Color(0xFF2E8B6E),
        heroStart = Color(0xFF185846),
        heroEnd = Color(0xFF287A61),
        incomePillBg = Color(0xFFE2F4EC),
        incomePillText = Color(0xFF166949),
        expensePillBg = Color(0xFFFBEAE6),
        expensePillText = Color(0xFFB83E27),
        tileIncomeBg = Color(0xFFE6F5EE),
        tileExpenseBg = Color(0xFFFCECE8),
        tileCardDueBg = Color(0xFFFCF2E3),
        isDark = false
    )
}

private fun Long.toCustomColorOrNull(): Color? {
    if (this == 0L) return null
    return Color(this.toInt())
}

@Composable
fun MoneyTrackTheme(
    settings: UserSettingsState = UserSettingsState(),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val customAccent = settings.customAccentHex.toCustomColorOrNull()
    val accentStart = customAccent ?: Color(settings.accentColor.startHex)
    val accentEnd = customAccent?.copy(
        red = (customAccent.red * 1.12f).coerceAtMost(1f),
        green = (customAccent.green * 1.12f).coerceAtMost(1f),
        blue = (customAccent.blue * 1.12f).coerceAtMost(1f)
    ) ?: Color(settings.accentColor.endHex)

    val customPrimaryText = settings.customPrimaryTextHex.toCustomColorOrNull()
    val customSecondaryText = settings.customSecondaryTextHex.toCustomColorOrNull()
    val customCardFill = settings.customCardSurfaceHex.toCustomColorOrNull()

    val tokens = if (useDark) {
        GlassTokens(
            bgTop = Color(0xFF111214),
            bgMid = Color(0xFF141619),
            bgBottom = Color(0xFF181A1E),
            orbPrimary = accentStart.copy(alpha = 0.16f),
            orbSecondary = accentEnd.copy(alpha = 0.12f),
            orbTertiary = Color(0x14FFFFFF),
            cardFill = customCardFill ?: Color(0xCC1C1E22),
            rowFill = customCardFill?.copy(alpha = 0.88f) ?: Color(0xD923262B),
            sheetFill = customCardFill?.copy(alpha = 0.96f) ?: Color(0xF51E2025),
            tabBarFill = Color(0xEB191B1F),
            borderColor = Color(0x22FFFFFF),
            shadowColor = Color(0x52000000),
            topHighlight = Color(0x16FFFFFF),
            textPrimary = customPrimaryText ?: Color(0xFFF3F1EC),
            textSecondary = customSecondaryText ?: Color(0xFFB5B0A6),
            textMuted = customSecondaryText?.copy(alpha = 0.72f) ?: Color(0xFF837F77),
            accentStart = accentStart,
            accentEnd = accentEnd,
            heroStart = accentStart.copy(alpha = 0.92f),
            heroEnd = accentEnd.copy(alpha = 0.85f),
            incomePillBg = Color(0xFF163326),
            incomePillText = Color(0xFF4CC38A),
            expensePillBg = Color(0xFF3A1D1B),
            expensePillText = Color(0xFFF07167),
            tileIncomeBg = Color(0xFF173024),
            tileExpenseBg = Color(0xFF351C1A),
            tileCardDueBg = Color(0xFF362814),
            isDark = true
        )
    } else {
        GlassTokens(
            bgTop = Color(0xFFF8F6F1),
            bgMid = Color(0xFFF4F1EA),
            bgBottom = Color(0xFFEEEAE0),
            orbPrimary = accentStart.copy(alpha = 0.14f),
            orbSecondary = accentEnd.copy(alpha = 0.11f),
            orbTertiary = Color(0x14D4A24C),
            cardFill = customCardFill ?: Color(0xECFFFFFF),
            rowFill = customCardFill?.copy(alpha = 0.92f) ?: Color(0xF5FAF8F3),
            sheetFill = customCardFill?.copy(alpha = 0.98f) ?: Color(0xFAFFFDF9),
            tabBarFill = Color(0xF5FDFCF9),
            borderColor = Color(0x181A1916),
            shadowColor = Color(0x141A1916),
            topHighlight = Color(0xB3FFFFFF),
            textPrimary = customPrimaryText ?: Color(0xFF1A1916),
            textSecondary = customSecondaryText ?: Color(0xFF57534B),
            textMuted = customSecondaryText?.copy(alpha = 0.75f) ?: Color(0xFF8A8479),
            accentStart = accentStart,
            accentEnd = accentEnd,
            heroStart = accentStart,
            heroEnd = accentEnd,
            incomePillBg = Color(0xFFE2F4EC),
            incomePillText = Color(0xFF166949),
            expensePillBg = Color(0xFFFBEAE6),
            expensePillText = Color(0xFFB83E27),
            tileIncomeBg = Color(0xFFE6F5EE),
            tileExpenseBg = Color(0xFFFCECE8),
            tileCardDueBg = Color(0xFFFCF2E3),
            isDark = false
        )
    }

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = tokens.accentStart,
            onPrimary = Color(0xFF14120D),
            primaryContainer = tokens.accentStart.copy(alpha = 0.22f),
            onPrimaryContainer = tokens.textPrimary,
            secondary = tokens.textSecondary,
            background = tokens.bgTop,
            onBackground = tokens.textPrimary,
            surface = tokens.cardFill,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.rowFill,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.borderColor,
            error = tokens.expensePillText
        )
    } else {
        lightColorScheme(
            primary = tokens.accentStart,
            onPrimary = Color.White,
            primaryContainer = tokens.accentStart.copy(alpha = 0.14f),
            onPrimaryContainer = tokens.textPrimary,
            secondary = tokens.textSecondary,
            background = tokens.bgTop,
            onBackground = tokens.textPrimary,
            surface = tokens.cardFill,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.rowFill,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.borderColor,
            error = tokens.expensePillText
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    CompositionLocalProvider(LocalGlassTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MoneyTrackTypography,
            content = content
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val fill = if (elevated) tokens.sheetFill else tokens.cardFill

    Surface(
        modifier = modifier,
        shape = shape,
        color = fill,
        border = BorderStroke(0.75.dp, tokens.borderColor),
        shadowElevation = if (elevated) 2.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(tokens.topHighlight, Color.Transparent)
                    )
                )
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun Modifier.hairlineGlass(
    shape: Shape = RoundedCornerShape(20.dp),
    borderWidth: Dp = 0.75.dp
): Modifier {
    val tokens = LocalGlassTokens.current
    return this
        .clip(shape)
        .background(tokens.cardFill)
        .border(borderWidth, tokens.borderColor, shape)
}
