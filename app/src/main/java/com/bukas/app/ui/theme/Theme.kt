package com.bukas.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class BukasExtendedColors(
    val isDark: Boolean,
    val income: Color,
    val incomeSoft: Color,
    val expense: Color,
    val expenseSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val info: Color,
    val infoSoft: Color,
    val border: Color,
    val cardBg: Color,
    val softBg: Color,
    val mutedText: Color,
    val heroSolid: Color
)

private val LightExtended = BukasExtendedColors(
    isDark = false,
    income = BrandEmerald,
    incomeSoft = BrandEmeraldSoft,
    expense = SemanticDanger,
    expenseSoft = SemanticDangerSoft,
    warning = SemanticWarning,
    warningSoft = SemanticWarningSoft,
    info = SemanticInfo,
    infoSoft = SemanticInfoSoft,
    border = BorderHairline,
    cardBg = SurfaceWhite,
    softBg = SurfaceSubtle,
    mutedText = InkSecondary,
    heroSolid = BrandEmeraldDark
)

private val DarkExtended = BukasExtendedColors(
    isDark = true,
    income = DarkEmerald,
    incomeSoft = DarkEmeraldSoft,
    expense = DarkDanger,
    expenseSoft = DarkDangerSoft,
    warning = DarkWarning,
    warningSoft = DarkWarningSoft,
    info = DarkInfo,
    infoSoft = DarkInfoSoft,
    border = BorderDark,
    cardBg = SurfaceDark,
    softBg = SurfaceDarkElevated,
    mutedText = InkDarkSecondary,
    heroSolid = DarkEmeraldHero
)

val LocalBukasColors = staticCompositionLocalOf { LightExtended }

private val LightColorScheme = lightColorScheme(
    primary = BrandEmerald,
    onPrimary = Color.White,
    primaryContainer = BrandEmeraldSoft,
    onPrimaryContainer = BrandEmeraldDark,
    secondary = InkPrimary,
    onSecondary = Color.White,
    secondaryContainer = SurfaceSubtle,
    onSecondaryContainer = InkPrimary,
    tertiary = SemanticWarning,
    onTertiary = Color.White,
    tertiaryContainer = SemanticWarningSoft,
    onTertiaryContainer = SemanticWarning,
    background = CanvasLight,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = InkSecondary,
    outline = BorderHairline,
    error = SemanticDanger,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmerald,
    onPrimary = Color(0xFF04261D),
    primaryContainer = DarkEmeraldSoft,
    onPrimaryContainer = DarkEmerald,
    secondary = InkDarkPrimary,
    onSecondary = CanvasDark,
    secondaryContainer = SurfaceDarkElevated,
    onSecondaryContainer = InkDarkPrimary,
    tertiary = DarkWarning,
    onTertiary = Color(0xFF281A04),
    tertiaryContainer = DarkWarningSoft,
    onTertiaryContainer = DarkWarning,
    background = CanvasDark,
    onBackground = InkDarkPrimary,
    surface = SurfaceDark,
    onSurface = InkDarkPrimary,
    surfaceVariant = SurfaceDarkElevated,
    onSurfaceVariant = InkDarkSecondary,
    outline = BorderDark,
    error = DarkDanger,
    onError = Color(0xFF3A1211)
)

@Composable
fun BukasTheme(
    themeMode: String = "SYSTEM",
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }
    val scheme = if (useDark) DarkColorScheme else LightColorScheme
    val ext = if (useDark) DarkExtended else LightExtended

    CompositionLocalProvider(LocalBukasColors provides ext) {
        MaterialTheme(
            colorScheme = scheme,
            typography = BukasTypography,
            content = content
        )
    }
}

object BukasThemeDefaults {
    val colors: BukasExtendedColors
        @Composable
        get() = LocalBukasColors.current
}
