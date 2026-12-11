package com.r2vstudios.trump.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.r2vstudios.trump.domain.model.XpCalculator

@Composable
internal fun animatedLevelXp(experiencePoints: Int): Float {
    val xp = experiencePoints.coerceAtLeast(0)
    val progress = remember {
        // Begin at the current level on entry and keep the running value for later updates.
        Animatable((xp - xp % XpCalculator.XP_PER_LEVEL).toFloat())
    }
    LaunchedEffect(xp) {
        progress.animateTo(xp.toFloat(), tween(650, easing = FastOutSlowInEasing))
    }
    return progress.value
}
