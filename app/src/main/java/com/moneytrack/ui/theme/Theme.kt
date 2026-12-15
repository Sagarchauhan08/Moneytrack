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

enum class MoneyTrackPreset(val displayName: String, val isDark: Boolean) {
    WARM_SAND("Warm Sand", false),
    SAGE_MINT("Sage Ledger", false),
    OBSIDIAN_GOLD("Obsidian Gold", true),
    ESPRESSO_BRONZE("Espresso Glass", true)
}

@Immutable
data class ExtendedColors(
    val glassSurface: Color,
    val glassElevated: Color,
    val glassHighlight: Color,
    val hairlineBorder: Color,
    val incomeGreen: Color,
    val incomeContainer: Color,
    val expenseCoral: Color,
    val expenseContainer: Color,
    val creditAmber: Color,
    val creditContainer: Color,
    val passThroughSlate: Color,
    val passThroughContainer: Color,
    val customPhraseBg: Color
)

val LocalExtendedColors = staticCompositionLocalOf {
    ExtendedColors(
        glassSurface = Color.Unspecified,
        glassElevated = Color.Unspecified,
        glassHighlight = Color.Unspecified,
        hairlineBorder = Color.Unspecified,
        incomeGreen = Color.Unspecified,
        incomeContainer = Color.Unspecified,
        expenseCoral = Color.Unspecified,
        expenseContainer = Color.Unspecified,
        creditAmber = Color.Unspecified,
        creditContainer = Color.Unspecified,
        passThroughSlate = Color.Unspecified,
        passThroughContainer = Color.Unspecified,
        customPhraseBg = Color.Unspecified
    )
}

// --- Preset Palettes ---

private val WarmSandLightScheme = lightColorScheme(
    primary = Color(0xFF1F6E58),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9EFE7),
    onPrimaryContainer = Color(0xFF0A382B),
    secondary = Color(0xFF6E5D4F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF0E6DC),
    onSecondaryContainer = Color(0xFF2B2118),
    background = Color(0xFFF7F5F0),
    onBackground = Color(0xFF1A1916),
    surface = Color(0xFFFDFCF9),
    onSurface = Color(0xFF1A1916),
    surfaceVariant = Color(0xFFEDE9E0),
    onSurfaceVariant = Color(0xFF635F57),
    outline = Color(0xFFD6D0C4),
    error = Color(0xFFC44536)
)

private val WarmSandExtended = ExtendedColors(
    glassSurface = Color(0xEBFFFFFF),
    glassElevated = Color(0xF7FFFDF9),
    glassHighlight = Color(0x99FFFFFF),
    hairlineBorder = Color(0x161A1916),
    incomeGreen = Color(0xFF1B7A56),
    incomeContainer = Color(0xFFE2F4EC),
    expenseCoral = Color(0xFFC84B31),
    expenseContainer = Color(0xFFFBEAE6),
    creditAmber = Color(0xFFB86E14),
    creditContainer = Color(0xFFFCF1E1),
    passThroughSlate = Color(0xFF52606D),
    passThroughContainer = Color(0xFFEBF0F5),
    customPhraseBg = Color(0xFFF0ECE1)
)

private val SageMintLightScheme = lightColorScheme(
    primary = Color(0xFF236B52),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD5EDE3),
    onPrimaryContainer = Color(0xFF0B3627),
    secondary = Color(0xFF4A635A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE3ECE8),
    onSecondaryContainer = Color(0xFF182A23),
    background = Color(0xFFF3F6F4),
    onBackground = Color(0xFF141D19),
    surface = Color(0xFFFAFDFB),
    onSurface = Color(0xFF141D19),
    surfaceVariant = Color(0xFFE4ECE7),
    onSurfaceVariant = Color(0xFF53635C),
    outline = Color(0xFFC7D4CD),
    error = Color(0xFFC44536)
)

private val SageMintExtended = ExtendedColors(
    glassSurface = Color(0xEAFAFDFA),
    glassElevated = Color(0xF7FFFFFF),
    glassHighlight = Color(0x99FFFFFF),
    hairlineBorder = Color(0x16141D19),
    incomeGreen = Color(0xFF177853),
    incomeContainer = Color(0xFFDCF3E9),
    expenseCoral = Color(0xFFC44933),
    expenseContainer = Color(0xFFFBE9E6),
    creditAmber = Color(0xFFB36B12),
    creditContainer = Color(0xFFFCF0DF),
    passThroughSlate = Color(0xFF4F5E6B),
    passThroughContainer = Color(0xFFE8EEF3),
    customPhraseBg = Color(0xFFE4EDE8)
)

private val ObsidianGoldDarkScheme = darkColorScheme(
    primary = Color(0xFFE2B86B),
    onPrimary = Color(0xFF261A04),
    primaryContainer = Color(0xFF3E3016),
    onPrimaryContainer = Color(0xFFF9E2B6),
    secondary = Color(0xFFB8B2A6),
    onSecondary = Color(0xFF23211D),
    secondaryContainer = Color(0xFF2C2A25),
    onSecondaryContainer = Color(0xFFE5DFD3),
    background = Color(0xFF111214),
    onBackground = Color(0xFFF3F1EC),
    surface = Color(0xFF191B1E),
    onSurface = Color(0xFFF3F1EC),
    surfaceVariant = Color(0xFF24272B),
    onSurfaceVariant = Color(0xFF9E9B93),
    outline = Color(0xFF36393F),
    error = Color(0xFFE86F61)
)

