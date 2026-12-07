package com.r2vstudios.trump.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class TrumpColors(
    val bgTop: Color,
    val bgBase: Color,
    val bgWarm: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val gold: Color,
    val goldBright: Color,
    val goldSoft: Color,
    val exactGreen: Color,
    val dangerCoral: Color,
    val ctaTop: Color,
    val ctaBottom: Color,
    val ctaText: Color,
    val seatBadgeBg: Color,
    val isDark: Boolean
)

val LightTrumpColors = TrumpColors(
    bgTop = BeigeLight,
    bgBase = BeigeBase,
    bgWarm = BeigeWarm,
    surface = CreamSurface,
    surfaceElevated = CreamElevated,
    border = CreamBorder,
    textPrimary = EspressoPrimary,
    textSecondary = EspressoSecondary,
    gold = BrassGold,
    goldBright = BrassGoldBright,
    goldSoft = BrassGoldSoft,
    exactGreen = ExactGreen,
    dangerCoral = DangerCoral,
    ctaTop = EspressoBtnTop,
    ctaBottom = EspressoBtnBottom,
    ctaText = EspressoBtnText,
    seatBadgeBg = CreamSurface,
    isDark = false
)

val DarkTrumpColors = TrumpColors(
    bgTop = DarkBgTop,
    bgBase = DarkBgBase,
    bgWarm = DarkBgWarm,
    surface = DarkSurface,
    surfaceElevated = DarkSurfaceElevated,
    border = DarkBorder,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    gold = DarkBrassGold,
    goldBright = DarkBrassGoldBright,
    goldSoft = DarkBrassGoldSoft,
    exactGreen = DarkExactGreen,
    dangerCoral = DarkDangerCoral,
    ctaTop = DarkCtaTop,
    ctaBottom = DarkCtaBottom,
    ctaText = DarkCtaText,
    seatBadgeBg = Color(0xFF261C14),
    isDark = true
)

val LocalTrumpColors = staticCompositionLocalOf { LightTrumpColors }

private val LightTrumpColorScheme = lightColorScheme(
    primary = EspressoBtnTop,
    onPrimary = EspressoBtnText,
    primaryContainer = BrassGoldSoft,
    onPrimaryContainer = EspressoPrimary,
    secondary = BrassGold,
    onSecondary = Color.White,
    secondaryContainer = CreamElevated,
    onSecondaryContainer = EspressoPrimary,
    background = BeigeBase,
    onBackground = EspressoPrimary,
    surface = CreamSurface,
    onSurface = EspressoPrimary,
    surfaceVariant = CreamElevated,
    onSurfaceVariant = EspressoSecondary,
    outline = CreamBorder,
    error = DangerCoral,
    onError = Color.White
)

private val DarkTrumpColorScheme = darkColorScheme(
    primary = DarkBrassGold,
    onPrimary = DarkCtaText,
    primaryContainer = DarkBrassGoldSoft,
    onPrimaryContainer = DarkTextPrimary,
    secondary = DarkBrassGoldBright,
    onSecondary = DarkCtaText,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = DarkTextPrimary,
    background = DarkBgBase,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    error = DarkDangerCoral,
    onError = Color(0xFF1A0908)
)

object TrumpTheme {
    val colors: TrumpColors
        @Composable
        @ReadOnlyComposable
        get() = LocalTrumpColors.current
}

@Composable
fun TrumpTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val trumpColors = if (darkTheme) DarkTrumpColors else LightTrumpColors
    val materialScheme = if (darkTheme) DarkTrumpColorScheme else LightTrumpColorScheme
    CompositionLocalProvider(LocalTrumpColors provides trumpColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = TrumpTypography,
            content = content
        )
    }
}
