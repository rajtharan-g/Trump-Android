package com.r2vstudios.trump.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.domain.model.MatchXpBreakdown
import com.r2vstudios.trump.domain.model.RoundSummary
import com.r2vstudios.trump.domain.model.XpCalculator
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.TrumpTheme
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun RoundSummaryOverlay(
    summary: RoundSummary,
    teamScores: TeamScorecardData? = null,
    currentRound: Int,
    totalRounds: Int,
    isMatchOver: Boolean,
    localPlayerId: String = "p0",
    botPlayerIds: Set<String> = emptySet(),
    totalExactHitsInMatch: Int = 0,
    xpBreakdown: MatchXpBreakdown? = null,
    showGuestSavePrompt: Boolean = false,
    onSaveProgress: () -> Unit = {},
    onDismissGuestSavePrompt: () -> Unit = {},
    isGuidedPractice: Boolean = false,
    isOnlineMatch: Boolean = false,
    nextRoundSecondsRemaining: Int? = null,
    nextRoundCountdownSeconds: Int,
    canAdvanceOnline: Boolean = true,
    onNextRound: () -> Unit,
    onOpenRecentPlayers: (() -> Unit)? = null,
    onPlayAgain: (() -> Unit)? = null,
    playAgainLabel: String = stringResource(R.string.scoreboard_play_again),
    onExitToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = TrumpTheme.colors
    val teamMode = teamScores != null
    val sortedResults = summary.results.sortedByDescending { it.totalScoreAfter }
    fun resultName(playerId: String, name: String): String =
        if (teamMode) name else (if (playerId in botPlayerIds) name.removeSuffix(" (Bot)") else name)
            .trim()
            .split(Regex("\\s+"))
            .firstOrNull()
            .orEmpty()

    val draw = sortedResults.map { it.totalScoreAfter }.distinct().size <= 1 && sortedResults.size > 1
    val winnerResult = sortedResults.firstOrNull()
    val winnerName = winnerResult?.let { resultName(it.playerId, it.playerName) }.orEmpty()
    val myRoundResult = sortedResults.firstOrNull { it.playerId == localPlayerId }
    val myRank = (sortedResults.indexOfFirst { it.playerId == localPlayerId } + 1).coerceAtLeast(1)
    val halfCount = (sortedResults.size / 2).coerceAtLeast(1)
    val maxOverlayHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = maxOverlayHeight)
            .padding(16.dp),
        shape = RoundedCornerShape(24.dp),
        color = tc.surface,
        border = BorderStroke(1.5.dp, if (isMatchOver && !draw && myRank == 1) tc.goldAccent else tc.border),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isMatchOver) {
                val heroTitle = when {
                    draw -> stringResource(R.string.scoreboard_match_drawn)
                    teamMode && myRank == 1 -> stringResource(R.string.scoreboard_your_team_wins)
                    teamMode -> "$winnerName Win"
                    myRank == 1 -> stringResource(R.string.scoreboard_you_win)
                    else -> "$winnerName Wins"
                }
                val heroBadge = when {
                    draw -> "🤝"
                    myRank == 1 -> "🏆"
                    else -> "👑"
                }
                val heroAccent = when {
                    draw -> tc.goldAccent
                    myRank == 1 -> tc.brightGold
                    myRank <= halfCount -> tc.goldAccent
                    else -> tc.textSecondary
                }
                val heroSubtitle = when {
                    draw -> stringResource(R.string.scoreboard_tied_at_pts, winnerResult?.totalScoreAfter ?: 0)
                    myRank == 1 -> "1st Place · ${winnerResult?.totalScoreAfter ?: 0} pts"
                    else -> "${if (!teamMode && myRank == 2) "🥈 " else ""}You finished #$myRank · Leader ${winnerResult?.totalScoreAfter ?: 0} pts"
                }
                val isMyWin = !draw && myRank == 1
                val trophyScale = remember(heroTitle) { Animatable(if (isMyWin) 0.35f else 1f) }
                val trophyTilt = remember(heroTitle) { Animatable(0f) }
                val victoryBurst = remember(heroTitle) { Animatable(0f) }
                LaunchedEffect(isMyWin) {
                    if (isMyWin) {
                        coroutineScope {
                            launch {
                                trophyScale.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                            launch {
                                trophyTilt.animateTo(-10f, tween(130))
                                trophyTilt.animateTo(10f, tween(150))
                                trophyTilt.animateTo(-5f, tween(120))
                                trophyTilt.animateTo(0f, tween(120))
                            }
                            launch {
                                victoryBurst.snapTo(0f)
                                victoryBurst.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
                            }
                        }
                    }
                }
                val victoryShimmer = rememberInfiniteTransition(label = "victoryShimmer")
                val rayAngle by victoryShimmer.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 14_000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "victoryRayAngle"
                )
                val bannerSheen by victoryShimmer.animateFloat(
                    initialValue = -0.6f,
                    targetValue = 1.6f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 2200, delayMillis = 700, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "victoryBannerSheen"
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isMyWin) tc.softGoldTint else tc.elevatedSurface,
                    border = BorderStroke(
                        width = if (isMyWin) 1.5.dp else 1.dp,
                        color = heroAccent.copy(alpha = if (isMyWin) 0.85f else 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .drawWithContent {
                            drawContent()
                            if (isMyWin) {
                                val sweepWidth = size.width * 0.42f
                                val startX = bannerSheen * size.width - sweepWidth * 0.5f
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            tc.brightGold.copy(alpha = 0.28f),
                                            Color.White.copy(alpha = 0.22f),
                                            Color.Transparent
                                        ),
                                        start = Offset(startX, 0f),
                                        end = Offset(startX + sweepWidth, size.height)
                                    )
                                )
                            }
                        }
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (isMyWin) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val rayLen = size.width * 0.72f
                                rotate(degrees = rayAngle, pivot = Offset(cx, cy)) {
                                    for (i in 0 until 8) {
                                        val deg = i * 45.0
                                        val rad = Math.toRadians(deg)
                                        val endX = cx + cos(rad).toFloat() * rayLen
                                        val endY = cy + sin(rad).toFloat() * rayLen
                                        drawLine(
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    tc.brightGold.copy(alpha = 0.14f),
                                                    Color.Transparent
                                                ),
                                                start = Offset(cx, cy),
                                                end = Offset(endX, endY)
                                            ),
                                            start = Offset(cx, cy),
                                            end = Offset(endX, endY),
                                            strokeWidth = 18.dp.toPx()
                                        )
                                    }
                                }
                                val burst = victoryBurst.value
                                if (burst > 0f && burst < 1f) {
                                    val alpha = (1f - burst).coerceIn(0f, 1f)
                                    for (i in 0 until 12) {
                                        val rad = Math.toRadians(i * 30.0 + 15.0)
                                        val dist = (24.dp.toPx() + burst * size.width * 0.36f)
                                        val px = cx + cos(rad).toFloat() * dist
                                        val py = cy + sin(rad).toFloat() * dist * 0.55f
                                        drawCircle(
                                            color = (if (i % 2 == 0) tc.brightGold else tc.goldAccent).copy(alpha = alpha * 0.85f),
                                            radius = (3.5f - (i % 2)).dp.toPx() * (1f - burst * 0.4f),
                                            center = Offset(px, py)
                                        )
                                    }
                                }
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.scoreboard_match_complete).uppercase(),
                                color = tc.antiqueGoldLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (heroBadge == "👑") {
                                    AnimatedWinnerCrown(fontSize = 22.sp)
                                } else {
                                    Text(
                                        text = heroBadge,
                                        fontSize = 22.sp,
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = trophyScale.value
                                            scaleY = trophyScale.value
                                            rotationZ = trophyTilt.value
                                        }
                                    )
                                }
                                Text(
                                    text = heroTitle,
                                    color = tc.textPrimary,
                                    fontFamily = TrumpUiFontFamily,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = heroSubtitle,
                                color = if (isMyWin) tc.success else tc.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.scoreboard_round, currentRound, totalRounds),
                        color = tc.textPrimary,
                        fontFamily = TrumpUiFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center
                    )
                    if (!teamMode) myRoundResult?.let { result ->
                        val delta = if (result.roundDelta >= 0) "+${result.roundDelta}" else result.roundDelta.toString()
                        val statusText = when {
                            result.isExactHit -> "✓ Exact · $delta"
                            else -> stringResource(R.string.scoreboard_off, kotlin.math.abs(result.bid - result.tricksWon), delta)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (result.isExactHit) tc.success.copy(alpha = 0.14f) else tc.danger.copy(alpha = 0.12f),
                            border = BorderStroke(
                                1.dp,
                                if (result.isExactHit) tc.success.copy(alpha = 0.55f) else tc.danger.copy(alpha = 0.45f)
                            )
                        ) {
                            Text(
                                text = statusText,
                                color = if (result.isExactHit) tc.success else tc.danger,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            if (teamScores != null) {
                TeamScorecard(
                    data = teamScores,
                    showRoundBidsHeader = false,
                    highlightWinner = isMatchOver
                )
            }
            if (isMatchOver) {
                val breakdown = xpBreakdown ?: XpCalculator.previewWithoutDaily(
                    wonMatch = !draw && myRank == 1,
                    exactHits = totalExactHitsInMatch,
                    roundsPlayed = totalRounds
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    breakdown.questMessage?.let { message ->
                        Text(message, color = tc.antiqueGoldLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                    breakdown.noRewardMessage?.let { message ->
                        Text(
                            text = message,
                            color = tc.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    } ?: Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedXpRewardPill(xpEarned = breakdown.totalXp)
                        AnimatedCoinRewardPill(coinsEarned = breakdown.totalCoins)
                    }
                    if (breakdown.noRewardMessage == null) {
                        val summaryMeta = buildList {
                            add(stringResource(R.string.scoreboard_of_exact_bids, totalExactHitsInMatch, totalRounds))
                            if (breakdown.dailyStreakXp > 0) {
                                add("🔥 ${breakdown.dailyStreakDays}d streak")
                            }
                        }
                        Text(
                            text = summaryMeta.joinToString("  •  "),
                            color = if (totalExactHitsInMatch > 0) tc.success else tc.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                    if (breakdown.unlockedBadges.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = tc.surface,
                            border = BorderStroke(1.4.dp, tc.goldAccent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (breakdown.unlockedBadges.size == 1) stringResource(R.string.scoreboard_new_achievement) else stringResource(R.string.scoreboard_new_achievements),
                                    color = tc.antiqueGoldLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp
                                )
                                breakdown.unlockedBadges.forEachIndexed { index, badge ->
                                    var revealed by remember(badge.label) { mutableStateOf(false) }
                                    LaunchedEffect(badge.label) {
                                        delay(index * 120L + 40L)
                                        revealed = true
                                    }
                                    AnimatedVisibility(
                                        visible = revealed,
                                        enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.78f, animationSpec = spring(dampingRatio = 0.55f))
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(13.dp),
                                            color = tc.elevatedSurface,
                                            border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.55f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                AchievementBadgeArtwork(
                                                    type = AchievementBadgeType.entries.firstOrNull { it.name == badge.artworkKey }
                                                        ?: AchievementBadgeType.FIRST_MATCH,
                                                    earned = true,
                                                    size = 52.dp,
                                                    shimmer = true
                                                )
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = badge.label,
                                                        color = tc.textPrimary,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.scoreboard_you_earned_this_badge),
                                                        color = tc.antiqueGoldLabel,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isMatchOver && showGuestSavePrompt) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tc.elevatedSurface,
                    border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.75f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.scoreboard_keep_your_badges_and_points),
                            color = tc.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = stringResource(R.string.scoreboard_they_re_saved_on_this_device_sign),
                            color = tc.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TactileGameButton(
                                text = stringResource(R.string.scoreboard_continue_as_guest),
                                tone = TactileButtonTone.SECONDARY,
                                height = 48.dp,
                                onClick = onDismissGuestSavePrompt,
                                modifier = Modifier.weight(1f)
                            )
                            TactileGameButton(
                                text = stringResource(R.string.scoreboard_save_progress),
                                tone = TactileButtonTone.PRIMARY,
                                height = 48.dp,
                                onClick = onSaveProgress,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (!teamMode) Surface(
                shape = RoundedCornerShape(14.dp),
                color = tc.elevatedSurface,
                border = BorderStroke(1.dp, tc.border.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.scoreboard_player), color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.9f))
                        if (!isMatchOver) {
                            Text(stringResource(R.string.scoreboard_bid_won), color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                        }
                        Text(stringResource(R.string.scoreboard_round_2), color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.8f))
                        Text(stringResource(R.string.scoreboard_total), color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.85f))
                    }
                    HorizontalDivider(color = tc.border.copy(alpha = 0.35f))

                    val topScore = sortedResults.firstOrNull()?.totalScoreAfter
                    // Scores count up first, then the rows trade places if the order changed.
                    val scoreCount = remember(currentRound) { Animatable(0f) }
                    val rankMove = remember(currentRound) { Animatable(0f) }
                    LaunchedEffect(currentRound) {
                        delay(260L)
                        scoreCount.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
                        rankMove.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
                    }
                    val previousOrder = remember(summary) {
                        if (currentRound <= 1) sortedResults.map { it.playerId }
                        else sortedResults.sortedByDescending { it.totalScoreAfter - it.roundDelta }.map { it.playerId }
                    }
                    val hasSettled by remember(currentRound) { derivedStateOf { rankMove.value > 0.5f } }
                    var rowHeight by remember { mutableIntStateOf(0) }
                    sortedResults.forEachIndexed { finalIndex, row ->
                        val previousIndex = previousOrder.indexOf(row.playerId)
                        val index = if (hasSettled) finalIndex else previousIndex
                        val isMe = row.playerId == localPlayerId
                        val isLeader = index == 0 && (!hasSettled || row.totalScoreAfter == topScore)
                        val deltaText = if (row.roundDelta >= 0) "+${row.roundDelta}" else "${row.roundDelta}"
                        val deltaColor = if (row.isExactHit) tc.success else tc.danger
                        val rankBadge = when (index) {
                            0 -> if (isMatchOver) "🥇" else "👑"
                            1 -> if (isMatchOver) "🥈" else "2."
                            2 -> if (isMatchOver) "🥉" else "3."
                            else -> "${index + 1}."
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isLeader -> tc.softGoldTint
                                isMe -> tc.surface.copy(alpha = 0.7f)
                                else -> Color.Transparent
                            },
                            border = when {
                                isLeader -> BorderStroke(1.2.dp, tc.goldAccent)
                                isMe -> BorderStroke(1.dp, tc.border.copy(alpha = 0.75f))
                                else -> null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (previousIndex > finalIndex) 1f else 0f)
                                .onSizeChanged { rowHeight = it.height }
                                .graphicsLayer {
                                    val step = rowHeight + 9.dp.toPx()
                                    translationY = (previousIndex - finalIndex) * step * (1f - rankMove.value)
                                }
                                .clip(RoundedCornerShape(10.dp))
                                .goldShimmerSweep(enabled = isMatchOver && isLeader && !draw)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    // Every row has the same height, so rows can trade places cleanly.
                                    .heightIn(min = 38.dp)
                                    .padding(horizontal = 6.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1.9f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (isMatchOver && isLeader && !draw) {
                                        AnimatedWinnerCrown(fontSize = 14.sp)
                                    } else {
                                        Text(
                                            text = rankBadge,
                                            color = if (isLeader) tc.antiqueGoldLabel else tc.textSecondary,
                                            fontSize = if (isMatchOver && index < 3) 14.sp else 12.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    Text(
                                        text = resultName(row.playerId, row.playerName),
                                        color = tc.textPrimary,
                                        fontSize = if (isLeader) 14.sp else 13.sp,
                                        fontWeight = if (isLeader || isMe) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isMe) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = tc.goldAccent
                                        ) {
                                            Text(
                                                text = stringResource(R.string.scoreboard_you),
                                                color = EspressoPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    } else if (row.playerId in botPlayerIds) {
                                        BotBadgeIcon(badgeSize = 13.dp)
                                    }
                                }
                                if (!isMatchOver) {
                                    Text(
                                        text = "${row.bid} / ${row.tricksWon}",
                                        color = if (row.isExactHit) tc.success else tc.textSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        modifier = Modifier.weight(0.9f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.weight(0.8f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
                                ) {
                                    Text(
                                        text = deltaText,
                                        color = deltaColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                    )
                                    if (row.isExactHit) ExactBidStamp(currentRound, delayMillis = 320L + finalIndex * 110L)
                                }
                                Text(
                                    text = (row.totalScoreAfter - row.roundDelta + (row.roundDelta * scoreCount.value).roundToInt()).toString(),
                                    color = if (isLeader) tc.antiqueGoldLabel else tc.textPrimary,
                                    fontSize = if (isLeader) 15.sp else 14.sp,
                                    fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.End,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.weight(0.85f)
                                )
                            }
                        }
                        if (finalIndex < sortedResults.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = if (isLeader || isMe) Color.Transparent else tc.border.copy(alpha = 0.16f)
                            )
                        }
                    }
                }
            }
            }

            if (isMatchOver && onOpenRecentPlayers != null) {
                androidx.compose.material3.TextButton(onClick = onOpenRecentPlayers, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.friends_after_match), color = tc.textPrimary)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TactileGameButton(
                    text = if (isMatchOver) stringResource(R.string.scoreboard_back_to_home) else stringResource(R.string.scoreboard_leave),
                    tone = if (isMatchOver && onPlayAgain == null) TactileButtonTone.PRIMARY else TactileButtonTone.SECONDARY,
                    height = 48.dp,
                    onClick = onExitToMenu,
                    modifier = Modifier.weight(1f)
                )
                if (isMatchOver && onPlayAgain != null) {
                    TactileGameButton(
                        text = playAgainLabel,
                        tone = TactileButtonTone.PRIMARY,
                        height = 48.dp,
                        onClick = onPlayAgain,
                        modifier = Modifier.weight(1.2f)
                    )
                }

                if (!isMatchOver && !isOnlineMatch) {
                    val buttonLabel = if (isGuidedPractice) stringResource(R.string.scoreboard_next_round) else stringResource(R.string.scoreboard_start_round, currentRound + 1)
                    TactileGameButton(
                        text = buttonLabel,
                        tone = TactileButtonTone.PRIMARY,
                        height = 48.dp,
                        onClick = onNextRound,
                        modifier = Modifier.weight(1.5f)
                    )
                } else if (!isMatchOver) {
                    NextRoundCountdown(
                        roundNumber = currentRound + 1,
                        secondsRemaining = nextRoundSecondsRemaining,
                        durationSeconds = nextRoundCountdownSeconds,
                        isHost = canAdvanceOnline,
                        modifier = Modifier.weight(1.5f)
                    )
                }
            }
        }
    }
}

/** A small tick that lands like a rubber stamp beside the points of an exact bid. */
@Composable
private fun ExactBidStamp(roundNumber: Int, delayMillis: Long) {
    val tc = TrumpTheme.colors
    val landed = remember(roundNumber) { Animatable(0f) }
    LaunchedEffect(roundNumber) {
        delay(delayMillis)
        landed.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 520f))
    }
    Icon(
        imageVector = Icons.Filled.Check,
        contentDescription = stringResource(R.string.scoreboard_exact_bid),
        tint = tc.success,
        modifier = Modifier
            .graphicsLayer {
                val size = 2.1f - 1.1f * landed.value
                scaleX = size
                scaleY = size
                rotationZ = -12f
                alpha = (landed.value * 2f).coerceIn(0f, 1f)
            }
            .size(15.dp)
            .border(1.4.dp, tc.success, CircleShape)
            .padding(2.dp)
    )
}

