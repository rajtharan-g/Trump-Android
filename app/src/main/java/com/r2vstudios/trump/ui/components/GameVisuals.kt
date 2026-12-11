package com.r2vstudios.trump.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.r2vstudios.trump.R
import com.r2vstudios.trump.domain.model.TableThemeOption
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldBright
import com.r2vstudios.trump.ui.theme.BronzeInlay
import com.r2vstudios.trump.ui.theme.CreamElevated
import com.r2vstudios.trump.ui.theme.DangerCoral
import com.r2vstudios.trump.ui.theme.EspressoBtnBottom
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.ExactGreen
import com.r2vstudios.trump.ui.theme.OakDark
import com.r2vstudios.trump.ui.theme.OakLight
import com.r2vstudios.trump.ui.theme.OakMid
import com.r2vstudios.trump.ui.theme.TrumpDisplayFontFamily
import com.r2vstudios.trump.ui.theme.TrumpTheme
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily
import com.r2vstudios.trump.ui.theme.trumpShadow
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

/**
 * Custom-drawn royal Spade Shield emblem used across launch, loading, and auth screens.
 */
@Composable
fun RoyalSpadeCrest(
    size: Dp = 76.dp,
    modifier: Modifier = Modifier
) {
    val shimmerTransition = rememberInfiniteTransition(label = "crestShimmer")
    val shimmerFraction by shimmerTransition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, delayMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )

    Surface(
        shape = RoundedCornerShape(size * 0.28f),
        color = EspressoBtnTop,
        border = BorderStroke(2.dp, BrassGoldBright),
        shadowElevation = 10.dp,
        modifier = modifier.size(size)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.14f)
        ) {
            val w = this.size.width
            val h = this.size.height

            // Diagonal gold gleam sweep
            val gleamStart = Offset(w * (shimmerFraction - 0.35f), 0f)
            val gleamEnd = Offset(w * shimmerFraction, h)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        BrassGoldBright.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    start = gleamStart,
                    end = gleamEnd
                )
            )

            // Subtle inner gold shield frame
            drawRoundRect(
                color = BrassGold.copy(alpha = 0.25f),
                topLeft = Offset(0f, 0f),
                size = Size(w, h),
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Vector Spade silhouette (centered cleanly)
            val spadePath = Path().apply {
                moveTo(w * 0.50f, h * 0.14f)
                cubicTo(w * 0.18f, h * 0.40f, w * 0.14f, h * 0.66f, w * 0.34f, h * 0.72f)
                cubicTo(w * 0.42f, h * 0.74f, w * 0.47f, h * 0.68f, w * 0.48f, h * 0.65f)
                lineTo(w * 0.41f, h * 0.87f)
                lineTo(w * 0.59f, h * 0.87f)
                lineTo(w * 0.52f, h * 0.65f)
                cubicTo(w * 0.53f, h * 0.68f, w * 0.58f, h * 0.74f, w * 0.66f, h * 0.72f)
                cubicTo(w * 0.86f, h * 0.66f, w * 0.82f, h * 0.40f, w * 0.50f, h * 0.14f)
                close()
            }
            drawPath(
                path = spadePath,
                brush = Brush.verticalGradient(listOf(EspressoBtnText, CreamElevated))
            )
            drawPath(
                path = spadePath,
                color = BrassGold,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

/**
 * Animated Espresso & Brass-Gold AI Bot emblem matching the app's tabletop palette.
 */
@Composable
fun RoyalBotAvatar(
    size: Dp = 32.dp,
    isThinking: Boolean = false,
    modifier: Modifier = Modifier
) {
    val botAnim = rememberInfiniteTransition(label = "royalBot")
    val bobY by botAnim.animateFloat(
        initialValue = if (isThinking) -2.2f else -1.2f,
        targetValue = if (isThinking) 2.2f else 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isThinking) 550 else 1300, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "botBob"
    )
    val tilt by botAnim.animateFloat(
        initialValue = if (isThinking) -5f else -2.5f,
        targetValue = if (isThinking) 5f else 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isThinking) 750 else 1800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "botTilt"
    )
    val eyePulse by botAnim.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isThinking) 420 else 1100, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "botEyeGlow"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = bobY
                rotationZ = tilt
            }
    ) {
        drawRoyalBotHead(eyePulse = eyePulse, isThinking = isThinking)
    }
}

