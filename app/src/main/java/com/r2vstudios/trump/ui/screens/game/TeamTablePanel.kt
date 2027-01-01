package com.r2vstudios.trump.ui.screens.game

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.domain.model.*
import com.r2vstudios.trump.ui.components.SeatTeam
import com.r2vstudios.trump.ui.components.SharedCardStack
import com.r2vstudios.trump.ui.components.goldShimmerSweep
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldBright
import com.r2vstudios.trump.ui.theme.CardBackTop
import com.r2vstudios.trump.ui.theme.CardIvory
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlinx.coroutines.delay

internal const val HIGH_FIVE = "🙌"

private val OurPanelTop = Color(0xFF21426E)
private val OurPanelMid = Color(0xFF142A4A)
private val OurPanelDeep = Color(0xFF0C1A30)
private val OurEyebrow = Color(0xFFA9CCF2)
private val OurMeterStart = Color(0xFF5FAEF5)
private val OurMeterEnd = Color(0xFFAEE0FF)
private val OurOverCoral = Color(0xFFFFA08E)
private val OurOverFill = Color(0xFFE87364)

private val RivalPanelTop = Color(0xFF6B283C)
private val RivalPanelMid = Color(0xFF471A2B)
private val RivalPanelDeep = Color(0xFF2E0F1C)
private val RivalEyebrow = Color(0xFFF0B5C4)
private val RivalMeterStart = Color(0xFFD9728C)
private val RivalMeterEnd = Color(0xFFFFC1CE)
private val RivalOverFill = Color(0xFFE56A61)