@Composable
private fun NextRoundCountdown(
    roundNumber: Int,
    secondsRemaining: Int?,
    durationSeconds: Int,
    isHost: Boolean,
    modifier: Modifier = Modifier
) {
    val tc = TrumpTheme.colors
    val progress = remember(roundNumber) { Animatable(0f) }
    var startingDots by remember(roundNumber) { mutableStateOf(1) }
    LaunchedEffect(isHost, secondsRemaining, roundNumber) {
        if (isHost && secondsRemaining != null && secondsRemaining <= 0) {
            while (true) {
                delay(350)
                startingDots = startingDots % 3 + 1
            }
        } else {
            startingDots = 1
        }
    }
    LaunchedEffect(roundNumber, secondsRemaining, durationSeconds, isHost) {
        if (!isHost || secondsRemaining == null) return@LaunchedEffect
        val remaining = secondsRemaining.coerceIn(0, durationSeconds)
        val elapsed = durationSeconds - remaining
        progress.snapTo(elapsed.toFloat() / durationSeconds)
        if (remaining > 0) {
            progress.animateTo((elapsed + 1f) / durationSeconds, tween(1_000, easing = LinearEasing))
        }
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tc.softGoldTint,
        border = BorderStroke(1.2.dp, tc.goldAccent),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        val showProgress = isHost && secondsRemaining != null
        Box(
            modifier = if (showProgress) {
                Modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress.value, 0f..1f) }
            } else Modifier,
            contentAlignment = Alignment.Center
        ) {
            if (showProgress) {
                Canvas(Modifier.matchParentSize()) {
                    val fillWidth = size.width * progress.value
                    if (fillWidth > 0f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(tc.goldAccent.copy(alpha = 0.20f), tc.goldAccent.copy(alpha = 0.42f)),
                                endX = fillWidth
                            ),
                            size = Size(fillWidth, size.height)
                        )
                    }
                }
            }
            Text(
                text = when {
                    !isHost -> stringResource(R.string.scoreboard_waiting_for_host)
                    secondsRemaining == null -> stringResource(R.string.scoreboard_waiting_for_host)
                    secondsRemaining <= 0 -> "Starting Round $roundNumber${".".repeat(startingDots)}"
                    else -> stringResource(R.string.scoreboard_round_deals_in_s, roundNumber, secondsRemaining)
                },
                color = tc.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun AnimatedXpRewardPill(
    xpEarned: Int,
    modifier: Modifier = Modifier
) {
    val tc = TrumpTheme.colors
    val xpProgress = remember(xpEarned) { Animatable(0f) }
    val scaleAnim = remember(xpEarned) { Animatable(0.84f) }
    val burstProgress = remember(xpEarned) { Animatable(0f) }

    LaunchedEffect(xpEarned) {
        delay(140)
        coroutineScope {
            launch {
                scaleAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                xpProgress.animateTo(
                    targetValue = xpEarned.toFloat(),
                    animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
                )
            }
        }
        // Celebration pop + golden sparkle burst once count-up finishes
        burstProgress.snapTo(0f)
        scaleAnim.animateTo(1.12f, animationSpec = tween(durationMillis = 110))
        coroutineScope {
            launch {
                scaleAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "xpSheen")
    val sheenOffset by infiniteTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, delayMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "xpSheenOffset"
    )

    val displayXp = xpProgress.value.roundToInt().coerceIn(0, xpEarned)
    val burst = burstProgress.value

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.scale(scaleAnim.value)
    ) {
        if (burst > 0f && burst < 1f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val starAngles = listOf(18f, 68f, 138f, 202f, 288f, 336f)
                val alpha = (1f - burst).coerceIn(0f, 1f)
                val cx = size.width / 2f
                val cy = size.height / 2f
                starAngles.forEachIndexed { idx, deg ->
                    val rad = Math.toRadians(deg.toDouble())
                    val distX = (size.width * 0.48f) + burst * 20.dp.toPx()
                    val distY = (size.height * 0.52f) + burst * 16.dp.toPx()
                    val x = cx + cos(rad).toFloat() * distX
                    val y = cy + sin(rad).toFloat() * distY
                    val r = (3.4f - idx % 2).dp.toPx() * (1f - burst * 0.45f)
                    drawCircle(
                        color = tc.goldAccent.copy(alpha = alpha * 0.9f),
                        radius = r,
                        center = Offset(x, y)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = tc.softGoldTint,
            border = BorderStroke(1.2.dp, tc.goldAccent),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .drawWithContent {
                    drawContent()
                    val sweepWidth = size.width * 0.45f
                    val startX = sheenOffset * size.width - sweepWidth * 0.5f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.28f),
                                Color.Transparent
                            ),
                            start = Offset(startX, 0f),
                            end = Offset(startX + sweepWidth, size.height)
                        )
                    )
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "✨",
                    fontSize = 12.sp
                )
                Text(
                    text = stringResource(R.string.scoreboard_xp, displayXp),
                    color = tc.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun AnimatedCoinRewardPill(coinsEarned: Int) {
    val tc = TrumpTheme.colors
    val count = remember(coinsEarned) { Animatable(0f) }
    LaunchedEffect(coinsEarned) {
        count.animateTo(
            targetValue = coinsEarned.toFloat(),
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
        )
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tc.softGoldTint,
        border = BorderStroke(1.2.dp, tc.goldAccent)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            GoldCoinBadge(size = 22.dp)
            Text(
                text = stringResource(R.string.scoreboard_coins, count.value.roundToInt().coerceAtLeast(0)),
                color = tc.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
internal fun Modifier.goldShimmerSweep(enabled: Boolean): Modifier {
    if (!enabled) return this
    val tc = TrumpTheme.colors
    val transition = rememberInfiniteTransition(label = "winnerGoldShimmer")
    val offset by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, delayMillis = 650, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "winnerGoldShimmerOffset"
    )
    return drawWithContent {
        drawContent()
        val sweepWidth = size.width * 0.42f
        val startX = offset * size.width - sweepWidth * 0.5f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    tc.brightGold.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.20f),
                    Color.Transparent
                ),
                start = Offset(startX, 0f),
                end = Offset(startX + sweepWidth, size.height)
            )
        )
    }
}

@Composable
internal fun AnimatedWinnerCrown(
    fontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    val entryScale = remember { Animatable(0.35f) }
    val entrySpin = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        coroutineScope {
            launch {
                entryScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                entrySpin.animateTo(
                    targetValue = 360f,
                    animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
                )
            }
        }
    }
    val infinite = rememberInfiniteTransition(label = "winnerCrown")
    val sway by infinite.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "winnerCrownSway"
    )
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "winnerCrownPulse"
    )
    Text(
        text = "👑",
        fontSize = fontSize,
        modifier = modifier.graphicsLayer {
            val s = entryScale.value * pulse
            scaleX = s
            scaleY = s
            rotationZ = entrySpin.value + sway
        }
    )
}
