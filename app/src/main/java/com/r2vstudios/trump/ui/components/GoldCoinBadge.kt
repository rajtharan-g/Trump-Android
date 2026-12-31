package com.r2vstudios.trump.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.r2vstudios.trump.ui.theme.rememberReducedMotionEnabled

@Composable
fun GoldCoinBadge(size: Dp, modifier: Modifier = Modifier) {
    val reducedMotion = rememberReducedMotionEnabled()
    val shimmerProgress = if (reducedMotion) {
        0.5f
    } else {
        val shimmer = rememberInfiniteTransition(label = "goldCoinShimmer")
        shimmer.animateFloat(
            initialValue = -0.65f,
            targetValue = 1.65f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
            ),
            label = "goldCoinShimmerProgress"
        ).value
    }
    Canvas(
        modifier = modifier
            .size(size)
            .shadow(4.dp, CircleShape, ambientColor = Color(0xFF784300), spotColor = Color(0xFFD99000))
    ) {
        val d = this.size.minDimension
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFF3A6), Color(0xFFFFC928), Color(0xFFD98600)),
                start = Offset(d * 0.18f, d * 0.08f),
                end = Offset(d * 0.82f, d * 0.94f)
            ),
            radius = d * 0.49f,
            center = center
        )
        drawCircle(
            color = Color(0xFFFFF3A6).copy(alpha = 0.9f),
            radius = d * 0.455f,
            center = center,
            style = Stroke(width = d * 0.026f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFE86A), Color(0xFFFFC21D), Color(0xFFE99A00)),
                center = Offset(d * 0.42f, d * 0.34f),
                radius = d * 0.67f
            ),
            radius = d * 0.385f,
            center = center
        )
        drawCircle(
            color = Color(0xFF9A5700).copy(alpha = 0.82f),
            radius = d * 0.365f,
            center = center,
            style = Stroke(width = d * 0.022f)
        )

        // Custom raised spade, sized to remain legible in the small HUD coin.
        val spade = Path().apply {
            moveTo(center.x, center.y - d * 0.24f)
            cubicTo(center.x - d * 0.075f, center.y - d * 0.13f, center.x - d * 0.26f, center.y - d * 0.01f, center.x - d * 0.26f, center.y + d * 0.09f)
            cubicTo(center.x - d * 0.26f, center.y + d * 0.21f, center.x - d * 0.11f, center.y + d * 0.22f, center.x, center.y + d * 0.13f)
            cubicTo(center.x + d * 0.11f, center.y + d * 0.22f, center.x + d * 0.26f, center.y + d * 0.21f, center.x + d * 0.26f, center.y + d * 0.09f)
            cubicTo(center.x + d * 0.26f, center.y - d * 0.01f, center.x + d * 0.075f, center.y - d * 0.13f, center.x, center.y - d * 0.24f)
            close()
            moveTo(center.x - d * 0.035f, center.y + d * 0.11f)
            cubicTo(center.x - d * 0.035f, center.y + d * 0.19f, center.x - d * 0.095f, center.y + d * 0.245f, center.x - d * 0.12f, center.y + d * 0.27f)
            lineTo(center.x + d * 0.12f, center.y + d * 0.27f)
            cubicTo(center.x + d * 0.095f, center.y + d * 0.245f, center.x + d * 0.035f, center.y + d * 0.19f, center.x + d * 0.035f, center.y + d * 0.11f)
            close()
        }
        val spadeShadow = Path().apply {
            addPath(spade)
            translate(Offset(0f, d * 0.012f))
        }
        drawPath(path = spadeShadow, color = Color(0xFF9A5700).copy(alpha = 0.62f))
        drawPath(
            path = spade,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFF5B5), Color(0xFFFFD84A), Color(0xFFEAA400)),
                start = Offset(center.x - d * 0.2f, center.y - d * 0.2f),
                end = Offset(center.x + d * 0.2f, center.y + d * 0.26f)
            )
        )
        drawPath(
            path = spade,
            color = Color(0xFF925000).copy(alpha = 0.92f),
            style = Stroke(width = d * 0.018f)
        )

        // A soft traveling gleam gives the coin a polished foil finish.
        val coinClip = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(center.x - d * 0.49f, center.y - d * 0.49f, center.x + d * 0.49f, center.y + d * 0.49f))
        }
        val gleamCenterX = d * shimmerProgress
        val gleam = Path().apply {
            moveTo(gleamCenterX - d * 0.16f, -d * 0.1f)
            lineTo(gleamCenterX + d * 0.02f, -d * 0.1f)
            lineTo(gleamCenterX - d * 0.24f, d * 1.1f)
            lineTo(gleamCenterX - d * 0.42f, d * 1.1f)
            close()
        }
        clipPath(coinClip) {
            drawPath(
                path = gleam,
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.42f), Color.Transparent),
                    start = Offset(gleamCenterX, 0f),
                    end = Offset(gleamCenterX - d * 0.25f, d)
                )
            )
        }
    }
}