internal fun DrawScope.drawRoyalBotHead(
    eyePulse: Float = 0.95f,
    isThinking: Boolean = false
) {
    val w = this.size.width
    val h = this.size.height

    // Brass antenna stem + glowing gold orb
    drawLine(
        color = BrassGold,
        start = Offset(w * 0.5f, h * 0.25f),
        end = Offset(w * 0.5f, h * 0.11f),
        strokeWidth = (w * 0.06f).coerceAtLeast(0.8.dp.toPx())
    )
    drawCircle(
        color = BrassGoldBright.copy(alpha = eyePulse),
        radius = w * 0.09f,
        center = Offset(w * 0.5f, h * 0.08f)
    )

    // Brushed Brass Gold Robot Head
    val headCorner = CornerRadius(w * 0.18f, w * 0.18f)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(BrassGoldBright, BrassGold)),
        topLeft = Offset(w * 0.12f, h * 0.24f),
        size = Size(w * 0.76f, h * 0.64f),
        cornerRadius = headCorner
    )
    drawRoundRect(
        color = EspressoBtnText.copy(alpha = 0.45f),
        topLeft = Offset(w * 0.12f, h * 0.24f),
        size = Size(w * 0.76f, h * 0.64f),
        cornerRadius = headCorner,
        style = Stroke(width = (w * 0.03f).coerceAtLeast(0.5.dp.toPx()))
    )

    // Espresso Visor Screen
    drawRoundRect(
        color = EspressoBtnBottom,
        topLeft = Offset(w * 0.21f, h * 0.34f),
        size = Size(w * 0.58f, h * 0.29f),
        cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
    )

    // Warm Gold-Ivory Eyes inside Visor (matching app palette)
    val eyeRadius = w * 0.07f
    val eyeColor = if (isThinking) {
        BrassGoldBright.copy(alpha = eyePulse)
    } else {
        EspressoBtnText.copy(alpha = eyePulse)
    }
    drawCircle(eyeColor, eyeRadius, Offset(w * 0.37f, h * 0.485f))
    drawCircle(eyeColor, eyeRadius, Offset(w * 0.63f, h * 0.485f))

    // Classic Mouth Line
    drawLine(
        color = EspressoPrimary.copy(alpha = 0.78f),
        start = Offset(w * 0.34f, h * 0.74f),
        end = Offset(w * 0.66f, h * 0.74f),
        strokeWidth = (w * 0.05f).coerceAtLeast(0.75.dp.toPx())
    )
}

enum class TactileButtonTone {
    PRIMARY,
    SECONDARY,
    DANGER
}

/**
 * Sculpted royal clay game button with satin inner cushion, subtle top specular catchlight,
 * hairline metallic gradient rim, and silky micro-press elevation.
 */
