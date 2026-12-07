package com.r2vstudios.trump.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.r2vstudios.trump.domain.model.ProfileCatalog
import kotlin.math.abs

private val avatarPalettes = listOf(
    Color(0xFFFFC66D) to Color(0xFFB94B27),
    Color(0xFF96E8D4) to Color(0xFF267C87),
    Color(0xFFB7BCFF) to Color(0xFF5657A8),
    Color(0xFFFFA7B5) to Color(0xFFAE466F),
    Color(0xFFC7E88C) to Color(0xFF56824C),
    Color(0xFF9DD6FF) to Color(0xFF3E66A5),
    Color(0xFFFFD38C) to Color(0xFF9B582C)
)

/** A small, animated avatar treatment for built-in characters when no profile photo is shown. */
@Composable
fun AnimojiAvatar(icon: String, modifier: Modifier = Modifier) {
    val index = ProfileCatalog.ANIMOJI_AVATARS.indexOf(icon).let { if (it < 0) 0 else it }
    val (highlight, shadow) = avatarPalettes[index % avatarPalettes.size]
    val transition = rememberInfiniteTransition(label = "animoji_$icon")
    val motion by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 1050 + (index * 317) % 1200),
            RepeatMode.Reverse
        ),
        label = "animojiMotion_$icon"
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 1300 + (index * 431) % 1400),
            RepeatMode.Reverse
        ),
        label = "animojiPulse_$icon"
    )
    val roar by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3400
                0f at 0
                0f at 2300
                0.65f at 2450
                1f at 2550
                0.2f at 2780
                0f at 3050
                0f at 3400
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "lionRoar_$icon"
    )

    BoxWithConstraints(
        modifier = modifier
            // Let the avatar's parent define the silhouette (circle, rounded square, etc.).
            .background(Brush.linearGradient(listOf(highlight, shadow))),
        contentAlignment = Alignment.Center
    ) {
        val emojiSize = (maxHeight.value * 0.62f).sp
        val emojiLineHeight = (maxHeight.value * 0.72f).sp
        Box(
            modifier = Modifier
                .fillMaxSize(0.84f)
                .graphicsLayer {
                    val hop = 1f - abs(motion)
                    translationX = 0f
                    translationY = 0f
                    rotationZ = 0f
                    rotationY = 0f
                    scaleX = 1f
                    scaleY = 1f
                    alpha = 1f
                    when (icon) {
                        "🐸" -> {
                            // Crouch, spring upward, then squash on landing.
                            translationY = -hop * 7f * density
                            scaleX = 1f - hop * 0.10f
                            scaleY = 1f + hop * 0.14f
                        }
                        "🐍" -> {
                            // Slither side to side with a subtle traveling body bend.
                            translationX = motion * 4f * density
                            translationY = kotlin.math.sin((motion.toDouble() + 1.0) * Math.PI * 2.0).toFloat() * 1.2f * density
                            rotationZ = motion * 10f
                            scaleX = 1f + abs(motion) * 0.035f
                        }
                        "🦁" -> {
                            // Pause, roar, then settle with a quick mane shake.
                            rotationZ = motion * (3f + roar * 5f)
                            translationY = -roar * 1.5f * density
                            scaleX = 1f + roar * 0.16f
                            scaleY = 1f + roar * 0.08f
                        }
                        "🦊" -> {
                            // Alert, quick side-to-side head turns.
                            rotationZ = motion * 12f
                            translationX = motion * 2.5f * density
                            scaleX = 1f + pulse * 0.025f
                            scaleY = 1f
                        }
                        "🐼" -> {
                            // Gentle chewing motion.
                            rotationZ = motion * 3f
                            scaleY = 1f + pulse * 0.07f
                            scaleX = 1f - pulse * 0.035f
                        }
                        "🐯" -> {
                            // Short forward pounce.
                            translationY = -hop * 4f * density
                            rotationZ = motion * 4f
                            scaleX = 1f + hop * 0.06f
                            scaleY = 1f - hop * 0.04f
                        }
                        "🐨" -> {
                            // Sleepy, slow head sway.
                            rotationZ = motion * 9f
                            translationY = (1f - abs(motion)) * 1.5f * density
                            scaleX = 1f + pulse * 0.02f
                            scaleY = 1f + pulse * 0.025f
                        }
                        "🦅" -> {
                            // Flap while gliding in a small looping flight path.
                            val flightArc = kotlin.math.sin((motion.toDouble() + 1.0) * Math.PI).toFloat()
                            translationX = motion * 3.5f * density
                            translationY = -flightArc * 4f * density
                            scaleX = 0.76f + pulse * 0.44f
                            scaleY = 1f - pulse * 0.10f
                            rotationZ = -motion * 8f
                        }
                        "🐉" -> {
                            // Dragon breathes out with a forward lean and expanding chest.
                            rotationZ = -pulse * 7f
                            translationY = -pulse * 1.5f * density
                            scaleX = 1f + pulse * 0.08f
                            scaleY = 1f + pulse * 0.06f
                        }
                        "😎" -> {
                            // Relaxed head nod.
                            rotationZ = motion * 7f
                            translationY = motion * 1.5f * density
                            scaleX = 1f
                            scaleY = 1f
                        }
                        "🤠" -> {
                            // Tips the hat from side to side.
                            rotationZ = if (motion > 0.55f) -16f else motion * 4f
                            scaleX = 1f
                            scaleY = 1f
                        }
                        "🥷" -> {
                            // Ninja slips in and out of view.
                            alpha = 1f - pulse * 0.48f
                            translationX = motion * 2f * density
                            scaleX = 0.96f + pulse * 0.04f
                            scaleY = 1f
                        }
                        "👑" -> {
                            // Crown rises and settles with a regal tilt.
                            translationY = -hop * 3f * density
                            rotationZ = motion * 5f
                            scaleX = 1f + hop * 0.035f
                            scaleY = 1f + hop * 0.035f
                        }
                        "♠" -> {
                            // The suit emblem flips like a card.
                            rotationY = motion * 180f
                            scaleX = 1f
                            scaleY = 1f
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (icon == "🦁") {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = roar }
                ) {
                    val arcSize = androidx.compose.ui.geometry.Size(size.width * 0.22f, size.height * 0.42f)
                    val arcTop = size.height * 0.30f
                    drawArc(
                        color = Color.White,
                        startAngle = -65f,
                        sweepAngle = 130f,
                        useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.02f, arcTop),
                        size = arcSize,
                        style = Stroke(width = 1.2f * density)
                    )
                    drawArc(
                        color = Color.White,
                        startAngle = 115f,
                        sweepAngle = 130f,
                        useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.76f, arcTop),
                        size = arcSize,
                        style = Stroke(width = 1.2f * density)
                    )
                }
            }
            Text(
                text = icon,
                fontSize = emojiSize,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = emojiLineHeight
            )
        }
    }
}
