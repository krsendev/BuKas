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
    val heroStart: Color,
    val heroEnd: Color
)

private val LightExtended = BukasExtendedColors(
    isDark = false,
    income = DeepEmerald,
    incomeSoft = DeepEmeraldSoft,
    expense = WarmTerracotta,
    expenseSoft = WarmTerracottaSoft,
    warning = AmberOchre,
    warningSoft = AmberOchreSoft,
    info = SlateBlue,
    infoSoft = SlateBlueSoft,
    border = WarmBorder,
    cardBg = PureSurface,
    softBg = SoftSurface,
    mutedText = MutedSlate,
    heroStart = Color(0xFF0E5A47),
    heroEnd = Color(0xFF177D63)
)

private val DarkExtended = BukasExtendedColors(
    isDark = true,
    income = DarkEmerald,
    incomeSoft = DarkEmeraldSoft,
    expense = DarkTerracotta,
    expenseSoft = DarkTerracottaSoft,
    warning = DarkAmber,
    warningSoft = DarkAmberSoft,
    info = DarkSlateBlue,
    infoSoft = DarkSlateBlueSoft,
    border = DarkBorder,
    cardBg = DarkSurface,
    softBg = DarkElevated,
    mutedText = DarkMutedInk,
    heroStart = Color(0xFF123F33),
    heroEnd = Color(0xFF1A5746)
)

val LocalBukasColors = staticCompositionLocalOf { LightExtended }

private val LightColorScheme = lightColorScheme(
    primary = DeepEmerald,
    onPrimary = Color.White,
    primaryContainer = DeepEmeraldSoft,
    onPrimaryContainer = DeepEmerald,
    secondary = AmberOchre,
    onSecondary = Color.White,
    secondaryContainer = AmberOchreSoft,
    onSecondaryContainer = Color(0xFF7A4E04),
    tertiary = WarmTerracotta,
    onTertiary = Color.White,
    tertiaryContainer = WarmTerracottaSoft,
    onTertiaryContainer = WarmTerracotta,
    background = WarmAlabaster,
    onBackground = InkCharcoal,
    surface = PureSurface,
    onSurface = InkCharcoal,
    surfaceVariant = SoftSurface,
    onSurfaceVariant = MutedSlate,
    outline = WarmBorder,
    error = WarmTerracotta,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmerald,
    onPrimary = Color(0xFF06251C),
    primaryContainer = DarkEmeraldSoft,
    onPrimaryContainer = DarkEmerald,
    secondary = DarkAmber,
    onSecondary = Color(0xFF2E1F05),
    secondaryContainer = DarkAmberSoft,
    onSecondaryContainer = DarkAmber,
    tertiary = DarkTerracotta,
    onTertiary = Color(0xFF2E100A),
    tertiaryContainer = DarkTerracottaSoft,
    onTertiaryContainer = DarkTerracotta,
    background = ObsidianSlate,
    onBackground = OffWhiteInk,
    surface = DarkSurface,
    onSurface = OffWhiteInk,
    surfaceVariant = DarkElevated,
    onSurfaceVariant = DarkMutedInk,
    outline = DarkBorder,
    error = DarkTerracotta,
    onError = Color(0xFF2E100A)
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