@Composable
fun TactileGameButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: TactileButtonTone = TactileButtonTone.PRIMARY,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    fontSize: TextUnit = 14.sp,
    maxLines: Int = Int.MAX_VALUE,
    cornerRadius: Dp = 12.dp,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val shadowElevation = if (enabled) 7.dp else 0.dp
    val buttonHeight = height.coerceAtLeast(48.dp)
    val shape = RoundedCornerShape(cornerRadius)

    val tc = TrumpTheme.colors
    val surfaceBrush = when (tone) {
        TactileButtonTone.PRIMARY -> {
            val topLift = if (tc.isDark) {
                lerp(tc.primaryBtnTop, Color(0xFFFFE19C), 0.24f)
            } else {
                lerp(tc.primaryBtnTop, Color(0xFF725034), 0.24f)
            }
            Brush.verticalGradient(
                0f to topLift,
                0.42f to tc.primaryBtnTop,
                1f to tc.primaryBtnBottom
            )
        }
        TactileButtonTone.SECONDARY -> {
            if (tc.isDark) {
                val topSatin = lerp(tc.elevatedSurface, Color(0xFF473425), 0.30f)
                Brush.verticalGradient(
                    0f to topSatin,
                    0.5f to tc.elevatedSurface,
                    1f to tc.surface
                )
            } else {
                val bottomWarmth = lerp(tc.elevatedSurface, tc.bgWarmEnd, 0.40f)
                Brush.verticalGradient(
                    0f to Color(0xFFFFFFFF),
                    0.48f to tc.surface,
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
        TactileButtonTone.PRIMARY -> if (tc.isDark) Color(0xFFFFF4D2).copy(alpha = 0.42f) else Color(0xFFFFE6B8).copy(alpha = 0.26f)
        TactileButtonTone.SECONDARY -> if (tc.isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.90f)
        TactileButtonTone.DANGER -> Color.White.copy(alpha = 0.28f)
    }
    val bottomCushionColor = when (tone) {
        TactileButtonTone.PRIMARY -> Color.Black.copy(alpha = if (tc.isDark) 0.16f else 0.24f)
        TactileButtonTone.SECONDARY -> if (tc.isDark) Color.Black.copy(alpha = 0.26f) else tc.goldAccent.copy(alpha = 0.12f)
        TactileButtonTone.DANGER -> Color.Black.copy(alpha = 0.24f)
    }
    val borderBrush = when (tone) {
        TactileButtonTone.PRIMARY -> Brush.verticalGradient(
            listOf(
                tc.brightGold.copy(alpha = if (tc.isDark) 0.72f else 0.56f),
                tc.goldAccent.copy(alpha = 0.20f)
            )
        )
        TactileButtonTone.SECONDARY -> Brush.verticalGradient(
            listOf(
                if (tc.isDark) tc.border.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.85f),
                tc.border.copy(alpha = if (tc.isDark) 0.34f else 0.42f)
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
        TactileButtonTone.PRIMARY -> tc.primaryBtnText
        TactileButtonTone.SECONDARY -> tc.textPrimary
        TactileButtonTone.DANGER -> Color.White
    }

    Box(
        modifier = modifier
            .requiredHeight(buttonHeight)
            .alpha(if (enabled) 1f else 0.45f)
            .trumpShadow(elevation = shadowElevation, shape = shape)
            .clip(shape)
            .background(surfaceBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .drawWithContent {
                drawContent()

                val radiusPx = cornerRadius.toPx()
                val strokePx = 0.85.dp.toPx()
                val sheenInsetX = radiusPx * 0.65f

                // Soft clay inner top catchlight along upper rim
                if (size.width > sheenInsetX * 2f) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            0f to Color.Transparent,
                            0.2f to topSheenColor,
                            0.8f to topSheenColor,
                            1f to Color.Transparent,
                            startX = sheenInsetX,
                            endX = size.width - sheenInsetX
                        ),
                        start = Offset(sheenInsetX, 1.dp.toPx()),
                        end = Offset(size.width - sheenInsetX, 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                    // Subtle inner bottom clay cushion
                    drawLine(
                        brush = Brush.horizontalGradient(
                            0f to Color.Transparent,
                            0.25f to bottomCushionColor,
                            0.75f to bottomCushionColor,
                            1f to Color.Transparent,
                            startX = sheenInsetX,
                            endX = size.width - sheenInsetX
                        ),
                        start = Offset(sheenInsetX, size.height - 1.dp.toPx()),
                        end = Offset(size.width - sheenInsetX, size.height - 1.dp.toPx()),
                        strokeWidth = 1.4.dp.toPx()
                    )
                }

                // Hairline metallic/porcelain gradient border
                drawRoundRect(
                    brush = borderBrush,
                    topLeft = Offset(strokePx / 2f, strokePx / 2f),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = CornerRadius(
                        (radiusPx - strokePx / 2f).coerceAtLeast(0f),
                        (radiusPx - strokePx / 2f).coerceAtLeast(0f)
                    ),
                    style = Stroke(width = strokePx)
                )
            }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            leadingContent?.invoke()
            Text(
                text = text,
                color = textColor,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp,
                textAlign = TextAlign.Center,
                maxLines = maxLines,
                softWrap = maxLines != 1
            )
        }
    }
}

/**
 * Custom framed game modal with Espresso-Gold header banner & close button,
 * replacing plain stock Material AlertDialogs.
 */
@Composable
fun RoyalGameDialog(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    dismissible: Boolean = true,
    scrollHeaderShadow: Boolean = false,
    eyebrow: String? = null,
    headerColor: Color? = null,
    eyebrowColor: Color = BrassGoldBright,
    titleColor: Color = EspressoBtnText,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = dismissible
        )
    ) {
        var entered by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            entered = true
        }

        AnimatedVisibility(
            visible = entered,
            enter = scaleIn(
                initialScale = 0.88f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
            ) + fadeIn(tween(180))
        ) {
            val tc = TrumpTheme.colors
            val headerBrush = when {
                tc.isDark -> Brush.verticalGradient(listOf(tc.modalHeaderBg, tc.modalHeaderBg))
                headerColor != null -> Brush.verticalGradient(listOf(headerColor, headerColor))
                else -> Brush.verticalGradient(listOf(tc.primaryBtnTop, tc.primaryBtnBottom))
            }
            val headerTitle = if (tc.isDark) tc.textPrimary else titleColor
            val maxDialogHeight = (LocalConfiguration.current.screenHeightDp * 0.86f).dp
            val dialogScrollState = rememberScrollState()
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = tc.surface,
                border = BorderStroke(1.6.dp, tc.goldAccent),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxDialogHeight)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(headerBrush)
                            .shadow(
                                elevation = if (scrollHeaderShadow && dialogScrollState.value > 0) 5.dp else 0.dp,
                                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                            )
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(end = if (dismissible) 36.dp else 0.dp)
                        ) {
                            if (!eyebrow.isNullOrBlank()) {
                                Text(
                                    text = eyebrow,
                                    color = if (tc.isDark) tc.brightGold else eyebrowColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp
                                )
                            }
                            Text(
                                text = title,
                                color = headerTitle,
                                fontFamily = TrumpUiFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    color = tc.brightGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (dismissible) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onDismiss)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.common_close),
                                        tint = if (tc.isDark) tc.textPrimary else EspressoBtnText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Gold accent line under header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(Brush.horizontalGradient(listOf(tc.goldAccent, tc.brightGold, tc.goldAccent)))
                    )

                    // Dialog Body (scrollable for compact screens)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(dialogScrollState)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content
                    )
                }
            }
        }
    }
}

