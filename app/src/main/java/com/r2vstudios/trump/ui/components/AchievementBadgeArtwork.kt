package com.r2vstudios.trump.ui.components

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.r2vstudios.trump.ui.theme.TrumpTheme

enum class AchievementBadgeType(val emoji: String) {
    FIRST_MATCH("🏆"),
    EXACT_BID("🎯"),
    WIN_STREAK("🔥");

    companion object {
        fun fromLabel(label: String): AchievementBadgeType = when (label.trim().lowercase()) {
            "first match" -> FIRST_MATCH
            "exact bid" -> EXACT_BID
            "3-win streak" -> WIN_STREAK
            else -> FIRST_MATCH
        }
    }
}

@Composable
fun AchievementBadgeArtwork(
    type: AchievementBadgeType,
    earned: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    shimmer: Boolean = false
) {
    val tc = TrumpTheme.colors

    Box(modifier = modifier.size(size)) {
        // Let the Noto animation use the full square viewport without a circular
        // frame over its edges; the status chip carries the earned/locked state.
        AnimojiAvatar(
            icon = type.emoji,
            modifier = Modifier.size(size)
        )
        RewardShimmerOverlay(enabled = shimmer, modifier = Modifier.fillMaxSize(), shape = CircleShape)
        Surface(
            shape = CircleShape,
            color = tc.surface,
            border = androidx.compose.foundation.BorderStroke(
                1.2.dp,
                if (earned) tc.goldBright else tc.border
            ),
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 3.dp, y = 3.dp).size(size * 0.34f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (earned) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                    contentDescription = if (earned) "Badge earned" else "Badge locked",
                    tint = if (earned) tc.exactGreen else tc.textSecondary,
                    modifier = Modifier.size(size * 0.23f)
                )
            }
        }
    }
}
