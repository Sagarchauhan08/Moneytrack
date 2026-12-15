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
import com.moneytrack.data.preferences.AppAccentColor
import com.moneytrack.data.preferences.AppThemeMode
import com.moneytrack.data.preferences.UserSettingsState

enum class MoneyTrackPreset(val displayName: String, val isDark: Boolean) {
    WARM_SAND("Warm Sand", false),
    SAGE_MINT("Sage Ledger", false),
    OBSIDIAN_GOLD("Obsidian Gold", true),
    ESPRESSO_BRONZE("Espresso Glass", true)
}

@Immutable
data class GlassTokens(
    val canvasStart: Color,
    val canvasEnd: Color,
    val cardFill: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val highlightTop: Color,
    val pillFill: Color,
    val navBarFill: Color,
    val navBarBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentSoft: Color,
    val positive: Color,
    val positiveSoft: Color,
    val negative: Color,
    val negativeSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val isDark: Boolean
)

val LocalGlassTokens = staticCompositionLocalOf {
    GlassTokens(
        canvasStart = Color(0xFFF7F5F0),
        canvasEnd = Color(0xFFF1EDE4),
        cardFill = Color(0xEBFFFFFF),
        cardElevated = Color(0xF7FFFDF9),
        cardBorder = Color(0x161A1916),
        highlightTop = Color(0x99FFFFFF),
        pillFill = Color(0xFFF0ECE1),
        navBarFill = Color(0xF2FDFCF9),
        navBarBorder = Color(0x1A1A1916),
        textPrimary = Color(0xFF1A1916),
        textSecondary = Color(0xFF635F57),
        accent = Color(0xFF1F6E58),
        accentSoft = Color(0xFFD9EFE7),
        positive = Color(0xFF1B7A56),
        positiveSoft = Color(0xFFE2F4EC),
        negative = Color(0xFFC84B31),
        negativeSoft = Color(0xFFFBEAE6),
        warning = Color(0xFFB86E14),
        warningSoft = Color(0xFFFCF1E1),
        isDark = false
    )
}

fun parseHexColorOrNull(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val colorInt = when (cleaned.length) {
            6 -> (0xFF000000 or cleaned.toLong(16)).toInt()
            8 -> cleaned.toLong(16).toInt()
            else -> return null
        }
        Color(colorInt)
    } catch (_: Exception) {
        null
    }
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

    val baseAccent = parseHexColorOrNull(settings.customAccentHex)
        ?: parseHexColorOrNull(settings.accentColor.startHex)
        ?: if (useDark) Color(0xFFE2B86B) else Color(0xFF1F6E58)

    val customPrimaryText = parseHexColorOrNull(settings.customPrimaryTextHex)
    val customSecondaryText = parseHexColorOrNull(settings.customSecondaryTextHex)
    val customCardFill = parseHexColorOrNull(settings.customCardSurfaceHex)

    val tokens = if (useDark) {
        GlassTokens(
            canvasStart = Color(0xFF111214),
            canvasEnd = Color(0xFF17181C),
            cardFill = customCardFill ?: Color(0xCC1C1E22),
            cardElevated = customCardFill?.copy(alpha = 0.94f) ?: Color(0xE625282D),
            cardBorder = Color(0x1FFFFFFF),
            highlightTop = Color(0x14FFFFFF),
            pillFill = Color(0xFF26282D),
            navBarFill = Color(0xEB191B1E),
            navBarBorder = Color(0x24FFFFFF),
            textPrimary = customPrimaryText ?: Color(0xFFF3F1EC),
            textSecondary = customSecondaryText ?: Color(0xFF9E9B93),
            accent = baseAccent,
            accentSoft = baseAccent.copy(alpha = 0.18f),
            positive = Color(0xFF4CC38A),
            positiveSoft = Color(0xFF163326),
            negative = Color(0xFFF07167),
            negativeSoft = Color(0xFF3A1D1B),
            warning = Color(0xFFF2B359),
            warningSoft = Color(0xFF382A14),
            isDark = true
        )
    } else {
        GlassTokens(
            canvasStart = Color(0xFFF7F5F0),
            canvasEnd = Color(0xFFF1EDE4),
            cardFill = customCardFill ?: Color(0xEBFFFFFF),
            cardElevated = customCardFill?.copy(alpha = 0.97f) ?: Color(0xF7FFFDF9),
            cardBorder = Color(0x161A1916),
            highlightTop = Color(0x99FFFFFF),
            pillFill = Color(0xFFF0ECE1),
            navBarFill = Color(0xF2FDFCF9),
            navBarBorder = Color(0x1A1A1916),
            textPrimary = customPrimaryText ?: Color(0xFF1A1916),
            textSecondary = customSecondaryText ?: Color(0xFF635F57),
            accent = baseAccent,
            accentSoft = baseAccent.copy(alpha = 0.14f),
            positive = Color(0xFF1B7A56),
            positiveSoft = Color(0xFFE2F4EC),
            negative = Color(0xFFC84B31),
            negativeSoft = Color(0xFFFBEAE6),
            warning = Color(0xFFB86E14),
            warningSoft = Color(0xFFFCF1E1),
            isDark = false
        )
    }

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = Color(0xFF1A1408),
            primaryContainer = tokens.accentSoft,
            onPrimaryContainer = tokens.textPrimary,
            secondary = tokens.textSecondary,
            background = tokens.canvasStart,
            onBackground = tokens.textPrimary,
            surface = tokens.cardFill,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.pillFill,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.cardBorder,
            error = tokens.negative
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = Color.White,
            primaryContainer = tokens.accentSoft,
            onPrimaryContainer = tokens.textPrimary,
            secondary = tokens.textSecondary,
            background = tokens.canvasStart,
            onBackground = tokens.textPrimary,
            surface = tokens.cardFill,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.pillFill,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.cardBorder,
            error = tokens.negative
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
    val fill = if (elevated) tokens.cardElevated else tokens.cardFill

    Surface(
        modifier = modifier,
        shape = shape,
        color = fill,
        border = BorderStroke(0.75.dp, tokens.cardBorder),
        shadowElevation = if (elevated) 2.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(tokens.highlightTop, Color.Transparent)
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
        .border(borderWidth, tokens.cardBorder, shape)
}
