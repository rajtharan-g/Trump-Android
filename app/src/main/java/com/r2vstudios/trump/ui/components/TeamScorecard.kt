package com.r2vstudios.trump.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.Player
import com.r2vstudios.trump.domain.model.RoundSummary
import com.r2vstudios.trump.ui.screens.game.teamProgress
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.CardIvory
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

internal data class TeamScoreRow(
    val team: SeatTeam,
    val members: List<Player>,
    val bid: Int?,
    val won: Int,
    val delta: Int?,
    val total: Int
)

internal data class TeamScorecardData(
    val rows: List<TeamScoreRow>,
    val totalBids: Int,
    val cardsPerHand: Int
)

internal fun MatchState.teamScorecard(viewerId: String, summary: RoundSummary? = null): TeamScorecardData {
    // Round results repeat the shared score for both seats. Use one result per pair.
    val rows = standings(viewerId).map { representative ->
        val id = representative.id
        val result = summary?.results?.single { it.playerId == id }
        val progress = teamProgress(id)
        TeamScoreRow(
            team = if (id == viewerId) SeatTeam.OURS else SeatTeam.THEIRS,
            members = sideOf(id).sortedByDescending { it.id == viewerId },
            bid = result?.bid ?: progress.target,
            won = result?.tricksWon ?: progress.won,
            delta = result?.roundDelta,
            total = result?.totalScoreAfter ?: scores[id] ?: 0
        )
    }
    val total = if (summary == null) bids.values.sum() else rows.sumOf { it.bid ?: 0 }
    return TeamScorecardData(rows, total, cardsPerHand)
}

