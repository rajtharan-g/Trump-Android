package com.r2vstudios.trump.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape

/** A soft gleam sweep for a focused or newly earned reward. */
@Composable
fun RewardShimmerOverlay(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape,
    repeat: Boolean = false,
    durationMillis: Int = 900,
    bandWidthFraction: Float = 0.2f,
    highlightAlpha: Float = 0.38f
) {
    if (!enabled) return

    val progress = remember { Animatable(-0.55f) }
    LaunchedEffect(repeat) {
        do {
            progress.animateTo(
                targetValue = 1.55f,
                animationSpec = tween(durationMillis = durationMillis, easing = LinearEasing)
            )
            if (repeat) {
                delay(1_250L)
                progress.snapTo(-0.55f)
            }
        } while (repeat)
    }

    Canvas(modifier = modifier.fillMaxSize().clip(shape)) {
        val width = size.width
        val height = size.height
        val centerX = width * progress.value
        val bandWidth = width * bandWidthFraction
        val gleam = Path().apply {
            moveTo(centerX - bandWidth, -height * 0.1f)
            lineTo(centerX, -height * 0.1f)
            lineTo(centerX - bandWidth * 1.8f, height * 1.1f)
            lineTo(centerX - bandWidth * 2.8f, height * 1.1f)
            close()
        }
        drawPath(
            path = gleam,
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = highlightAlpha), Color.Transparent),
                start = Offset(centerX, 0f),
                end = Offset(centerX - bandWidth * 1.8f, height)
            )
        )
    }
}
