package com.r2vstudios.trump.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldBright
import com.r2vstudios.trump.ui.theme.BronzeInlay
import com.r2vstudios.trump.ui.theme.CreamBorder
import com.r2vstudios.trump.ui.theme.CreamElevated
import com.r2vstudios.trump.ui.theme.CreamSurface
import com.r2vstudios.trump.ui.theme.DangerCoral
import com.r2vstudios.trump.ui.theme.EspressoBtnBottom
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.EspressoSecondary
import com.r2vstudios.trump.ui.theme.ExactGreen
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

/**
 * Custom-drawn royal Spade Shield + Crown emblem used across launch, loading, and home screens.
 */
@Composable
fun RoyalSpadeCrest(
    size: Dp = 76.dp,
    modifier: Modifier = Modifier
) {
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

            // Subtle inner gold shield frame
            drawRoundRect(
                color = BrassGold.copy(alpha = 0.25f),
                topLeft = Offset(0f, 0f),
                size = Size(w, h),
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Crown above spade
            val crownPath = Path().apply {
                moveTo(w * 0.26f, h * 0.28f)
                lineTo(w * 0.22f, h * 0.10f)
                lineTo(w * 0.39f, h * 0.20f)
                lineTo(w * 0.50f, h * 0.05f)
                lineTo(w * 0.61f, h * 0.20f)
                lineTo(w * 0.78f, h * 0.10f)
                lineTo(w * 0.74f, h * 0.28f)
                close()
            }
            drawPath(
                path = crownPath,
                brush = Brush.verticalGradient(listOf(BrassGoldBright, BrassGold))
            )

            // Vector Spade silhouette
            val spadePath = Path().apply {
                moveTo(w * 0.50f, h * 0.31f)
                cubicTo(w * 0.22f, h * 0.52f, w * 0.16f, h * 0.74f, w * 0.34f, h * 0.80f)
                cubicTo(w * 0.42f, h * 0.82f, w * 0.47f, h * 0.77f, w * 0.48f, h * 0.74f)
                lineTo(w * 0.42f, h * 0.94f)
                lineTo(w * 0.58f, h * 0.94f)
                lineTo(w * 0.52f, h * 0.74f)
                cubicTo(w * 0.53f, h * 0.77f, w * 0.58f, h * 0.82f, w * 0.66f, h * 0.80f)
                cubicTo(w * 0.84f, h * 0.74f, w * 0.78f, h * 0.52f, w * 0.50f, h * 0.31f)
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

enum class TactileButtonTone {
    PRIMARY,
    SECONDARY,
    DANGER
}

/**
 * 3D beveled game button with physical bottom shadow lip that depresses on tap.
 */
@Composable
fun TactileGameButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: TactileButtonTone = TactileButtonTone.PRIMARY,
    enabled: Boolean = true,
    height: Dp = 48.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val lipHeight by animateDpAsState(
        targetValue = if (pressed && enabled) 1.dp else 4.dp,
        animationSpec = tween(70),
        label = "buttonLip"
    )

    val topBrush = when (tone) {
        TactileButtonTone.PRIMARY -> Brush.verticalGradient(listOf(EspressoBtnTop, EspressoBtnBottom))
        TactileButtonTone.SECONDARY -> Brush.verticalGradient(listOf(CreamSurface, CreamElevated))
        TactileButtonTone.DANGER -> Brush.verticalGradient(listOf(DangerCoral, Color(0xFF9F2824)))
    }
    val lipColor = when (tone) {
        TactileButtonTone.PRIMARY -> Color(0xFF170D06)
        TactileButtonTone.SECONDARY -> BronzeInlay.copy(alpha = 0.7f)
        TactileButtonTone.DANGER -> Color(0xFF6B1A17)
    }
    val borderColor = when (tone) {
        TactileButtonTone.PRIMARY -> BrassGold
        TactileButtonTone.SECONDARY -> CreamBorder
        TactileButtonTone.DANGER -> Color(0xFFE7736F)
    }
    val textColor = when (tone) {
        TactileButtonTone.PRIMARY -> EspressoBtnText
        TactileButtonTone.SECONDARY -> EspressoPrimary
        TactileButtonTone.DANGER -> Color.White
    }

    Box(
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(14.dp))
            .background(lipColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, borderColor),
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = lipHeight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(topBrush),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    color = textColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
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
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = dismissible
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CreamSurface,
            border = BorderStroke(1.6.dp, BrassGold),
            shadowElevation = 18.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(EspressoBtnTop, EspressoBtnBottom)))
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(end = if (dismissible) 36.dp else 0.dp)
                    ) {
                        Text(
                            text = title,
                            color = EspressoBtnText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                color = BrassGoldBright,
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
                                    contentDescription = "Close",
                                    tint = EspressoBtnText,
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
                        .background(Brush.horizontalGradient(listOf(BrassGold, BrassGoldBright, BrassGold)))
                )

                // Dialog Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }
    }
}

private data class ConfettiPiece(
    val xFraction: Float,
    val startYOffset: Float,
    val speed: Float,
    val wobbleFreq: Float,
    val sizeDp: Float,
    val color: Color,
    val initialAngle: Float
)

/**
 * Lightweight animated Canvas confetti burst for Match Complete celebration.
 */
@Composable
fun GoldConfettiOverlay(modifier: Modifier = Modifier) {
    val pieces = remember {
        val rng = Random(777)
        val palette = listOf(BrassGoldBright, BrassGold, ExactGreen, EspressoBtnText, Color(0xFFC62828))
        List(44) {
            ConfettiPiece(
                xFraction = rng.nextFloat(),
                startYOffset = rng.nextFloat() * 0.9f,
                speed = 0.35f + rng.nextFloat() * 0.45f,
                wobbleFreq = 2f + rng.nextFloat() * 3f,
                sizeDp = 6f + rng.nextFloat() * 6f,
                color = palette[it % palette.size],
                initialAngle = rng.nextFloat() * 360f
            )
        }
    }

    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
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
            val x = (p.xFraction * w) + sin((seconds * p.wobbleFreq + p.xFraction * 10f).toDouble()).toFloat() * 18.dp.toPx()
            val pxSize = p.sizeDp.dp.toPx()
            val angle = p.initialAngle + seconds * 120f
            rotate(degrees = angle, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color.copy(alpha = 0.85f),
                    topLeft = Offset(x - pxSize / 2f, y - pxSize / 3f),
                    size = Size(pxSize, pxSize * 0.55f)
                )
            }
        }
    }
}
