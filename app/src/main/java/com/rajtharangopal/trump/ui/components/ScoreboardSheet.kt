package com.rajtharangopal.trump.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajtharangopal.trump.domain.model.RoundSummary
import com.rajtharangopal.trump.ui.theme.BrassGold
import com.rajtharangopal.trump.ui.theme.BrassGoldSoft
import com.rajtharangopal.trump.ui.theme.CreamBorder
import com.rajtharangopal.trump.ui.theme.CreamElevated
import com.rajtharangopal.trump.ui.theme.CreamSurface
import com.rajtharangopal.trump.ui.theme.DangerCoral
import com.rajtharangopal.trump.ui.theme.EspressoBtnBottom
import com.rajtharangopal.trump.ui.theme.EspressoBtnText
import com.rajtharangopal.trump.ui.theme.EspressoBtnTop
import com.rajtharangopal.trump.ui.theme.EspressoPrimary
import com.rajtharangopal.trump.ui.theme.EspressoSecondary
import com.rajtharangopal.trump.ui.theme.ExactGreen

@Composable
fun RoundSummaryOverlay(
    summary: RoundSummary,
    currentRound: Int,
    totalRounds: Int,
    isMatchOver: Boolean,
    localPlayerId: String = "p0",
    botPlayerIds: Set<String> = emptySet(),
    nextRoundSecondsRemaining: Int? = null,
    canAdvanceOnline: Boolean = true,
    onNextRound: () -> Unit,
    onPlayAgain: () -> Unit,
    onExitToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sortedResults = summary.results.sortedByDescending { it.totalScoreAfter }
    val winnerName = sortedResults.firstOrNull()?.playerName ?: ""

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(24.dp),
        color = CreamSurface,
        border = BorderStroke(1.5.dp, CreamBorder),
        shadowElevation = 18.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isMatchOver) "Match Complete" else "Round $currentRound / $totalRounds",
                color = EspressoPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            if (isMatchOver) {
                Text(
                    text = "🏆 $winnerName",
                    color = ExactGreen,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (nextRoundSecondsRemaining != null) {
                Text(
                    text = "Starting Round ${currentRound + 1} in ${nextRoundSecondsRemaining}s…",
                    color = BrassGold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CreamElevated,
                border = BorderStroke(1.dp, CreamBorder.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Player", color = EspressoSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.7f))
                        Text("Bid", color = EspressoSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
                        Text("Won", color = EspressoSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
                        Text("Round", color = EspressoSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                        Text("Total", color = EspressoSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = CreamBorder.copy(alpha = 0.35f))

                    sortedResults.forEachIndexed { index, row ->
                        val isMe = row.playerId == localPlayerId
                        val deltaText = if (row.roundDelta >= 0) "+${row.roundDelta}" else "${row.roundDelta}"
                        val deltaColor = if (row.isExactHit) ExactGreen else DangerCoral
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isMe) BrassGoldSoft else androidx.compose.ui.graphics.Color.Transparent,
                            border = if (isMe) BorderStroke(1.dp, BrassGold) else null,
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
                                        text = "${index + 1}. ${row.playerName}" + if (isMe) " (You)" else "",
                                        color = EspressoPrimary,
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
                                    color = EspressoSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.7f)
                                )
                                Text(
                                    text = row.tricksWon.toString(),
                                    color = EspressoPrimary,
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
                                    color = BrassGold,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                        }
                        if (index < sortedResults.lastIndex) {
                            HorizontalDivider(color = CreamBorder.copy(alpha = 0.2f))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onExitToMenu,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, CreamBorder)
                ) {
                    Text(
                        text = if (isMatchOver) "Home" else "Exit",
                        color = EspressoPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val ctaLabel = when {
                    !canAdvanceOnline -> if (nextRoundSecondsRemaining != null) "Starting in ${nextRoundSecondsRemaining}s…" else "Waiting for Host…"
                    isMatchOver -> "Play Again"
                    nextRoundSecondsRemaining != null -> "Start Round ${currentRound + 1} (${nextRoundSecondsRemaining}s)"
                    else -> "Start Round ${currentRound + 1}"
                }

                Surface(
                    modifier = Modifier
                        .weight(1.3f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = canAdvanceOnline) {
                            if (isMatchOver) onPlayAgain() else onNextRound()
                        },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BrassGold)
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        EspressoBtnTop.copy(alpha = if (canAdvanceOnline) 1f else 0.45f),
                                        EspressoBtnBottom.copy(alpha = if (canAdvanceOnline) 1f else 0.45f)
                                    )
                                )
                            )
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ctaLabel,
                            color = EspressoBtnText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
