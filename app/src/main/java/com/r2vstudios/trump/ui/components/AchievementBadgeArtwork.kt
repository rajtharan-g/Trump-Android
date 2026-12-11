package com.r2vstudios.trump.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlinx.coroutines.delay

enum class AchievementBadgeType(val notoEmoji: String) {
    FIRST_MATCH("🏆"),
    EXACT_BID("🎯"),
    WIN_STREAK("🔥")
}

@Composable
fun AchievementBadgeArtwork(
    type: AchievementBadgeType,
    earned: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
    shimmer: Boolean = false,
    replayKey: Int = 0
) {
    val tc = TrumpTheme.colors
    val badgeScale = remember(type) { Animatable(1f) }
    var showEarnedShimmer by remember(type) { mutableStateOf(false) }

    LaunchedEffect(earned, replayKey) {
        if (!earned) {
            showEarnedShimmer = false
            badgeScale.snapTo(1f)
            return@LaunchedEffect
        }
        showEarnedShimmer = true
        badgeScale.snapTo(0.82f)
        badgeScale.animateTo(1.14f, animationSpec = tween(durationMillis = 220))
        badgeScale.animateTo(1f, animationSpec = tween(durationMillis = 260))
        delay(650L)
        showEarnedShimmer = false
    }

    Box(modifier = modifier.size(size)) {
        Surface(
            shape = CircleShape,
            color = tc.parchmentPanel,
            shadowElevation = 2.dp,
            border = androidx.compose.foundation.BorderStroke(
                1.5.dp,
                if (earned) tc.medallionGold else tc.subtleBorder
            ),
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = badgeScale.value
                    scaleY = badgeScale.value
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimojiAvatar(
                    icon = type.notoEmoji,
                    animate = earned,
                    replayKey = replayKey,
                    showBackdrop = false,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        RewardShimmerOverlay(
            enabled = shimmer || showEarnedShimmer,
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape
        )
        Surface(
            shape = CircleShape,
            color = tc.ivoryPanel,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (earned) tc.brightGold else tc.border
            ),
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 3.dp, y = 3.dp).size(18.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (earned) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                    contentDescription = if (earned) stringResource(R.string.achievement_badge_artwork_badge_earned) else stringResource(R.string.achievement_badge_artwork_badge_locked),
                    tint = if (earned) tc.success else tc.textSecondary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}
