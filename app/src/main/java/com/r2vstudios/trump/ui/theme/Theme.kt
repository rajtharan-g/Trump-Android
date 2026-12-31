package com.r2vstudios.trump.ui.theme

import kotlinx.coroutines.launch
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import android.provider.Settings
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.r2vstudios.trump.ui.components.TactileButtonTone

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
    val modalTitle: Color get() = if (isDark) textPrimary else CardIvory
    val modalEyebrow: Color get() = if (isDark) brightGold else medallionGold
    val modalControl: Color get() = if (isDark) elevatedSurface else Color(0xFF3A2B1E)
    val modalControlBorder: Color get() = if (isDark) border else Color(0xFF806437)

    fun dialogHeaderBrush(customColor: Color?): Brush {
        val solid = if (isDark) modalHeaderBg else customColor
        return Brush.verticalGradient(
            if (solid == null) listOf(primaryBtnTop, primaryBtnBottom) else listOf(solid, solid)
        )
    }

    fun dialogTitle(customColor: Color? = null): Color =
        if (isDark) textPrimary else customColor ?: EspressoBtnText

    fun dialogEyebrow(customColor: Color?): Color =
        (if (isDark) null else customColor) ?: brightGold

    val dialogCloseSurface: Color get() = Color.White.copy(alpha = 0.14f)
    val dialogCloseBorder: Color get() = goldAccent.copy(alpha = 0.65f)
    val actionSurface: Color get() = if (isDark) primaryBtnTop else modalHeaderBg
    val onActionSurface: Color get() = if (isDark) primaryBtnText else CardIvory
    val controlText: Color get() = if (isDark) textPrimary else modalHeaderBg
    val fieldBorder: Color get() = if (isDark) border else subtleBorder
    val outlinedFieldSurface: Color get() = if (isDark) elevatedSurface else Color.Transparent
    val decorativeRedSuit: Color get() = if (isDark) Color(0xFFFF6B63) else SuitRed
    val decorativeBlackSuit: Color get() = if (isDark) textPrimary else SuitBlack
    val setupSelectionBackground: Color get() = if (isDark) softGoldTint else primaryBtnTop
    val setupSelectionText: Color get() = if (isDark) brightGold else primaryBtnText
    val destructiveAccent: Color get() = if (isDark) danger else Color(0xFFC93B2B)
    val onDestructiveAccent: Color get() = if (isDark) Color(0xFF1A0908) else CardIvory
    val onDanger: Color get() = if (isDark) onDestructiveAccent else Color.White
    val onSuccess: Color get() = if (isDark) DarkCtaText else Color.White
    val connectedAccountIcon: Color get() = if (isDark) success else Color(0xFF01875F)
    val selectionBadge: Color get() = if (isDark) success else Color(0xFF147D59)
    val navigationIcon: Color get() = if (isDark) Color.White else Color(0xFFC89D54)
    val mutedGoldBorder: Color get() = if (isDark) border else Color(0xFFDFC48C)
    val neutralTrack: Color get() = if (isDark) border else Color(0xFFE5DCC5)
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
            modalHeaderBg = Color(0xFF291B13),
            border = DarkBorder,
            subtleBorder = Color(0xFF705540),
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
            seatBadgeBg = Color(0xFF39281E),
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
    tertiary = ClubColors.dark.textSecondary,
    onTertiary = ClubColors.dark.primaryBtnText,
    tertiaryContainer = ClubColors.dark.elevatedSurface,
    onTertiaryContainer = ClubColors.dark.textPrimary,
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
    surfaceContainerHighest = Color(0xFF553E2F),
    inverseSurface = BeigeLight,
    inverseOnSurface = EspressoPrimary,
    inversePrimary = EspressoBtnTop,
    error = ClubColors.dark.danger,
    onError = ClubColors.dark.onDanger,
    errorContainer = Color(0xFF542923),
    onErrorContainer = Color(0xFFFFDAD3)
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

/** Presses content in slightly on touch. Tall areas such as dialog backdrops stay still. */
private data object PressIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = PressNode(interactionSource)
}

