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
import androidx.compose.material.icons.filled.Groups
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.ui.components.RoyalSpadeCrest
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.theme.TrumpTheme
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily

@Composable
fun RulesScreen(
    onBack: () -> Unit,
    onPlayPracticeMatch: (() -> Unit)? = null
) {
    val tc = TrumpTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarmEnd)))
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
                        contentDescription = stringResource(R.string.common_back),
                        tint = tc.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = stringResource(R.string.home_how_to_play),
                        color = tc.textPrimary,
                        fontFamily = TrumpUiFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = stringResource(R.string.rules_visual_quick_start_guide),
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
            title = stringResource(R.string.rules_deck_card_strength),
            subtitle = stringResource(R.string.rules_52_cards_dealt_across_4_players)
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
                color = tc.elevatedSurface,
                border = BorderStroke(1.dp, tc.border.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.rules_highest_lowest_a_k_q_j_10),
                    color = tc.textPrimary,
                    fontSize = 12.sp,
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
            title = stringResource(R.string.rules_calling_your_bid_0_13),
            subtitle = stringResource(R.string.rules_holder_of_a_starts_round_1)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CallTurnChip(label = stringResource(R.string.rules_a_first), sub = stringResource(R.string.rules_seat_1), highlighted = true)
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = tc.goldAccent,
                    modifier = Modifier.size(14.dp)
                )
                CallTurnChip(label = stringResource(R.string.rules_bid_3), sub = stringResource(R.string.rules_seat_2), highlighted = false)
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = tc.goldAccent,
                    modifier = Modifier.size(14.dp)
                )
                CallTurnChip(label = stringResource(R.string.rules_calling), sub = stringResource(R.string.rules_15s_online), highlighted = true)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = null,
                    tint = tc.goldAccent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.rules_predict_how_many_tricks_you_ll_win),
                    color = tc.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }

        // 3. Spades Trump & Trick Win Visual Example
        VisualRuleSection(
            stepNumber = "3",
            icon = Icons.Filled.EmojiEvents,
            title = stringResource(R.string.rules_spades_are_always_trump),
            subtitle = stringResource(R.string.rules_you_must_follow_the_led_suit)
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
                    caption = stringResource(R.string.rules_led),
                    highlightColor = tc.textSecondary,
                    isWinner = false
                )
                ExampleTrickSlot(
                    card = Card(Suit.HEARTS, Rank.ACE),
                    caption = stringResource(R.string.rules_follow),
                    highlightColor = tc.textSecondary,
                    isWinner = false
                )
                ExampleTrickSlot(
                    card = Card(Suit.DIAMONDS, Rank.FIVE),
                    caption = stringResource(R.string.rules_void),
                    highlightColor = tc.textSecondary,
                    isWinner = false
                )
                ExampleTrickSlot(
                    card = Card(Suit.SPADES, Rank.TWO),
                    caption = stringResource(R.string.rules_trump_wins),
                    highlightColor = tc.success,
                    isWinner = true
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tc.success.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, tc.success.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.rules_even_2_beats_a_when_is_led),
                    color = tc.textPrimary,
                    fontSize = 12.sp,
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
            title = stringResource(R.string.rules_round_scoring),
            subtitle = stringResource(R.string.rules_hit_your_exact_call_for_double)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScoreFormulaTile(
                        title = stringResource(R.string.rules_exact_call_1),
                        formula = "+2 × Bid",
                        example = "Call 4, Win 4 = +8",
                        accent = tc.success,
                        modifier = Modifier.weight(1f)
                    )
                    ScoreFormulaTile(
                        title = stringResource(R.string.rules_zero_call_exact),
                        formula = "+2 pts",
                        example = "Call 0, Win 0 = +2",
                        accent = tc.goldAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScoreFormulaTile(
                        title = stringResource(R.string.rules_missed_call_1),
                        formula = "-1 × Diff",
                        example = "Call 4, Win 2 = -2",
                        accent = tc.danger,
                        modifier = Modifier.weight(1f)
                    )
                    ScoreFormulaTile(
                        title = stringResource(R.string.rules_zero_call_miss),
                        formula = "-2 × Won",
                        example = "Call 0, Win 2 = -4",
                        accent = tc.danger,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. Team Mode (Partners)
        VisualRuleSection(
            stepNumber = "5",
            icon = Icons.Filled.Groups,
            title = stringResource(R.string.rules_team_mode_partners),
            subtitle = stringResource(R.string.rules_opposite_seats_team_up_your_bids)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScoreFormulaTile(
                    title = stringResource(R.string.rules_team_bid_tricks),
                    formula = "You + Partner",
                    example = "Call 3 + 2 = 5 target",
                    accent = tc.goldAccent,
                    modifier = Modifier.weight(1f)
                )
                ScoreFormulaTile(
                    title = stringResource(R.string.rules_team_scoring),
                    formula = "+2× Hit / −1× Miss",
                    example = "Hit 5 = +10 · Off 1 = −1",
                    accent = tc.success,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (onPlayPracticeMatch != null) {
            Spacer(modifier = Modifier.height(4.dp))
            TactileGameButton(
                text = stringResource(R.string.rules_play_practice_match),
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
                    color = tc.softGoldTint,
                    border = BorderStroke(1.dp, tc.goldAccent),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stepNumber,
                            color = tc.antiqueGoldLabel,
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
                            tint = tc.goldAccent,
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
        color = if (highlighted) tc.softGoldTint else tc.elevatedSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) tc.goldAccent else tc.border.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                color = if (highlighted) tc.antiqueGoldLabel else tc.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = sub,
                color = tc.textSecondary,
                fontSize = 12.sp,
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
            color = if (isWinner) highlightColor else tc.elevatedSurface,
            border = BorderStroke(1.dp, highlightColor.copy(alpha = if (isWinner) 1f else 0.4f))
        ) {
            Text(
                text = caption,
                color = if (isWinner) Color.White else tc.textSecondary,
                fontSize = 12.sp,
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
        color = tc.elevatedSurface,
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
                fontSize = 12.sp,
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
                fontSize = 12.sp
            )
        }
    }
}