private val ObsidianGoldExtended = ExtendedColors(
    glassSurface = Color(0xCC1C1E22),
    glassElevated = Color(0xE625282D),
    glassHighlight = Color(0x14FFFFFF),
    hairlineBorder = Color(0x1FFFFFFF),
    incomeGreen = Color(0xFF4CC38A),
    incomeContainer = Color(0xFF163326),
    expenseCoral = Color(0xFFF07167),
    expenseContainer = Color(0xFF3A1D1B),
    creditAmber = Color(0xFFF2B359),
    creditContainer = Color(0xFF382A14),
    passThroughSlate = Color(0xFF94A3B8),
    passThroughContainer = Color(0xFF202934),
    customPhraseBg = Color(0xFF26282D)
)

private val EspressoBronzeDarkScheme = darkColorScheme(
    primary = Color(0xFFD99B66),
    onPrimary = Color(0xFF291606),
    primaryContainer = Color(0xFF422915),
    onPrimaryContainer = Color(0xFFF7DEC8),
    secondary = Color(0xFFC2B5A8),
    onSecondary = Color(0xFF29221B),
    secondaryContainer = Color(0xFF332B24),
    onSecondaryContainer = Color(0xFFEDE2D8),
    background = Color(0xFF151210),
    onBackground = Color(0xFFF5EFEA),
    surface = Color(0xFF1E1A17),
    onSurface = Color(0xFFF5EFEA),
    surfaceVariant = Color(0xFF2B2521),
    onSurfaceVariant = Color(0xFFA89D94),
    outline = Color(0xFF3F3731),
    error = Color(0xFFE86F61)
)

private val EspressoBronzeExtended = ExtendedColors(
    glassSurface = Color(0xCC211C19),
    glassElevated = Color(0xE62B2521),
    glassHighlight = Color(0x14FFF5EB),
    hairlineBorder = Color(0x1FF5EFEA),
    incomeGreen = Color(0xFF52C48D),
    incomeContainer = Color(0xFF183326),
    expenseCoral = Color(0xFFEF7468),
    expenseContainer = Color(0xFF3B1E1B),
    creditAmber = Color(0xFFF0B158),
    creditContainer = Color(0xFF3A2914),
    passThroughSlate = Color(0xFF9AA5B1),
    passThroughContainer = Color(0xFF24292E),
    customPhraseBg = Color(0xFF2C2622)
)

@Composable
fun MoneyTrackTheme(
    preset: MoneyTrackPreset = MoneyTrackPreset.WARM_SAND,
    followSystemDark: Boolean = false,
    customAccent: Color? = null,
    customTextPrimary: Color? = null,
    customPhraseBackground: Color? = null,
    content: @Composable () -> Unit
) {
    val activePreset = if (followSystemDark) {
        if (isSystemInDarkTheme()) MoneyTrackPreset.OBSIDIAN_GOLD else MoneyTrackPreset.WARM_SAND
    } else {
        preset
    }

    val baseScheme = when (activePreset) {
        MoneyTrackPreset.WARM_SAND -> WarmSandLightScheme
        MoneyTrackPreset.SAGE_MINT -> SageMintLightScheme
        MoneyTrackPreset.OBSIDIAN_GOLD -> ObsidianGoldDarkScheme
        MoneyTrackPreset.ESPRESSO_BRONZE -> EspressoBronzeDarkScheme
    }

    val baseExtended = when (activePreset) {
        MoneyTrackPreset.WARM_SAND -> WarmSandExtended
        MoneyTrackPreset.SAGE_MINT -> SageMintExtended
        MoneyTrackPreset.OBSIDIAN_GOLD -> ObsidianGoldExtended
        MoneyTrackPreset.ESPRESSO_BRONZE -> EspressoBronzeExtended
    }

    // Apply optional user-customized overrides from AppPreferences
    val colorScheme = baseScheme.copy(
        primary = customAccent ?: baseScheme.primary,
        onBackground = customTextPrimary ?: baseScheme.onBackground,
        onSurface = customTextPrimary ?: baseScheme.onSurface
    )

    val extendedColors = baseExtended.copy(
        customPhraseBg = customPhraseBackground ?: baseExtended.customPhraseBg
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !activePreset.isDark
            controller.isAppearanceLightNavigationBars = !activePreset.isDark
        }
    }

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MoneyTrackTypography,
            content = content
        )
    }
}

object MoneyTrackThemeTokens {
    val colors: ExtendedColors
        @Composable
        get() = LocalExtendedColors.current
}

// --- Hairline Glass Card & Modifier Primitives ---

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val ext = MoneyTrackThemeTokens.colors
    val fill = if (elevated) ext.glassElevated else ext.glassSurface

    Surface(
        modifier = modifier,
        shape = shape,
        color = fill,
        border = BorderStroke(0.75.dp, ext.hairlineBorder),
        shadowElevation = if (elevated) 2.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ext.glassHighlight, Color.Transparent)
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
    val ext = MoneyTrackThemeTokens.colors
    return this
        .clip(shape)
        .background(ext.glassSurface)
        .border(borderWidth, ext.hairlineBorder, shape)
}