enum class MatchResultTier {
    WINNER,
    TOP_HALF,
    LOWER_HALF
}

private data class ConfettiPiece(
    val xFraction: Float,
    val startYOffset: Float,
    val speed: Float,
    val wobbleFreq: Float,
    val sizeDp: Float,
    val color: Color,
    val initialAngle: Float,
    val isDiamond: Boolean = false
)

/**
 * Result-tier celebration / mood Canvas animation for Match Complete:
 * - WINNER (#1): dense multi-tone royal gold & crimson confetti shower
 * - TOP_HALF (#2): gentle champagne/silver diamond sparkles
 * - LOWER_HALF (#3-#4): slow subtle muted streaks (restrained defeat ambiance)
 */
@Composable
fun MatchResultAnimationOverlay(
    tier: MatchResultTier,
    modifier: Modifier = Modifier
) {
    val pieces = remember(tier) {
        val rng = Random(777 + tier.ordinal)
        when (tier) {
            MatchResultTier.WINNER -> {
                val palette = listOf(BrassGoldBright, BrassGold, ExactGreen, EspressoBtnText, Color(0xFFC62828))
                List(64) {
                    ConfettiPiece(
                        xFraction = rng.nextFloat(),
                        startYOffset = rng.nextFloat() * 0.9f,
                        speed = 0.36f + rng.nextFloat() * 0.44f,
                        wobbleFreq = 2.2f + rng.nextFloat() * 3.2f,
                        sizeDp = 7f + rng.nextFloat() * 6f,
                        color = palette[it % palette.size],
                        initialAngle = rng.nextFloat() * 360f,
                        isDiamond = it % 4 == 0
                    )
                }
            }
            MatchResultTier.TOP_HALF -> {
                val palette = listOf(BrassGoldBright, Color(0xFFD6DDE6), BrassGold, ExactGreen)
                List(28) {
                    ConfettiPiece(
                        xFraction = rng.nextFloat(),
                        startYOffset = rng.nextFloat() * 0.9f,
                        speed = 0.16f + rng.nextFloat() * 0.18f,
                        wobbleFreq = 1.2f + rng.nextFloat() * 1.4f,
                        sizeDp = 5f + rng.nextFloat() * 4.5f,
                        color = palette[it % palette.size],
                        initialAngle = 45f,
                        isDiamond = true
                    )
                }
            }
            MatchResultTier.LOWER_HALF -> {
                val palette = listOf(Color(0xFF7D8590), DangerCoral, Color(0xFF6B5D52))
                List(18) {
                    ConfettiPiece(
                        xFraction = rng.nextFloat(),
                        startYOffset = rng.nextFloat() * 0.9f,
                        speed = 0.22f + rng.nextFloat() * 0.16f,
                        wobbleFreq = 0.35f,
                        sizeDp = 12f + rng.nextFloat() * 8f,
                        color = palette[it % palette.size],
                        initialAngle = 0f,
                        isDiamond = false
                    )
                }
            }
        }
    }

    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(tier) {
        while (true) {
            delay(16L)
            tick += 16L
        }
    }

    val seconds = tick / 1000f
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        pieces.forEach { p ->
            val progress = ((seconds * p.speed + p.startYOffset) % 1.25f) - 0.1f
            val y = progress * h
            val swayAmplitude = when (tier) {
                MatchResultTier.WINNER -> 18.dp.toPx()
                MatchResultTier.TOP_HALF -> 10.dp.toPx()
                MatchResultTier.LOWER_HALF -> 3.dp.toPx()
            }
            val x = (p.xFraction * w) + sin((seconds * p.wobbleFreq + p.xFraction * 10f).toDouble()).toFloat() * swayAmplitude
            val pxSize = p.sizeDp.dp.toPx()
            when (tier) {
                MatchResultTier.WINNER -> {
                    val angle = p.initialAngle + seconds * 130f
                    rotate(degrees = angle, pivot = Offset(x, y)) {
                        drawRect(
                            color = p.color.copy(alpha = 0.88f),
                            topLeft = Offset(x - pxSize / 2f, y - pxSize * (if (p.isDiamond) 0.5f else 0.3f)),
                            size = Size(pxSize, pxSize * (if (p.isDiamond) 1.0f else 0.52f))
                        )
                    }
                }
                MatchResultTier.TOP_HALF -> {
                    val twinkle = (0.35f + 0.35f * kotlin.math.abs(sin((seconds * 2.4f + p.xFraction * 8f).toDouble())).toFloat())
                    val angle = p.initialAngle + seconds * 35f
                    rotate(degrees = angle, pivot = Offset(x, y)) {
                        drawRect(
                            color = p.color.copy(alpha = twinkle),
                            topLeft = Offset(x - pxSize / 2f, y - pxSize / 2f),
                            size = Size(pxSize, pxSize)
                        )
                    }
                }
                MatchResultTier.LOWER_HALF -> {
                    val streakWidth = 2.dp.toPx()
                    drawRoundRect(
                        color = p.color.copy(alpha = 0.38f),
                        topLeft = Offset(x - streakWidth / 2f, y - pxSize / 2f),
                        size = Size(streakWidth, pxSize),
                        cornerRadius = CornerRadius(streakWidth / 2f, streakWidth / 2f)
                    )
                }
            }
        }
    }
}

