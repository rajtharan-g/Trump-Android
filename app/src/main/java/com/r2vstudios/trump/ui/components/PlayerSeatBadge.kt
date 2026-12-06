package com.r2vstudios.trump.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.domain.model.Player
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldBright
import com.r2vstudios.trump.ui.theme.CreamBorder
import com.r2vstudios.trump.ui.theme.CreamElevated
import com.r2vstudios.trump.ui.theme.CreamSurface
import com.r2vstudios.trump.ui.theme.DangerCoral
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.EspressoSecondary
import com.r2vstudios.trump.ui.theme.ExactGreen

@Composable
fun PlayerSeatBadge(
    player: Player,
    bid: Int?,
    tricksWon: Int,
    totalScore: Int,
    isActiveTurn: Boolean,
    isTrickLeader: Boolean,
    isBiddingPhase: Boolean = false,
    avatarOverride: String? = null,
    photoUrlOverride: String? = null,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isActiveTurn) 1.07f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "seatPulse"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "turnRing")
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringAngle"
    )

    val bidColor = when {
        bid == null -> EspressoSecondary
        tricksWon == bid -> ExactGreen
        tricksWon > bid -> DangerCoral
        else -> BrassGold
    }

    val avatarColors = listOf(
        Color(0xFF3D2818),
        Color(0xFF1E3A63),
        Color(0xFF6B3F24),
        Color(0xFF1E6A52)
    )
    val avatarColor = avatarColors[player.seatIndex.coerceIn(0, avatarColors.lastIndex)]

    Column(
        modifier = modifier.scale(scale),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy((-6).dp)
    ) {
        // Circular Avatar with animated brass-gold turn ring
        Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isActiveTurn) {
                Canvas(modifier = Modifier.size(44.dp)) {
                    drawArc(
                        color = BrassGold,
                        startAngle = ringRotation,
                        sweepAngle = 250f,
                        useCenter = false,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(avatarColor, avatarColor.copy(alpha = 0.8f))
                        )
                    )
                    .border(1.2.dp, CreamBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (player.isBot) {
                    Icon(
                        imageVector = Icons.Filled.SmartToy,
                        contentDescription = null,
                        tint = Color(0xFFFFF8EC),
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    UserAvatarContent(
                        photoUrl = photoUrlOverride,
                        fallbackText = avatarOverride ?: player.name.trim().take(1).uppercase().ifEmpty { "P" },
                        fallbackColor = Color(0xFFFFF8EC),
                        fallbackFontSize = 15.sp
                    )
                }
            }
            if (isTrickLeader) {
                Surface(
                    shape = CircleShape,
                    color = BrassGoldBright,
                    border = BorderStroke(1.dp, EspressoBtnTop),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("★", color = EspressoPrimary, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        // Frosted Cream Name + Won/Bid + Score Pill
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isActiveTurn) CreamSurface else CreamElevated.copy(alpha = 0.96f),
            border = BorderStroke(
                width = if (isActiveTurn) 1.6.dp else 1.dp,
                color = if (isActiveTurn) BrassGold else CreamBorder
            ),
            shadowElevation = if (isActiveTurn) 7.dp else 3.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = player.name,
                        color = EspressoPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (player.isBot) {
                        BotBadgeIcon(badgeSize = 12.dp)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isBiddingPhase && bid != null -> "Bid $bid"
                            isBiddingPhase && isActiveTurn -> "Calling…"
                            isBiddingPhase -> "Waiting"
                            bid == null -> "Bid —"
                            else -> "$tricksWon/$bid"
                        },
                        color = if (isBiddingPhase && bid != null) BrassGold else bidColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${totalScore}p",
                        color = EspressoSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun BotBadgeIcon(
    modifier: Modifier = Modifier,
    badgeSize: Dp = 15.dp
) {
    Surface(
        shape = CircleShape,
        color = Color(0xFF1E3A63),
        modifier = modifier.size(badgeSize)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.SmartToy,
                contentDescription = "AI Bot",
                tint = Color(0xFFFFF8EC),
                modifier = Modifier.size(badgeSize * 0.62f)
            )
        }
    }
}
