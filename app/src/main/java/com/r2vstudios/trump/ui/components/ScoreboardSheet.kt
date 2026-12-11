package com.r2vstudios.trump.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.domain.model.MatchXpBreakdown
import com.r2vstudios.trump.domain.model.RoundSummary
import com.r2vstudios.trump.domain.model.XpCalculator
import com.r2vstudios.trump.ui.theme.TrumpDisplayFontFamily
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun RoundSummaryOverlay(
    summary: RoundSummary,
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
    onPlayAgain: () -> Unit,
    onExitToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = TrumpTheme.colors
    val sortedResults = summary.results.sortedByDescending { it.totalScoreAfter }
    fun resultName(playerId: String, name: String): String =
        if (isMatchOver && playerId in botPlayerIds) name.removeSuffix(" (Bot)") else name

    val winnerName = sortedResults.firstOrNull()?.let { resultName(it.playerId, it.playerName) }.orEmpty()
    val myRoundResult = sortedResults.firstOrNull { it.playerId == localPlayerId }
    val maxOverlayHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = maxOverlayHeight)
            .padding(16.dp),
        shape = RoundedCornerShape(24.dp),
        color = tc.surface,
        border = BorderStroke(1.5.dp, tc.border),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isMatchOver) "Match Complete" else "Round $currentRound / $totalRounds",
                color = tc.textPrimary,
                fontFamily = TrumpUiFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            myRoundResult?.let { result ->
                val delta = if (result.roundDelta >= 0) "+${result.roundDelta}" else result.roundDelta.toString()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (result.isExactHit) tc.exactGreen.copy(alpha = 0.14f) else tc.goldSoft,
                    border = BorderStroke(
                        1.dp,
                        if (result.isExactHit) tc.exactGreen.copy(alpha = 0.65f) else tc.gold.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${if (isMatchOver) "Final round" else "This round"}  ·  Bid ${result.bid}  ·  Won ${result.tricksWon}  ·  $delta points",
                            color = tc.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (result.isExactHit) {
                                "Exact bid — you called ${result.bid} and won ${result.tricksWon}."
                            } else {
                                "You called ${result.bid} and won ${result.tricksWon}."
                            },
                            color = tc.textSecondary,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            if (isMatchOver) {
                val myRank = (sortedResults.indexOfFirst { it.playerId == localPlayerId } + 1).coerceAtLeast(1)
                val halfCount = (sortedResults.size / 2).coerceAtLeast(1)
                val breakdown = xpBreakdown ?: XpCalculator.previewWithoutDaily(
                    wonMatch = myRank == 1,
                    exactHits = totalExactHitsInMatch,
                    roundsPlayed = totalRounds
                )
                val headlineText = when {
                    myRank == 1 -> "🏆 You Win the Match!"
                    myRank <= halfCount -> "🥈 #$myRank Top Finish • $winnerName Won"
                    else -> "Tough Match (#$myRank) • $winnerName Won"
                }
                val headlineColor = when {
                    myRank == 1 -> tc.exactGreen
                    myRank <= halfCount -> tc.gold
                    else -> tc.dangerCoral
                }
                val breakdownParts = buildList {
                    add("+${breakdown.completionXp} Match")
                    if (breakdown.winXp > 0) add("+${breakdown.winXp} Win")
                    if (breakdown.exactBidXp > 0) add("+${breakdown.exactBidXp} Exact")
                    if (breakdown.questXp > 0) add("+${breakdown.questXp} Club quest")
                    if (breakdown.dailyStreakXp > 0) {
                        add("🔥 +${breakdown.dailyStreakXp} Daily (${breakdown.dailyStreakDays}d)")
                    }
                }
                val coinBreakdownParts = buildList {
                    if (breakdown.completionCoins > 0) add("+${breakdown.completionCoins} Match")
                    if (breakdown.winCoins > 0) add("+${breakdown.winCoins} Win")
                    if (breakdown.exactBidCoins > 0) add("+${breakdown.exactBidCoins} Exact")
                    if (breakdown.dailyQuestCoins > 0) add("+${breakdown.dailyQuestCoins} Daily quest")
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = headlineText,
                        color = headlineColor,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    breakdown.questMessage?.let { message ->
                        Text(message, color = tc.gold, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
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
                    if (breakdown.noRewardMessage == null) Text(
                        text = breakdownParts.joinToString("  •  "),
                        color = tc.textSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    if (breakdown.noRewardMessage == null && coinBreakdownParts.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            GoldCoinBadge(size = 22.dp)
                            Text(
                                text = coinBreakdownParts.joinToString("  •  "),
                                color = tc.textSecondary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    if (breakdown.noRewardMessage == null) Text(
                        text = "🎯 $totalExactHitsInMatch of $totalRounds exact bids",
                        color = if (totalExactHitsInMatch > 0) tc.exactGreen else tc.textSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    if (breakdown.unlockedBadges.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = tc.surface,
                            border = BorderStroke(1.4.dp, tc.gold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (breakdown.unlockedBadges.size == 1) "NEW ACHIEVEMENT" else "NEW ACHIEVEMENTS",
                                    color = tc.gold,
                                    fontSize = 10.sp,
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
                                            color = tc.surfaceElevated,
                                            border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.55f)),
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
                                                        text = "You earned this badge",
                                                        color = tc.gold,
                                                        fontSize = 10.5.sp,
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
                    color = tc.surfaceElevated,
                    border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.75f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = "Keep your badges and points",
                            color = tc.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "They’re saved on this device. Sign in to back them up and use them on another device.",
                            color = tc.textSecondary,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TactileGameButton(
                                text = "Continue as guest",
                                tone = TactileButtonTone.SECONDARY,
                                height = 48.dp,
                                onClick = onDismissGuestSavePrompt,
                                modifier = Modifier.weight(1f)
                            )
                            TactileGameButton(
                                text = "Save progress",
                                tone = TactileButtonTone.PRIMARY,
                                height = 48.dp,
                                onClick = onSaveProgress,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tc.surfaceElevated,
                border = BorderStroke(1.dp, tc.border.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Player", color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.7f))
                        Text("Bid", color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
                        Text("Won", color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
                        Text("Round", color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                        Text("Total", color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = tc.border.copy(alpha = 0.35f))

                    sortedResults.forEachIndexed { index, row ->
                        val isMe = row.playerId == localPlayerId
                        val deltaText = if (row.roundDelta >= 0) "+${row.roundDelta}" else "${row.roundDelta}"
                        val deltaColor = if (row.isExactHit) tc.exactGreen else tc.dangerCoral
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isMe) tc.goldSoft else androidx.compose.ui.graphics.Color.Transparent,
                            border = if (isMe) BorderStroke(1.dp, tc.gold) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1.7f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "${index + 1}. ${resultName(row.playerId, row.playerName)}" + if (isMe) " (You)" else "",
                                        color = tc.textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = if (isMe) FontWeight.ExtraBold else FontWeight.Bold,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (row.playerId in botPlayerIds) {
                                        BotBadgeIcon(badgeSize = 13.dp)
                                    }
                                }
                                Text(
                                    text = row.bid.toString(),
                                    color = tc.textSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.7f)
                                )
                                Text(
                                    text = row.tricksWon.toString(),
                                    color = tc.textPrimary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.7f)
                                )
                                Text(
                                    text = deltaText,
                                    color = deltaColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Text(
                                    text = row.totalScoreAfter.toString(),
                                    color = tc.gold,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                        }
                        if (index < sortedResults.lastIndex) {
                            HorizontalDivider(color = tc.border.copy(alpha = 0.2f))
                        }
                    }
                }
            }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TactileGameButton(
                    text = if (isMatchOver) "Done" else "Leave",
                    tone = TactileButtonTone.SECONDARY,
                    height = 48.dp,
                    onClick = onExitToMenu,
                    modifier = Modifier.weight(1f)
                )

                if (isMatchOver) {
                    TactileGameButton(
                        text = if (canAdvanceOnline) "Rematch" else "Waiting for Host…",
                        enabled = canAdvanceOnline,
                        tone = TactileButtonTone.PRIMARY,
                        height = 48.dp,
                        onClick = onPlayAgain,
                        modifier = Modifier.weight(1.3f)
                    )
                } else if (!isOnlineMatch) {
                    val buttonLabel = if (isGuidedPractice) "Next Round →" else "Start Round ${currentRound + 1} →"
                    TactileGameButton(
                        text = buttonLabel,
                        tone = TactileButtonTone.PRIMARY,
                        height = 48.dp,
                        onClick = onNextRound,
                        modifier = Modifier.weight(1.5f)
                    )
                } else {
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
        color = tc.goldSoft,
        border = BorderStroke(1.2.dp, tc.gold),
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
                                listOf(tc.gold.copy(alpha = 0.20f), tc.gold.copy(alpha = 0.42f)),
                                endX = fillWidth
                            ),
                            size = Size(fillWidth, size.height)
                        )
                    }
                }
            }
            Text(
                text = when {
                    !isHost -> "Waiting for host"
                    secondsRemaining == null || secondsRemaining <= 0 -> "Starting round $roundNumber…"
                    else -> "Round $roundNumber in ${secondsRemaining}s"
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
                        color = tc.gold.copy(alpha = alpha * 0.9f),
                        radius = r,
                        center = Offset(x, y)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = tc.goldSoft,
            border = BorderStroke(1.2.dp, tc.gold),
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
                    text = "+$displayXp XP",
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
        color = tc.goldSoft,
        border = BorderStroke(1.2.dp, tc.gold)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            GoldCoinBadge(size = 22.dp)
            Text(
                text = "+${count.value.roundToInt().coerceAtLeast(0)} Coins",
                color = tc.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
