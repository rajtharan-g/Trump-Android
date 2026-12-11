package com.r2vstudios.trump.ui.theme

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
    val shadowTint: Color,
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
    shadowTint = EspressoBtnTop,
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
    shadowTint = Color.Black,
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

/** Soft warm-espresso shadow in Light mode and deep ambient shadow in Dark mode. */
@Composable
fun Modifier.trumpShadow(
    elevation: Dp,
    shape: Shape = RoundedCornerShape(16.dp)
): Modifier {
    val tint = TrumpTheme.colors.shadowTint
    return shadow(
        elevation = elevation,
        shape = shape,
        ambientColor = tint,
        spotColor = tint
    )
}

private data object NoTouchIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = object : Modifier.Node() {}
}

@OptIn(ExperimentalMaterial3Api::class)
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
            typography = TrumpTypography
        ) {
            CompositionLocalProvider(
                LocalIndication provides NoTouchIndication,
                LocalRippleConfiguration provides null,
                content = content
            )
        }
    }
}