@Composable
internal fun TeamTablePanel(
    state: MatchState,
    viewerId: String,
    partner: Player,
    cards: Int,
    style: String,
    emotes: Map<String, TableEmote>,
    viewerTurn: Boolean,
    deckModifier: Modifier = Modifier,
    seat: @Composable () -> Unit
) {
    val tc = TrumpTheme.colors
    val goal = state.teamProgress(viewerId)
    val sent = emotes[viewerId]?.takeIf { it.emoji == HIGH_FIVE }
    // Keep the invitation alive across the transition into the next trick.
    var botInvite by remember(state.matchId, state.currentRound, partner.id) { mutableStateOf(false) }
    LaunchedEffect(state.matchId, state.currentRound, partner.id, state.lastTrickWinnerId, goal.won) {
        botInvite = partner.isBot && state.phase == GamePhase.TRICK_COMPLETE &&
            state.lastTrickWinnerId == viewerId && goal.won == goal.target
        if (botInvite) {
            delay(2800)
            botInvite = false
        }
    }
    val received = botInvite || emotes[partner.id]?.emoji == HIGH_FIVE
    var botReply by remember(state.matchId, partner.id, sent?.id) { mutableStateOf(false) }
    LaunchedEffect(sent?.id, partner.id, partner.isBot) {
        if (sent != null && partner.isBot) {
            delay(480)
            botReply = true
        }
    }
    val together = sent != null && (received || botReply)
    val myTurn = viewerTurn &&
        (state.phase == GamePhase.BIDDING || state.phase == GamePhase.PLAYING)
    val headline = when {
        myTurn && state.phase == GamePhase.BIDDING -> R.string.team_your_bid
        myTurn -> R.string.team_your_turn
        together -> R.string.team_high_five_pair
        received -> R.string.team_high_five_incoming
        goal.partnerWon && goal.target != null && goal.won > goal.target -> R.string.team_partner_took_trick
        goal.partnerWon -> R.string.team_partner_win
        state.activePlayerId == partner.id && state.phase == GamePhase.BIDDING -> R.string.team_partner_bids
        state.activePlayerId == partner.id && state.phase == GamePhase.PLAYING -> R.string.team_partner_turn
        else -> R.string.team_partner
    }
    val celebrate = together || (goal.partnerWon && goal.target != null && goal.won <= goal.target)
    val burst = remember { Animatable(1f) }
    LaunchedEffect(together) {
        if (together) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(800))
        }
    }
    val pop = remember { Animatable(1f) }
    LaunchedEffect(celebrate) {
        if (celebrate) {
            pop.animateTo(1.06f, tween(145))
            pop.animateTo(1f, tween(230))
        } else pop.snapTo(1f)
    }

    Row(
        Modifier.fillMaxWidth().height(34.dp).then(deckModifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            SharedCardStack(cards / 2, style = style)
        }
        Surface(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .widthIn(max = 148.dp)
                .graphicsLayer { scaleX = pop.value; scaleY = pop.value },
            shape = RoundedCornerShape(20.dp),
            color = if (myTurn || celebrate) tc.brightGold else CardBackTop,
            border = BorderStroke(
                width = 1.dp,
                color = if (myTurn || celebrate) CardIvory.copy(alpha = 0.55f) else BrassGold.copy(alpha = 0.45f)
            ),
            shadowElevation = if (myTurn || celebrate) 5.dp else 2.dp
        ) {
            Text(
                stringResource(headline),
                color = if (myTurn || celebrate) EspressoPrimary else CardIvory,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
            )
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            SharedCardStack(cards - cards / 2, style = style)
        }
    }

    val opponents = state.players.filter { it.seatIndex % 2 != partner.seatIndex % 2 }
    val bidding = state.phase == GamePhase.BIDDING
    val tricksPlayed = state.tricksWon.values.sum() + if (state.phase == GamePhase.TRICK_COMPLETE) 1 else 0
    val tricksLeft = (state.cardsPerHand - tricksPlayed).coerceAtLeast(0)
    val isFinalRound = state.currentRound >= state.totalRounds
    val totalTableBids = state.bids.values.sum()
    val ourScore = state.scores[viewerId] ?: 0
    val oppAnchor = opponents.firstOrNull()
    val oppScore = oppAnchor?.id?.let { state.scores[it] } ?: 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Our Tricks plaque
        OurTricksPanel(
            goal = goal,
            teamScore = ourScore,
            firstBid = state.bids[viewerId],
            secondBid = state.bids[partner.id],
            tricksLeft = tricksLeft,
            trickNumber = state.trickNumber,
            scoreDiff = ourScore - oppScore,
            isFinalRound = isFinalRound,
            totalTableBids = totalTableBids,
            bidding = bidding,
            celebrate = celebrate,
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 122.dp)
                .fillMaxHeight()
        )

        // Center: Teammate seat
        Box(Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }) {
            seat()
            if (together) {
                Canvas(Modifier.matchParentSize()) {
                    val t = burst.value
                    repeat(16) { i ->
                        val angle = i * Math.PI / 8
                        val ray = Offset(kotlin.math.cos(angle).toFloat(), kotlin.math.sin(angle).toFloat())
                        val start = center + ray * (size.height * (.35f + .42f * t))
                        drawLine(
                            color = (if (i % 2 == 0) tc.brightGold else CardIvory).copy(alpha = 1f - t),
                            start = start, end = start + ray * 7.dp.toPx(),
                            strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        // Right: Opponent Tricks plaque (same height & opposite side of teammate)
        if (oppAnchor != null) {
            OpponentTricksPanel(
                goal = state.teamProgress(oppAnchor.id),
                teamScore = oppScore,
                firstBid = opponents.getOrNull(0)?.id?.let { state.bids[it] },
                secondBid = opponents.getOrNull(1)?.id?.let { state.bids[it] },
                tricksLeft = tricksLeft,
                trickNumber = state.trickNumber,
                scoreDiff = oppScore - ourScore,
                isFinalRound = isFinalRound,
                totalTableBids = totalTableBids,
                bidding = bidding,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 122.dp)
                    .fillMaxHeight()
            )
        } else {
            Spacer(Modifier.weight(1f).widthIn(max = 122.dp))
        }
    }
}

@Composable
private fun OurTricksPanel(
    goal: TeamProgress,
    teamScore: Int,
    firstBid: Int?,
    secondBid: Int?,
    tricksLeft: Int,
    trickNumber: Int,
    scoreDiff: Int,
    isFinalRound: Boolean,
    totalTableBids: Int,
    bidding: Boolean,
    celebrate: Boolean,
    modifier: Modifier = Modifier
) {
    val tc = TrumpTheme.colors
    val target = goal.target
    val won = goal.won
    val team = SeatTeam.OURS
    val gold = tc.brightGold
    val isExact = !bidding && target != null && won == target
    val isOver = !bidding && target != null && won > target

    var highlight by remember { mutableStateOf(false) }
    val countPop = remember { Animatable(1f) }
    LaunchedEffect(won, target, bidding) {
        highlight = !bidding && won > 0
        if (highlight) {
            countPop.animateTo(1.16f, tween(130))
            countPop.animateTo(1f, tween(210))
            delay(260)
            highlight = false
        }
    }

    val borderBrush = remember(celebrate, isExact, isOver, gold) {
        when {
            celebrate || isExact -> Brush.verticalGradient(listOf(gold, BrassGold.copy(alpha = 0.72f)))
            isOver -> Brush.verticalGradient(listOf(OurOverCoral.copy(alpha = 0.75f), OurOverFill.copy(alpha = 0.45f)))
            else -> Brush.verticalGradient(listOf(BrassGoldBright.copy(alpha = 0.55f), team.progress.copy(alpha = 0.28f)))
        }
    }
    val valueColor by animateColorAsState(
        targetValue = when {
            bidding || target == null -> CardIvory
            isOver -> OurOverCoral
            isExact -> gold
            highlight -> Color(0xFFD5EEFF)
            else -> CardIvory
        },
        animationSpec = tween(260),
        label = "teamTrickCount"
    )
    val meterBrush = when {
        isOver -> Brush.horizontalGradient(listOf(OurOverFill, OurOverCoral))
        isExact -> Brush.horizontalGradient(listOf(BrassGold, gold))
        else -> Brush.horizontalGradient(listOf(OurMeterStart, OurMeterEnd))
    }
    val pillBg by animateColorAsState(
        targetValue = when {
            bidding -> Color.White.copy(alpha = 0.11f)
            isOver -> OurOverFill.copy(alpha = 0.24f)
            isExact -> gold.copy(alpha = 0.22f)
            else -> team.progress.copy(alpha = 0.14f)
        },
        animationSpec = tween(260),
        label = "teamPillBg"
    )
    val pillBorder by animateColorAsState(
        targetValue = when {
            bidding -> OurEyebrow.copy(alpha = 0.24f)
            isOver -> OurOverCoral.copy(alpha = 0.55f)
            isExact -> gold.copy(alpha = 0.62f)
            else -> team.progress.copy(alpha = 0.28f)
        },
        animationSpec = tween(260),
        label = "teamPillBorder"
    )
    val pillTextColor = when {
        bidding -> Color(0xFFE7F2FF)
        isOver -> OurOverCoral
        isExact -> gold
        else -> OurEyebrow
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = OurPanelMid,
        border = BorderStroke(1.2.dp, borderBrush),
        shadowElevation = if (celebrate || isExact) 7.dp else 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(OurPanelTop, OurPanelMid, OurPanelDeep)))
                .goldShimmerSweep(enabled = isExact)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = team.symbol,
                        color = if (isExact) gold else team.progress,
                        fontSize = 11.sp,
                        lineHeight = 10.sp
                    )
                    Text(
                        text = stringResource(R.string.team_table_panel_ours),
                        color = OurEyebrow,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        letterSpacing = 0.5.sp,
                        lineHeight = 10.sp
                    )
                }
                Text(
                    text = "${teamScore}p",
                    color = if (teamScore < 0) OurOverCoral else gold,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    lineHeight = 10.sp,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
            Text(
                text = "$won / ${target ?: "?"}",
                color = valueColor,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                lineHeight = 20.sp,
                maxLines = 1,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                modifier = Modifier.graphicsLayer { scaleX = countPop.value; scaleY = countPop.value }
            )
            if (!bidding) {
                PremiumTrickMeter(
                    goal = goal,
                    fillBrush = meterBrush,
                    trackColor = Color(0xFF081220).copy(alpha = 0.65f),
                    rimColor = (if (isExact) gold else if (isOver) OurOverCoral else team.progress).copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth().height(5.5.dp)
                )
            }
            val hint = when {
                bidding -> "${firstBid?.toString() ?: "?"} + ${secondBid?.toString() ?: "?"}"
                target == null -> "?"
                isOver -> overTrickStatus(won, target, trickNumber)
                isExact -> exactTrickStatus(target, tricksLeft, trickNumber, stringResource(R.string.team_exact))
                else -> situationalTrickStatus(won, target, tricksLeft, trickNumber, scoreDiff, isFinalRound, totalTableBids)
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = pillBg,
                border = BorderStroke(0.6.dp, pillBorder)
            ) {
                Text(
                    text = hint,
                    color = pillTextColor,
                    fontSize = 11.sp,
                    lineHeight = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun OpponentTricksPanel(
    goal: TeamProgress,
    teamScore: Int,
    firstBid: Int?,
    secondBid: Int?,
    tricksLeft: Int,
    trickNumber: Int,
    scoreDiff: Int,
    isFinalRound: Boolean,
    totalTableBids: Int,
    bidding: Boolean,
    modifier: Modifier = Modifier
) {
    val team = SeatTeam.THEIRS
    val gold = TrumpTheme.colors.brightGold
    val target = goal.target
    val won = goal.won
    val isExact = !bidding && target != null && won == target
    val isOver = !bidding && target != null && won > target

    val borderBrush = when {
        isExact -> Brush.verticalGradient(listOf(gold.copy(alpha = 0.85f), RivalEyebrow.copy(alpha = 0.45f)))
        isOver -> Brush.verticalGradient(listOf(RivalOverFill.copy(alpha = 0.8f), RivalPanelDeep))
        else -> Brush.verticalGradient(listOf(RivalEyebrow.copy(alpha = 0.48f), Color(0xFF1F0A13)))
    }
    val meterBrush = when {
        isOver -> Brush.horizontalGradient(listOf(RivalOverFill, OurOverCoral))
        isExact -> Brush.horizontalGradient(listOf(BrassGold, gold))
        else -> Brush.horizontalGradient(listOf(RivalMeterStart, RivalMeterEnd))
    }
    val valueColor by animateColorAsState(
        targetValue = when {
            isExact -> gold
            isOver -> OurOverCoral
            else -> CardIvory
        },
        animationSpec = tween(260),
        label = "rivalTrickCount"
    )
    val pillBg by animateColorAsState(
        targetValue = when {
            bidding -> Color.White.copy(alpha = 0.10f)
            isOver -> RivalOverFill.copy(alpha = 0.24f)
            isExact -> gold.copy(alpha = 0.22f)
            else -> team.progress.copy(alpha = 0.14f)
        },
        animationSpec = tween(260),
        label = "rivalPillBg"
    )
    val pillBorder by animateColorAsState(
        targetValue = when {
            bidding -> RivalEyebrow.copy(alpha = 0.24f)
            isOver -> OurOverCoral.copy(alpha = 0.55f)
            isExact -> gold.copy(alpha = 0.62f)
            else -> team.progress.copy(alpha = 0.28f)
        },
        animationSpec = tween(260),
        label = "rivalPillBorder"
    )
    val pillTextColor = when {
        bidding -> Color(0xFFFFE5EC)
        isOver -> OurOverCoral
        isExact -> gold
        else -> RivalEyebrow
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = RivalPanelMid,
        border = BorderStroke(1.2.dp, borderBrush),
        shadowElevation = if (isExact) 6.dp else 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(RivalPanelTop, RivalPanelMid, RivalPanelDeep)))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = team.symbol,
                        color = if (isExact) gold else team.progress,
                        fontSize = 11.sp,
                        lineHeight = 10.sp
                    )
                    Text(
                        text = stringResource(R.string.team_table_panel_theirs),
                        color = RivalEyebrow,
                        fontSize = 11.sp,
                        letterSpacing = 0.5.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = "${teamScore}p",
                    color = if (teamScore < 0) OurOverCoral else gold,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    lineHeight = 10.sp,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
            Text(
                text = if (bidding) "$won / ${target ?: "?"}" else "$won / ${target ?: "—"}",
                color = valueColor,
                fontSize = 18.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
            if (!bidding) {
                PremiumTrickMeter(
                    goal = goal,
                    fillBrush = meterBrush,
                    trackColor = Color(0xFF1F0A13).copy(alpha = 0.72f),
                    rimColor = (if (isExact) gold else if (isOver) OurOverCoral else team.progress).copy(alpha = 0.28f),
                    modifier = Modifier.fillMaxWidth().height(5.5.dp)
                )
            }
            val hint = when {
                bidding -> "${firstBid?.toString() ?: "?"} + ${secondBid?.toString() ?: "?"}"
                target == null -> "—"
                isOver -> overTrickStatus(won, target, trickNumber)
                isExact -> exactTrickStatus(target, tricksLeft, trickNumber, stringResource(R.string.team_exact))
                else -> situationalTrickStatus(won, target, tricksLeft, trickNumber, scoreDiff, isFinalRound, totalTableBids)
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = pillBg,
                border = BorderStroke(0.6.dp, pillBorder)
            ) {
                Text(
                    text = hint,
                    color = pillTextColor,
                    fontSize = 11.sp,
                    lineHeight = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

private fun pickVariant(seed: Int, vararg options: String): String =
    options[(seed and 0x7FFFFFFF) % options.size]

private fun overTrickStatus(won: Int, target: Int, trickNumber: Int): String {
    val over = won - target
    val seed = trickNumber + won + target
    return when {
        target == 0 -> pickVariant(seed, "Zero blown!", "Nil busted")
        over == 1 -> pickVariant(seed, "↑ 1 over", "Duck now!", "Damage control")
        over >= 3 -> pickVariant(seed, "↑ $over over", "Bleeding pts")
        else -> pickVariant(seed, "↑ $over over", "Try to duck")
    }
}

private fun exactTrickStatus(
    target: Int,
    tricksLeft: Int,
    trickNumber: Int,
    fallbackExact: String
): String {
    val seed = trickNumber + target
    return when {
        target == 0 && tricksLeft > 0 -> pickVariant(seed, "✓ Hold zero", "✓ Dodge mode", "✓ Clean 0!")
        tricksLeft == 0 -> pickVariant(seed, "✓ Bid nailed!", "✓ Exact hit!")
        tricksLeft in 1..3 -> pickVariant(seed, "✓ Hold steady", "✓ Duck it all", "✓ Lock it in")
        else -> pickVariant(seed, "✓ $fallbackExact", "✓ Target hit!", "✓ Stay low")
    }
}

private fun situationalTrickStatus(
    won: Int,
    target: Int,
    tricksLeft: Int,
    trickNumber: Int,
    scoreDiff: Int,
    isFinalRound: Boolean,
    totalTableBids: Int
): String {
    val needed = target - won
    val seed = trickNumber + won * 3 + target * 7
    return when {
        needed > tricksLeft -> if (needed - tricksLeft == 1) {
            pickVariant(seed, "1 trick short", "Just short")
        } else {
            pickVariant(seed, "Short (−${needed - tricksLeft})", "Out of reach")
        }
        needed == tricksLeft && needed > 0 -> when {
            needed == 1 -> pickVariant(seed, "Last chance!", "Final shot!")
            needed <= 3 -> pickVariant(seed, "Sweep $needed!", "All $needed now!")
            else -> pickVariant(seed, "Need all $needed", "No misses left")
        }
        needed == 1 -> when {
            tricksLeft <= 2 -> pickVariant(seed, "Final 1!", "Clutch 1!")
            tricksLeft <= 4 -> pickVariant(seed, "Just 1 more", "One away!")
            tricksLeft <= 7 -> pickVariant(seed, "1 to lock it", "Almost home")
            else -> pickVariant(seed, "1 away", "In sight")
        }
        won == 0 -> when {
            trickNumber <= 1 -> when {
                isFinalRound && scoreDiff < 0 -> "Comeback time"
                totalTableBids > 13 -> "Dogfight!"
                else -> "Opening"
            }
            trickNumber == 2 -> pickVariant(seed, "Hunting $target", "On the hunt")
            trickNumber <= 4 -> pickVariant(seed, "Seeking 1st", "Break the ice")
            tricksLeft <= target + 1 -> pickVariant(seed, "Urgent · 0/$target", "Need a spark")
            tricksLeft <= target + 3 -> pickVariant(seed, "Clock ticking", "Time's tight")
            else -> pickVariant(seed, "No tricks yet", "Waiting...")
        }
        isFinalRound && kotlin.math.abs(scoreDiff) <= 4 && trickNumber >= 6 ->
            pickVariant(seed, "Neck & neck!", "Match point!")
        isFinalRound && scoreDiff < -4 && needed >= 2 ->
            pickVariant(seed, "Comeback bid", "Rally time!")
        tricksLeft <= 5 && needed >= tricksLeft - 1 ->
            pickVariant(seed, "Razor thin", "No margin")
        tricksLeft <= 4 && needed >= 3 ->
            pickVariant(seed, "Crunch · $needed left", "Clutch time")
        tricksLeft <= 3 ->
            pickVariant(seed, "Tight · $needed left", "Pressure on")
        scoreDiff >= 8 && won * 2 >= target ->
            pickVariant(seed, "Protect lead", "In control")
        target >= 8 && won >= 5 && needed >= 3 ->
            pickVariant(seed, "Power run!", "Dominant")
        target >= 8 && won >= 3 && trickNumber <= 6 ->
            pickVariant(seed, "Rolling!", "Big bid pace")
        won * 3 >= target * 2 -> when (needed) {
            2 -> pickVariant(seed, "Closing in", "2 to lock")
            3 -> pickVariant(seed, "In sight", "Heating up")
            else -> pickVariant(seed, "Almost there", "Home stretch")
        }
        won * 2 >= target -> when {
            trickNumber <= 5 -> pickVariant(seed, "Strong start", "Hot start!")
            trickNumber <= 8 -> pickVariant(seed, "Halfway+", "Steady climb")
            else -> pickVariant(seed, "In reach", "Within grasp")
        }
        won == 1 && trickNumber <= 3 -> pickVariant(seed, "First blood", "Off the mark")
        won == 1 -> pickVariant(seed, "On the board", "1st down")
        won == 2 && trickNumber <= 5 -> pickVariant(seed, "Warming up", "Finding rhythm")
        trickNumber <= 7 -> pickVariant(seed, "Gaining ground", "Building up")
        else -> pickVariant(seed, "Chasing $target", "Stay sharp")
    }
}

@Composable
private fun PremiumTrickMeter(
    goal: TeamProgress,
    fillBrush: Brush,
    trackColor: Color,
    rimColor: Color,
    modifier: Modifier
) {
    val target = goal.target
    val won = goal.won
    val progress by animateFloatAsState(
        targetValue = when {
            target == null -> 0f
            target == 0 -> 1f
            else -> (won.toFloat() / target).coerceIn(0f, 1f)
        },
        animationSpec = tween(360),
        label = "teamTricks"
    )
    Canvas(modifier) {
        val h = size.height
        val radius = CornerRadius(h / 2f, h / 2f)
        drawRoundRect(color = trackColor, size = size, cornerRadius = radius)
        drawRoundRect(color = rimColor, size = size, cornerRadius = radius, style = Stroke(width = 0.7.dp.toPx()))
        if (progress > 0f) {
            val fillWidth = (size.width * progress).coerceAtLeast(h).coerceAtMost(size.width)
            drawRoundRect(
                brush = fillBrush,
                topLeft = Offset.Zero,
                size = Size(fillWidth, h),
                cornerRadius = radius
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.26f),
                topLeft = Offset(1.dp.toPx(), 0.6.dp.toPx()),
                size = Size((fillWidth - 2.dp.toPx()).coerceAtLeast(0f), h * 0.36f),
                cornerRadius = CornerRadius(h * 0.18f, h * 0.18f)
            )
        }
    }
}