private class PressNode(private val interactionSource: InteractionSource) : Modifier.Node(), DrawModifierNode {
    private val pressed = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            var presses = 0
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> presses++
                    is PressInteraction.Release, is PressInteraction.Cancel -> presses--
                }
                launch { pressed.animateTo(if (presses > 0) 1f else 0f, tween(if (presses > 0) 70 else 140)) }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val amount = pressed.value
        if (amount == 0f || size.height > 200.dp.toPx()) {
            drawContent()
            return
        }
        val inset = 2.dp.toPx() * amount
        val widest = maxOf(size.width, size.height).coerceAtLeast(1f)
        scale(1f - inset * 2 / widest) { this@draw.drawContent() }
    }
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
                LocalIndication provides PressIndication,
                LocalRippleConfiguration provides RippleConfiguration(
                    color = clubColors.goldAccent,
                    rippleAlpha = RippleAlpha(0.10f, 0.10f, 0.06f, 0.12f)
                ),
                content = content
            )
        }
    }
}


internal data class TactileButtonColors(
    val surfaceBrush: Brush,
    val topSheenColor: Color,
    val bottomCushionColor: Color,
    val borderBrush: Brush,
    val textColor: Color
)

internal fun ClubColors.tactileButtonColors(tone: TactileButtonTone): TactileButtonColors {
    val surfaceBrush = when (tone) {
        TactileButtonTone.PRIMARY -> {
            val topLift = if (isDark) {
                lerp(primaryBtnTop, Color(0xFFFFE19C), 0.24f)
            } else {
                lerp(primaryBtnTop, Color(0xFF725034), 0.24f)
            }
            Brush.verticalGradient(
                0f to topLift,
                0.42f to primaryBtnTop,
                1f to primaryBtnBottom
            )
        }
        TactileButtonTone.SECONDARY -> {
            if (isDark) {
                val topSatin = lerp(elevatedSurface, Color(0xFF573F30), 0.30f)
                Brush.verticalGradient(
                    0f to topSatin,
                    0.5f to elevatedSurface,
                    1f to surface
                )
            } else {
                val bottomWarmth = lerp(elevatedSurface, bgWarmEnd, 0.40f)
                Brush.verticalGradient(
                    0f to Color(0xFFFFFFFF),
                    0.48f to surface,
                    1f to bottomWarmth
                )
            }
        }
        TactileButtonTone.DANGER -> Brush.verticalGradient(
            0f to Color(0xFFD84E49),
            0.45f to DangerCoral,
            1f to Color(0xFF94221E)
        )
    }

    val topSheenColor = when (tone) {
        TactileButtonTone.PRIMARY -> if (isDark) Color(0xFFFFF4D2).copy(alpha = 0.42f) else Color(0xFFFFE6B8).copy(alpha = 0.26f)
        TactileButtonTone.SECONDARY -> if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.90f)
        TactileButtonTone.DANGER -> Color.White.copy(alpha = 0.28f)
    }
    val bottomCushionColor = when (tone) {
        TactileButtonTone.PRIMARY -> Color.Black.copy(alpha = if (isDark) 0.16f else 0.24f)
        TactileButtonTone.SECONDARY -> if (isDark) Color.Black.copy(alpha = 0.26f) else goldAccent.copy(alpha = 0.12f)
        TactileButtonTone.DANGER -> Color.Black.copy(alpha = 0.24f)
    }
    val borderBrush = when (tone) {
        TactileButtonTone.PRIMARY -> Brush.verticalGradient(
            listOf(
                brightGold.copy(alpha = if (isDark) 0.72f else 0.56f),
                goldAccent.copy(alpha = 0.20f)
            )
        )
        TactileButtonTone.SECONDARY -> Brush.verticalGradient(
            listOf(
                if (isDark) border.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.85f),
                border.copy(alpha = if (isDark) 0.34f else 0.42f)
            )
        )
        TactileButtonTone.DANGER -> Brush.verticalGradient(
            listOf(
                Color(0xFFFFB4B0).copy(alpha = 0.55f),
                Color(0xFF6B1A17).copy(alpha = 0.34f)
            )
        )
    }
    val textColor = when (tone) {
        TactileButtonTone.PRIMARY -> primaryBtnText
        TactileButtonTone.SECONDARY -> textPrimary
        TactileButtonTone.DANGER -> Color.White
    }

    return TactileButtonColors(surfaceBrush, topSheenColor, bottomCushionColor, borderBrush, textColor)
}

@Composable
internal fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}
