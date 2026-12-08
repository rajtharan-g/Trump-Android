package com.r2vstudios.trump.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun GoldCoinBadge(size: Dp, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .size(size)
            .shadow(5.dp, CircleShape, ambientColor = Color(0xFFFFB300), spotColor = Color(0xFFFFB300))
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
            radius = d * 0.445f,
            center = center,
            style = Stroke(width = d * 0.035f)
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
            color = Color(0xFFDA8C00).copy(alpha = 0.72f),
            radius = d * 0.355f,
            center = center,
            style = Stroke(width = d * 0.018f)
        )

        // Custom raised spade, sized to remain legible in the small HUD coin.
        val spade = Path().apply {
            moveTo(center.x, center.y - d * 0.23f)
            cubicTo(center.x - d * 0.065f, center.y - d * 0.12f, center.x - d * 0.235f, center.y - d * 0.015f, center.x - d * 0.235f, center.y + d * 0.09f)
            cubicTo(center.x - d * 0.235f, center.y + d * 0.205f, center.x - d * 0.105f, center.y + d * 0.22f, center.x, center.y + d * 0.13f)
            cubicTo(center.x + d * 0.105f, center.y + d * 0.22f, center.x + d * 0.235f, center.y + d * 0.205f, center.x + d * 0.235f, center.y + d * 0.09f)
            cubicTo(center.x + d * 0.235f, center.y - d * 0.015f, center.x + d * 0.065f, center.y - d * 0.12f, center.x, center.y - d * 0.23f)
            close()
            moveTo(center.x - d * 0.035f, center.y + d * 0.11f)
            cubicTo(center.x - d * 0.035f, center.y + d * 0.19f, center.x - d * 0.095f, center.y + d * 0.245f, center.x - d * 0.12f, center.y + d * 0.27f)
            lineTo(center.x + d * 0.12f, center.y + d * 0.27f)
            cubicTo(center.x + d * 0.095f, center.y + d * 0.245f, center.x + d * 0.035f, center.y + d * 0.19f, center.x + d * 0.035f, center.y + d * 0.11f)
            close()
        }
        drawPath(
            path = spade,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFF6BA), Color(0xFFFFE16B), Color(0xFFFFC329)),
                start = Offset(center.x - d * 0.2f, center.y - d * 0.2f),
                end = Offset(center.x + d * 0.2f, center.y + d * 0.26f)
            )
        )
        drawPath(
            path = spade,
            color = Color(0xFFCA7D00).copy(alpha = 0.75f),
            style = Stroke(width = d * 0.012f)
        )
    }
}