@Composable
internal fun TeamScorecard(
    data: TeamScorecardData,
    showRoundBidsHeader: Boolean = true,
    highlightWinner: Boolean = false
) {
    val tc = TrumpTheme.colors
    val topScore = data.rows.maxOfOrNull { it.total }
    val hasUniqueWinner = data.rows.map { it.total }.distinct().size > 1
    val ourTotal = data.rows.firstOrNull { it.team == SeatTeam.OURS }?.total
    val theirTotal = data.rows.firstOrNull { it.team == SeatTeam.THEIRS }?.total
    val scoreDiff = if (ourTotal != null && theirTotal != null) ourTotal - theirTotal else null
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (scoreDiff != null && !highlightWinner && ourTotal != null && theirTotal != null) {
            val diffColor = when {
                scoreDiff > 0 -> tc.success
                scoreDiff < 0 -> tc.danger
                else -> tc.goldAccent
            }
            val ourDelta = data.rows.firstOrNull { it.team == SeatTeam.OURS }?.delta ?: 0
            val theirDelta = data.rows.firstOrNull { it.team == SeatTeam.THEIRS }?.delta ?: 0
            val ourCountAnim = remember(ourTotal, ourDelta) { Animatable((ourTotal - ourDelta).toFloat()) }
            val theirCountAnim = remember(theirTotal, theirDelta) { Animatable((theirTotal - theirDelta).toFloat()) }
            LaunchedEffect(ourTotal, theirTotal) {
                ourCountAnim.animateTo(ourTotal.toFloat(), tween(550, easing = FastOutSlowInEasing))
            }
            LaunchedEffect(theirTotal, ourTotal) {
                theirCountAnim.animateTo(theirTotal.toFloat(), tween(550, easing = FastOutSlowInEasing))
            }
            val displayOurTotal = ourCountAnim.value.roundToInt()
            val displayTheirTotal = theirCountAnim.value.roundToInt()
            val displayDiff = displayOurTotal - displayTheirTotal
            val diffBadge = when {
                displayDiff > 0 -> "▲ +$displayDiff"
                displayDiff < 0 -> "▼ −${-displayDiff}"
                else -> "= 0"
            }
            val ourMag = ourTotal.coerceAtLeast(0)
            val theirMag = theirTotal.coerceAtLeast(0)
            val magSum = ourMag + theirMag
            val targetRatio = if (magSum == 0) 0.5f else (ourMag.toFloat() / magSum).coerceIn(0.12f, 0.88f)
            val barTarget = remember(ourTotal, theirTotal) { Animatable(0.5f) }
            val pillScale = remember(scoreDiff) { Animatable(0.80f) }
            LaunchedEffect(ourTotal, theirTotal) {
                barTarget.animateTo(targetRatio, tween(650, easing = FastOutSlowInEasing))
            }
            LaunchedEffect(scoreDiff) {
                pillScale.animateTo(
                    1f,
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                )
            }
            val animatedRatio by animateFloatAsState(
                targetValue = barTarget.value,
                animationSpec = tween(220),
                label = "tugBarRatio"
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tc.elevatedSurface,
                border = BorderStroke(1.dp, diffColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .goldShimmerSweep(enabled = scoreDiff > 0)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = stringResource(R.string.score_your_team),
                                tint = Color(0xFF5FAEF5),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$displayOurTotal",
                                color = tc.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = diffColor.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, diffColor.copy(alpha = 0.55f)),
                            modifier = Modifier.graphicsLayer {
                                scaleX = pillScale.value
                                scaleY = pillScale.value
                            }
                        ) {
                            Text(
                                text = diffBadge,
                                color = diffColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$displayTheirTotal",
                                color = tc.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = stringResource(R.string.score_opponents),
                                tint = Color(0xFFE07A94),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    ) {
                        val gap = 2.dp.toPx()
                        val leftW = (size.width * animatedRatio - gap / 2f).coerceAtLeast(4.dp.toPx())
                        val rightX = leftW + gap
                        val rightW = (size.width - rightX).coerceAtLeast(4.dp.toPx())
                        val r = CornerRadius(size.height / 2f, size.height / 2f)
                        drawRoundRect(
                            color = Color(0xFF5FAEF5),
                            topLeft = Offset.Zero,
                            size = Size(leftW, size.height),
                            cornerRadius = r
                        )
                        drawRoundRect(
                            color = Color(0xFFE07A94),
                            topLeft = Offset(rightX, 0f),
                            size = Size(rightW, size.height),
                            cornerRadius = r
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.25f),
                            topLeft = Offset.Zero,
                            size = Size(size.width, size.height * 0.35f),
                            cornerRadius = r
                        )
                    }
                }
            }
        }
        if (showRoundBidsHeader) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.team_round_bids),
                    color = tc.textSecondary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${data.totalBids} / ${data.cardsPerHand}",
                    color = if (data.totalBids > data.cardsPerHand) tc.danger else tc.textPrimary,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
        }
        data.rows.forEachIndexed { rowIndex, row ->
            val team = row.team
            val isWinner = highlightWinner && hasUniqueWinner && row.total == topScore
            val isLeadingRound = !highlightWinner && hasUniqueWinner && row.total == topScore
            val isExactRound = row.bid != null && row.bid == row.won
            val borderColor = if (isWinner) tc.brightGold else team.progress.copy(alpha = 0.45f)
            val cardAlpha = remember(row.team, row.total) { Animatable(0.35f) }
            val cardScale = remember(row.team, row.total) { Animatable(0.95f) }
            val rowTotalAnim = remember(row.team, row.total, row.delta) {
                Animatable((row.total - (row.delta ?: 0)).toFloat())
            }
            LaunchedEffect(row.team, row.total) {
                delay(rowIndex * 70L)
                cardAlpha.animateTo(1f, tween(220))
            }
            LaunchedEffect(row.team, row.total, rowIndex) {
                delay(rowIndex * 70L)
                cardScale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
            }
            LaunchedEffect(row.team, row.total, row.delta) {
                delay(rowIndex * 70L + 60L)
                rowTotalAnim.animateTo(row.total.toFloat(), tween(560, easing = FastOutSlowInEasing))
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = team.avatar,
                border = BorderStroke(if (isWinner) 1.8.dp else 1.dp, borderColor),
                shadowElevation = if (isWinner) 6.dp else 2.dp,
                modifier = Modifier
                    .graphicsLayer {
                        alpha = cardAlpha.value
                        scaleX = cardScale.value
                        scaleY = cardScale.value
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .goldShimmerSweep(enabled = isWinner || isLeadingRound || isExactRound)
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(team.header, team.avatar)))
                        .padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val label = if (team == SeatTeam.OURS) R.string.score_your_team else R.string.score_opponents
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (team == SeatTeam.OURS) Icons.Filled.Shield else Icons.Filled.Groups,
                            contentDescription = null,
                            tint = if (isWinner) tc.brightGold else team.progress,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            stringResource(label),
                            color = if (isWinner) tc.brightGold else team.progress,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (isWinner) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = tc.brightGold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .goldShimmerSweep(enabled = true)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    AnimatedWinnerCrown(fontSize = 10.sp)
                                    Text(
                                        text = "WINNER",
                                        color = EspressoPrimary,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.4.sp
                                    )
                                }
                            }
                        }
                        Text(
                            stringResource(R.string.player_seat_badge_pts, rowTotalAnim.value.roundToInt()),
                            color = if (isWinner) tc.brightGold else CardIvory,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        row.members.forEachIndexed { index, player ->
                            if (index > 0) Text(
                                "+",
                                color = team.progress.copy(alpha = 0.85f),
                                modifier = Modifier.padding(horizontal = 5.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                Modifier.weight(1f, fill = false),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (player.isBot) {
                                    BotBadgeIcon(badgeSize = 13.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = team.progress,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    player.name.removeSuffix(" (Bot)"),
                                    color = CardIvory.copy(alpha = 0.92f),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = (if (isWinner) BrassGold else team.progress).copy(alpha = 0.30f))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val bidText = row.bid?.toString() ?: "?"
                        val exact = row.bid != null && row.bid == row.won
                        val statusTag = when {
                            row.bid == null -> ""
                            exact -> " ✓"
                            row.won > row.bid -> " ↑"
                            else -> " ↓"
                        }
                        Text(
                            text = "${row.won} / $bidText$statusTag",
                            color = if (exact) tc.brightGold else CardIvory.copy(alpha = 0.88f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                        row.delta?.let { delta ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = if (delta >= 0) "+$delta" else "$delta",
                                    color = if (exact) tc.brightGold else Color(0xFFFFB5A2),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