@Composable
fun GoldConfettiOverlay(modifier: Modifier = Modifier) {
    MatchResultAnimationOverlay(tier = MatchResultTier.WINNER, modifier = modifier)
}

fun tableThemeSwatchColor(theme: TableThemeOption): Color = when (theme) {
    TableThemeOption.SATIN_OAK -> OakMid
    TableThemeOption.ROYAL_EMERALD -> Color(0xFF14533D)
    TableThemeOption.ESPRESSO_LOUNGE -> EspressoBtnTop
    TableThemeOption.MIDNIGHT_VELVET -> Color(0xFF17253F)
    TableThemeOption.BURGUNDY_PARLOUR -> Color(0xFF702A37)
    TableThemeOption.DEEP_TEAL -> Color(0xFF15545A)
    TableThemeOption.AMBER_WALNUT -> Color(0xFF754621)
    TableThemeOption.PLUM_VELVET -> Color(0xFF542B58)
    TableThemeOption.SLATE_LOUNGE -> Color(0xFF38434E)
    TableThemeOption.FOREST_RESERVE -> Color(0xFF38482A)
}

/**
 * Shared textured tabletop surface (gradient base, wood/felt grain streaks,
 * overhead studio vignette, and inlaid center Spade watermark).
 */
@Composable
fun TableSurfaceBackdrop(
    tableTheme: TableThemeOption = TableThemeOption.SATIN_OAK,
    modifier: Modifier = Modifier,
    grainStreaks: Int = 26,
    watermarkSize: androidx.compose.ui.unit.TextUnit = 96.sp,
    watermarkAlphaScale: Float = 1f
) {
    val (gradColors, grainColor, watermarkColor) = when (tableTheme) {
        TableThemeOption.SATIN_OAK -> Triple(
            listOf(OakLight, OakMid, OakDark),
            BronzeInlay,
            BronzeInlay.copy(alpha = 0.08f * watermarkAlphaScale)
        )
        TableThemeOption.ROYAL_EMERALD -> Triple(
            listOf(Color(0xFF1A5E46), Color(0xFF114432), Color(0xFF0A2E21)),
            BrassGold.copy(alpha = 0.65f),
            BrassGold.copy(alpha = 0.10f * watermarkAlphaScale)
        )
        TableThemeOption.ESPRESSO_LOUNGE -> Triple(
            listOf(Color(0xFF422C1C), Color(0xFF2D1E13), Color(0xFF1E130B)),
            BrassGold.copy(alpha = 0.55f),
            BrassGold.copy(alpha = 0.09f * watermarkAlphaScale)
        )
        TableThemeOption.MIDNIGHT_VELVET -> Triple(
            listOf(Color(0xFF243A5F), Color(0xFF17253F), Color(0xFF0D1729)),
            BrassGold.copy(alpha = 0.55f), BrassGold.copy(alpha = 0.09f * watermarkAlphaScale)
        )
        TableThemeOption.BURGUNDY_PARLOUR -> Triple(
            listOf(Color(0xFF8B3541), Color(0xFF702A37), Color(0xFF461923)),
            BrassGold.copy(alpha = 0.55f), BrassGold.copy(alpha = 0.09f * watermarkAlphaScale)
        )
        TableThemeOption.DEEP_TEAL -> Triple(
            listOf(Color(0xFF246C70), Color(0xFF15545A), Color(0xFF0A3037)),
            Color(0xFF8FC8BF), Color(0xFF8FC8BF).copy(alpha = 0.09f * watermarkAlphaScale)
        )
        TableThemeOption.AMBER_WALNUT -> Triple(
            listOf(Color(0xFF945E33), Color(0xFF754621), Color(0xFF462612)),
            BronzeInlay, BronzeInlay.copy(alpha = 0.10f * watermarkAlphaScale)
        )
        TableThemeOption.PLUM_VELVET -> Triple(
            listOf(Color(0xFF713F74), Color(0xFF542B58), Color(0xFF301631)),
            Color(0xFFE5BBDF), Color(0xFFE5BBDF).copy(alpha = 0.09f * watermarkAlphaScale)
        )
        TableThemeOption.SLATE_LOUNGE -> Triple(
            listOf(Color(0xFF4D5C68), Color(0xFF38434E), Color(0xFF202933)),
            Color(0xFFC5D0D9), Color(0xFFC5D0D9).copy(alpha = 0.10f * watermarkAlphaScale)
        )
        TableThemeOption.FOREST_RESERVE -> Triple(
            listOf(Color(0xFF53643A), Color(0xFF38482A), Color(0xFF222E19)),
            BrassGold, BrassGold.copy(alpha = 0.09f * watermarkAlphaScale)
        )
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(brush = Brush.verticalGradient(colors = gradColors))

            val streaks = grainStreaks.coerceAtLeast(1)
            val step = h / streaks
            for (i in 0 until streaks) {
                val y = i * step + (i % 3) * 4f
                val alpha = if (i % 2 == 0) 0.06f else 0.035f
                drawLine(
                    color = grainColor.copy(alpha = alpha),
                    start = Offset(0f, y),
                    end = Offset(w, y + ((i % 5) - 2) * 5f),
                    strokeWidth = (1.5f + (i % 3)).dp.toPx()
                )
            }

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (tableTheme == TableThemeOption.SATIN_OAK) 0.20f else 0.10f),
                        Color.Transparent,
                        Color(0xFF0B0704).copy(alpha = if (tableTheme == TableThemeOption.SATIN_OAK) 0.14f else 0.28f)
                    ),
                    center = Offset(w / 2f, h * 0.44f),
                    radius = maxOf(w, h) * 0.72f
                )
            )
        }

        Text(
            text = "♠",
            color = watermarkColor,
            fontSize = watermarkSize,
            fontWeight = FontWeight.Black
        )
    }
}
