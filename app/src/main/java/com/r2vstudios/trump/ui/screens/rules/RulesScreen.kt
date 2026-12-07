package com.r2vstudios.trump.ui.screens.rules

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.ui.components.RoyalSpadeCrest
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily
import com.r2vstudios.trump.ui.theme.TrumpTheme

@Composable
fun RulesScreen(
    onBack: () -> Unit,
    onPlayPracticeMatch: (() -> Unit)? = null
) {
    val tc = TrumpTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarm)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = tc.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "How to Play",
                        color = tc.textPrimary,
                        fontFamily = TrumpUiFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Visual quick-start guide",
                        color = tc.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            RoyalSpadeCrest(size = 38.dp)
        }

        // 1. Deck & Card Strength
        VisualRuleSection(
            stepNumber = "1",
            icon = Icons.Filled.Style,
            title = "Deck & Card Strength",
            subtitle = "52 cards dealt across 4 players (13 cards each) over 3 or 5 rounds."
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy((-8).dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sampleCards = listOf(
                    Card(Suit.SPADES, Rank.ACE) to -6f,
                    Card(Suit.HEARTS, Rank.KING) to -3f,
                    Card(Suit.DIAMONDS, Rank.QUEEN) to 0f,
                    Card(Suit.CLUBS, Rank.JACK) to 3f,
                    Card(Suit.SPADES, Rank.TEN) to 6f
                )
                sampleCards.forEachIndexed { idx, (card, tilt) ->
                    PlayingCardView(
                        card = card,
                        width = 46.dp,
                        height = 66.dp,
                        isWinnerGlow = idx == 0,
                        modifier = Modifier.graphicsLayer { rotationZ = tilt }
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tc.surfaceElevated,
                border = BorderStroke(1.dp, tc.border.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Highest → Lowest:  A > K > Q > J > 10 > 9 … 2",
                    color = tc.textPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
                )
            }
        }

        // 2. Calling Hands (One by One)
        VisualRuleSection(
            stepNumber = "2",
            icon = Icons.Filled.Gavel,
            title = "Calling Your Bid (0–13)",
            subtitle = "Holder of ♠A starts Round 1, then starter rotates clockwise each round."
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CallTurnChip(label = "♠A First", sub = "Seat 1", highlighted = true)
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = tc.gold,
                    modifier = Modifier.size(14.dp)
                )
                CallTurnChip(label = "Bid 3", sub = "Seat 2", highlighted = false)
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = tc.gold,
                    modifier = Modifier.size(14.dp)
                )
                CallTurnChip(label = "Calling", sub = "15s Turn", highlighted = true)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = null,
                    tint = tc.gold,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Predict how many tricks you'll win. If time hits 0, the suggested bid auto-selects.",
                    color = tc.textSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            }
        }

        // 3. Spades Trump & Trick Win Visual Example
        VisualRuleSection(
            stepNumber = "3",
            icon = Icons.Filled.EmojiEvents,
            title = "♠ Spades Are Always Trump",
            subtitle = "You must follow the led suit if you hold it. If void, any ♠ Spade cuts and wins!"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                ExampleTrickSlot(
                    card = Card(Suit.HEARTS, Rank.KING),
                    caption = "Led ♥",
                    highlightColor = tc.textSecondary,
                    isWinner = false
                )
                ExampleTrickSlot(
                    card = Card(Suit.HEARTS, Rank.ACE),
                    caption = "Follow ♥",
                    highlightColor = tc.textSecondary,
                    isWinner = false
                )
                ExampleTrickSlot(
                    card = Card(Suit.DIAMONDS, Rank.FIVE),
                    caption = "Void ♦",
                    highlightColor = tc.textSecondary,
                    isWinner = false
                )
                ExampleTrickSlot(
                    card = Card(Suit.SPADES, Rank.TWO),
                    caption = "TRUMP WINS",
                    highlightColor = tc.exactGreen,
                    isWinner = true
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tc.exactGreen.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, tc.exactGreen.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Even ♠2 beats ♥A when ♥ is led and the Spade player has no Hearts!",
                    color = tc.textPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }

        // 4. Visual Scoring Matrix
        VisualRuleSection(
            stepNumber = "4",
            icon = Icons.Filled.EmojiEvents,
            title = "Round Scoring",
            subtitle = "Hit your exact call for double points — missing costs points."
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScoreFormulaTile(
                        title = "Exact Call (1+)",
                        formula = "+2 × Bid",
                        example = "Call 4, Win 4 = +8",
                        accent = tc.exactGreen,
                        modifier = Modifier.weight(1f)
                    )
                    ScoreFormulaTile(
                        title = "Zero Call Exact",
                        formula = "+2 pts",
                        example = "Call 0, Win 0 = +2",
                        accent = tc.gold,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScoreFormulaTile(
                        title = "Missed Call (1+)",
                        formula = "-1 × Diff",
                        example = "Call 4, Win 2 = -2",
                        accent = tc.dangerCoral,
                        modifier = Modifier.weight(1f)
                    )
                    ScoreFormulaTile(
                        title = "Zero Call Miss",
                        formula = "-2 × Won",
                        example = "Call 0, Win 2 = -4",
                        accent = tc.dangerCoral,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (onPlayPracticeMatch != null) {
            Spacer(modifier = Modifier.height(4.dp))
            TactileGameButton(
                text = "Play Practice Match",
                tone = TactileButtonTone.PRIMARY,
                height = 50.dp,
                onClick = { onPlayPracticeMatch() },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun VisualRuleSection(
    stepNumber: String,
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = tc.surface,
        border = BorderStroke(1.2.dp, tc.border.copy(alpha = 0.8f)),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = tc.goldSoft,
                    border = BorderStroke(1.dp, tc.gold),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stepNumber,
                            color = tc.gold,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tc.gold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = title,
                            color = tc.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = subtitle,
                        color = tc.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun CallTurnChip(
    label: String,
    sub: String,
    highlighted: Boolean
) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) tc.goldSoft else tc.surfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) tc.gold else tc.border.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                color = if (highlighted) tc.gold else tc.textPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = sub,
                color = tc.textSecondary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ExampleTrickSlot(
    card: Card,
    caption: String,
    highlightColor: Color,
    isWinner: Boolean
) {
    val tc = TrumpTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        PlayingCardView(
            card = card,
            width = 48.dp,
            height = 70.dp,
            isWinnerGlow = isWinner
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isWinner) highlightColor else tc.surfaceElevated,
            border = BorderStroke(1.dp, highlightColor.copy(alpha = if (isWinner) 1f else 0.4f))
        ) {
            Text(
                text = caption,
                color = if (isWinner) Color.White else tc.textSecondary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun ScoreFormulaTile(
    title: String,
    formula: String,
    example: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tc.surfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = tc.textSecondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = formula,
                color = accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = example,
                color = tc.textPrimary,
                fontSize = 10.sp
            )
        }
    }
}
