package com.r2vstudios.trump.ui.screens.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.domain.model.*
import com.r2vstudios.trump.ui.components.SharedCardStack
import com.r2vstudios.trump.ui.theme.CardBackBottom
import com.r2vstudios.trump.ui.theme.CardBackTop
import com.r2vstudios.trump.ui.theme.CardIvory
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlinx.coroutines.delay

private const val HIGH_FIVE = "🙌"

@Composable
internal fun TeamTablePanel(
    state: MatchState,
    viewerId: String,
    partner: Player,
    cards: Int,
    style: String,
    emotes: Map<String, TableEmote>,
    viewerTurn: Boolean,
    enabled: Boolean,
    onHighFive: (String) -> Unit,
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
            pop.animateTo(1.07f, tween(145))
            pop.animateTo(1f, tween(230))
        } else pop.snapTo(1f)
    }
    Row(
        Modifier.fillMaxWidth().height(34.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            SharedCardStack(cards / 2, style = style)
        }
        Box(
            Modifier.padding(horizontal = 8.dp).widthIn(max = 142.dp)
                .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                .clip(RoundedCornerShape(20.dp)).background(if (myTurn || celebrate) tc.brightGold else CardBackTop)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(stringResource(headline), color = if (myTurn || celebrate) EspressoPrimary else CardIvory,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp, lineHeight = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            SharedCardStack(cards - cards / 2, style = style)
        }
    }
    Surface(
        modifier = Modifier.widthIn(max = 348.dp).fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = CardBackBottom,
        border = BorderStroke(1.dp, if (celebrate) tc.brightGold else tc.border)
    ) {
        Row(
            Modifier.background(Brush.horizontalGradient(listOf(CardBackBottom, CardBackTop, CardBackBottom))),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TeamGoal(goal, state.bids[viewerId], state.bids[partner.id], Modifier.weight(1f))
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
            val label = when {
                together -> R.string.team_high_five_pair
                sent != null -> R.string.team_cheering
                received -> R.string.team_return_five
                else -> R.string.team_high_five
            }
            Column(
                Modifier.weight(1f).padding(horizontal = 6.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (received || together) tc.brightGold else CardIvory.copy(alpha = .11f))
                    .clickable(enabled = enabled && sent == null, role = Role.Button) { onHighFive(HIGH_FIVE) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(if (together) "✨🙌" else HIGH_FIVE, fontSize = 22.sp, lineHeight = 27.sp)
                Text(stringResource(label), color = if (received || together) EspressoPrimary else CardIvory,
                    fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun TeamGoal(goal: TeamProgress, mine: Int?, theirs: Int?, modifier: Modifier) {
    val target = goal.target
    val won = goal.won
    val gold = TrumpTheme.colors.brightGold
    val tint = when {
        target == null -> CardIvory
        won > target -> Color(0xFFFFA69A)
        won == target -> gold
        else -> CardIvory
    }
    val fill = if (target != null && won > target) tint else gold
    val progress by animateFloatAsState(
        targetValue = if (target == null) 0f else if (target == 0) 1f else (won.toFloat() / target).coerceAtMost(1f),
        animationSpec = tween(350), label = "teamTricks"
    )
    Column(modifier.padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(stringResource(if (target == null) R.string.team_bids else R.string.team_tricks),
            color = CardIvory, fontWeight = FontWeight.Bold, fontSize = 10.sp, lineHeight = 12.sp)
        Text(if (target == null) "${mine ?: "?"} + ${theirs ?: "?"}" else "$won / $target",
            color = tint, fontWeight = FontWeight.Black, fontSize = 17.sp, lineHeight = 20.sp, maxLines = 1)
        Canvas(Modifier.fillMaxWidth().height(5.dp)) {
            val a = Offset(size.height / 2, center.y)
            val b = Offset(size.width - size.height / 2, center.y)
            drawLine(Color.White.copy(alpha = .22f), a, b, size.height, StrokeCap.Round)
            if (progress > 0f) drawLine(fill, a, a + (b - a) * progress, size.height, StrokeCap.Round)
        }
        val hint = when {
            target == null -> stringResource(R.string.team_bid_order)
            won > target -> stringResource(R.string.team_over, won - target)
            won == target -> stringResource(R.string.team_exact)
            else -> stringResource(R.string.team_needed, target - won)
        }
        Text(hint, color = tint, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
