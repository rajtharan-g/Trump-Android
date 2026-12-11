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
data class ClubColors(
    val bgTop: Color,
    val bgBase: Color,
    val bgWarmEnd: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val modalHeaderBg: Color,
    val border: Color,
    val subtleBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val goldAccent: Color,
    val brightGold: Color,
    val softGoldTint: Color,
    val success: Color,
    val danger: Color,
    val primaryBtnGradient: Pair<Color, Color>,
    val cardFaceGradient: Pair<Color, Color>,
    val primaryBtnText: Color,
    val seatBadgeBg: Color,
    val shadowTint: Color,
    val isDark: Boolean
) {
    val primaryBtnTop: Color get() = primaryBtnGradient.first
    val primaryBtnBottom: Color get() = primaryBtnGradient.second

    val medallionGold: Color get() = if (isDark) goldAccent else Color(0xFFD4AF37)
    val ivoryPanel: Color get() = if (isDark) surface else Color(0xFFFAF6EE)
    val ivoryControl: Color get() = if (isDark) elevatedSurface else Color(0xFFFAF6EE)
    val parchmentPanel: Color get() = if (isDark) elevatedSurface else Color(0xFFF3E9D2)
    val parchmentAccent: Color get() = if (isDark) softGoldTint else Color(0xFFF3E9D2)
    val mutedLabel: Color get() = if (isDark) textSecondary else Color(0xFF6E5840)
    val antiqueGoldLabel: Color get() = if (isDark) goldAccent else Color(0xFF9A6B1E)
    val bronzeLabel: Color get() = if (isDark) goldAccent else Color(0xFF8A6824)
    val creamPanel: Color get() = if (isDark) surface else Color(0xFFFFFCF5)
    val warmPanel: Color get() = if (isDark) elevatedSurface else Color(0xFFF6EFE0)
    val fieldSurface: Color get() = if (isDark) elevatedSurface else Color.White

    companion object {
        val light = ClubColors(
            bgTop = BeigeLight,
            bgBase = BeigeBase,
            bgWarmEnd = BeigeWarm,
            surface = CreamSurface,
            elevatedSurface = CreamElevated,
            modalHeaderBg = Color(0xFF231709),
            border = CreamBorder,
            subtleBorder = Color(0xFFD5C8B2),
            textPrimary = EspressoPrimary,
            textSecondary = EspressoSecondary,
            goldAccent = BrassGold,
            brightGold = BrassGoldBright,
            softGoldTint = BrassGoldSoft,
            success = ExactGreen,
            danger = DangerCoral,
            primaryBtnGradient = EspressoBtnTop to EspressoBtnBottom,
            cardFaceGradient = CardWhite to CardIvory,
            primaryBtnText = EspressoBtnText,
            seatBadgeBg = CreamSurface,
            shadowTint = EspressoBtnTop,
            isDark = false
        )

        val dark = ClubColors(
            bgTop = DarkBgTop,
            bgBase = DarkBgBase,
            bgWarmEnd = DarkBgWarm,
            surface = DarkSurface,
            elevatedSurface = DarkSurfaceElevated,
            modalHeaderBg = Color(0xFF140E09),
            border = DarkBorder,
            subtleBorder = Color(0xFF3B2C20),
            textPrimary = DarkTextPrimary,
            textSecondary = DarkTextSecondary,
            goldAccent = DarkBrassGold,
            brightGold = DarkBrassGoldBright,
            softGoldTint = DarkBrassGoldSoft,
            success = DarkExactGreen,
            danger = DarkDangerCoral,
            primaryBtnGradient = DarkCtaTop to DarkCtaBottom,
            cardFaceGradient = CreamSurface to CreamSurface,
            primaryBtnText = DarkCtaText,
            seatBadgeBg = Color(0xFF261C14),
            shadowTint = Color.Black,
            isDark = true
        )
    }
}

private val LocalClubColors = staticCompositionLocalOf { ClubColors.light }

private val LightTrumpColorScheme = lightColorScheme(
    primary = ClubColors.light.primaryBtnTop,
    onPrimary = ClubColors.light.primaryBtnText,
    primaryContainer = ClubColors.light.softGoldTint,
    onPrimaryContainer = ClubColors.light.textPrimary,
    secondary = ClubColors.light.goldAccent,
    onSecondary = Color.White,
    secondaryContainer = ClubColors.light.elevatedSurface,
    onSecondaryContainer = ClubColors.light.textPrimary,
    background = ClubColors.light.bgBase,
    onBackground = ClubColors.light.textPrimary,
    surface = ClubColors.light.surface,
    onSurface = ClubColors.light.textPrimary,
    surfaceVariant = ClubColors.light.elevatedSurface,
    onSurfaceVariant = ClubColors.light.textSecondary,
    outline = ClubColors.light.border,
    error = ClubColors.light.danger,
    onError = Color.White
)

private val DarkTrumpColorScheme = darkColorScheme(
    primary = ClubColors.dark.goldAccent,
    onPrimary = ClubColors.dark.primaryBtnText,
    primaryContainer = ClubColors.dark.softGoldTint,
    onPrimaryContainer = ClubColors.dark.textPrimary,
    secondary = ClubColors.dark.brightGold,
    onSecondary = DarkCtaText,
    secondaryContainer = ClubColors.dark.elevatedSurface,
    onSecondaryContainer = ClubColors.dark.textPrimary,
    background = ClubColors.dark.bgBase,
    onBackground = ClubColors.dark.textPrimary,
    surface = ClubColors.dark.surface,
    onSurface = ClubColors.dark.textPrimary,
    surfaceVariant = ClubColors.dark.elevatedSurface,
    onSurfaceVariant = ClubColors.dark.textSecondary,
    outline = ClubColors.dark.border,
    outlineVariant = DarkBorder.copy(alpha = 0.55f),
    surfaceTint = DarkBrassGold,
    surfaceDim = DarkBgBase,
    surfaceBright = DarkSurfaceElevated,
    surfaceContainerLowest = DarkBgBase,
    surfaceContainerLow = DarkBgTop,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceElevated,
    surfaceContainerHighest = Color(0xFF38291E),
    inverseSurface = BeigeLight,
    inverseOnSurface = EspressoPrimary,
    inversePrimary = EspressoBtnTop,
    error = ClubColors.dark.danger,
    onError = Color(0xFF1A0908)
)

object TrumpTheme {
    val colors: ClubColors
        @Composable
        @ReadOnlyComposable
        get() = LocalClubColors.current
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
    val clubColors = if (darkTheme) ClubColors.dark else ClubColors.light
    val materialScheme = if (darkTheme) DarkTrumpColorScheme else LightTrumpColorScheme
    CompositionLocalProvider(LocalClubColors provides clubColors) {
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
