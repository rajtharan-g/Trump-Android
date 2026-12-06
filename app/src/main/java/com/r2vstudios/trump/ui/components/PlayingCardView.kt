package com.r2vstudios.trump.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldBright
import com.r2vstudios.trump.ui.theme.CardBackBottom
import com.r2vstudios.trump.ui.theme.CardBackTop
import com.r2vstudios.trump.ui.theme.CardBackTrim
import com.r2vstudios.trump.ui.theme.CardBorder
import com.r2vstudios.trump.ui.theme.CardIvory
import com.r2vstudios.trump.ui.theme.CardWhite
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.SuitBlack
import com.r2vstudios.trump.ui.theme.SuitRed

@Composable
fun PlayingCardView(
    card: Card,
    modifier: Modifier = Modifier,
    width: Dp = 64.dp,
    height: Dp = 94.dp,
    isPlayable: Boolean = true,
    isSelected: Boolean = false,
    isWinnerGlow: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val suitColor = if (card.suit.isRed) SuitRed else SuitBlack
    val isAceOfSpades = card == Card.ACE_OF_SPADES
    val isCourtCard = card.rank in setOf(Rank.JACK, Rank.QUEEN, Rank.KING)

    val liftOffset by animateDpAsState(
        targetValue = when {
            isSelected -> (-14).dp
            isPlayable && onClick != null -> (-6).dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "cardLift"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (isWinnerGlow) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cardWinnerScale"
    )

    val borderStroke = when {
        isWinnerGlow -> BorderStroke(2.5.dp, BrassGoldBright)
        isSelected -> BorderStroke(2.dp, BrassGold)
        isAceOfSpades -> BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.85f))
        else -> BorderStroke(1.2.dp, CardBorder)
    }

    Surface(
        modifier = modifier
            .scale(cardScale)
            .offset(y = liftOffset)
            .width(width)
            .height(height)
            .alpha(if (isPlayable) 1f else 0.45f)
            .clip(RoundedCornerShape(10.dp))
            .then(
                if (onClick != null && isPlayable) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        shadowElevation = if (isPlayable) 6.dp else 1.dp,
        border = borderStroke
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(CardWhite, CardIvory)))
        ) {
            // Subtle inner card hairline trim
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = 3.dp.toPx()
                val trimColor = when {
                    isAceOfSpades || isWinnerGlow -> BrassGold.copy(alpha = 0.42f)
                    isCourtCard -> suitColor.copy(alpha = 0.20f)
                    else -> CardBorder.copy(alpha = 0.28f)
                }
                drawRoundRect(
                    color = trimColor,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2, size.height - inset * 2),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }

            // Top-Left Corner (Rank + Suit)
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 5.dp, top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = card.rank.shortLabel,
                    color = suitColor,
                    fontSize = (width.value * 0.22f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = (width.value * 0.23f).sp
                )
                Text(
                    text = card.suit.symbol,
                    color = suitColor,
                    fontSize = (width.value * 0.19f).sp,
                    lineHeight = (width.value * 0.20f).sp
                )
            }

            // Center Art: Royal Court Medallion / Ace of Spades Crest / Classic Center Pip
            when {
                isAceOfSpades -> {
                    AceOfSpadesEmblem(
                        width = width,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                isCourtCard -> {
                    CourtCardMedallion(
                        rank = card.rank,
                        suit = card.suit,
                        suitColor = suitColor,
                        width = width,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier.align(Alignment.Center),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width * 0.44f)
                                .background(
                                    Brush.radialGradient(
                                        listOf(suitColor.copy(alpha = 0.08f), Color.Transparent)
                                    ),
                                    CircleShape
                                )
                        )
                        Text(
                            text = card.suit.symbol,
                            color = suitColor,
                            fontSize = (width.value * 0.40f).sp
                        )
                    }
                }
            }

            // Inverted 180-degree Bottom-Right Corner
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 5.dp, bottom = 4.dp)
                    .graphicsLayer { rotationZ = 180f },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = card.rank.shortLabel,
                    color = suitColor,
                    fontSize = (width.value * 0.20f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = (width.value * 0.21f).sp
                )
                Text(
                    text = card.suit.symbol,
                    color = suitColor,
                    fontSize = (width.value * 0.17f).sp,
                    lineHeight = (width.value * 0.18f).sp
                )
            }
        }
    }
}

@Composable
private fun AceOfSpadesEmblem(
    width: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(width * 0.56f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(listOf(BrassGoldBright.copy(alpha = 0.28f), Color.Transparent)),
                radius = w * 0.5f
            )
            // Crown
            val crown = Path().apply {
                moveTo(w * 0.30f, h * 0.24f)
                lineTo(w * 0.26f, h * 0.10f)
                lineTo(w * 0.41f, h * 0.18f)
                lineTo(w * 0.50f, h * 0.05f)
                lineTo(w * 0.59f, h * 0.18f)
                lineTo(w * 0.74f, h * 0.10f)
                lineTo(w * 0.70f, h * 0.24f)
                close()
            }
            drawPath(crown, color = BrassGold)
        }
        Text(
            text = "♠",
            color = SuitBlack,
            fontSize = (width.value * 0.44f).sp,
            modifier = Modifier.offset(y = width * 0.05f)
        )
    }
}

@Composable
private fun CourtCardMedallion(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    width: Dp,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = suitColor.copy(alpha = 0.06f),
        border = BorderStroke(0.9.dp, BrassGold.copy(alpha = 0.55f)),
        modifier = modifier.size(width = width * 0.52f, height = width * 0.66f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
            ) {
                val w = size.width
                val h = size.height
                // Royal Crown / Tiara silhouette at top of medallion
                val topCrown = Path().apply {
                    when (rank) {
                        Rank.KING -> {
                            moveTo(w * 0.22f, h * 0.26f)
                            lineTo(w * 0.20f, h * 0.10f)
                            lineTo(w * 0.38f, h * 0.19f)
                            lineTo(w * 0.50f, h * 0.06f)
                            lineTo(w * 0.62f, h * 0.19f)
                            lineTo(w * 0.80f, h * 0.10f)
                            lineTo(w * 0.78f, h * 0.26f)
                            close()
                        }
                        Rank.QUEEN -> {
                            moveTo(w * 0.25f, h * 0.26f)
                            lineTo(w * 0.30f, h * 0.11f)
                            lineTo(w * 0.50f, h * 0.06f)
                            lineTo(w * 0.70f, h * 0.11f)
                            lineTo(w * 0.75f, h * 0.26f)
                            close()
                        }
                        else -> {
                            moveTo(w * 0.50f, h * 0.07f)
                            lineTo(w * 0.72f, h * 0.18f)
                            lineTo(w * 0.50f, h * 0.27f)
                            lineTo(w * 0.28f, h * 0.18f)
                            close()
                        }
                    }
                }
                drawPath(topCrown, color = BrassGold)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.offset(y = width * 0.06f)
            ) {
                Text(
                    text = rank.shortLabel,
                    color = suitColor,
                    fontSize = (width.value * 0.22f).sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = (width.value * 0.22f).sp
                )
                Text(
                    text = suit.symbol,
                    color = suitColor,
                    fontSize = (width.value * 0.20f).sp,
                    lineHeight = (width.value * 0.20f).sp
                )
            }
        }
    }
}

@Composable
fun CardBackView(
    modifier: Modifier = Modifier,
    width: Dp = 36.dp,
    height: Dp = 52.dp
) {
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(CardBackTop, CardBackBottom)
                )
            )
            .border(1.4.dp, CardBackTrim, RoundedCornerShape(6.dp))
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                color = CardBackTrim.copy(alpha = 0.55f),
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                style = Stroke(width = 0.8.dp.toPx())
            )
            // Filigree lattice lines
            val step = (w / 4f).coerceAtLeast(5f)
            var x = -h
            while (x < w + h) {
                drawLine(
                    color = CardBackTrim.copy(alpha = 0.18f),
                    start = Offset(x, 0f),
                    end = Offset(x + h, h),
                    strokeWidth = 0.7.dp.toPx()
                )
                drawLine(
                    color = CardBackTrim.copy(alpha = 0.18f),
                    start = Offset(x + h, 0f),
                    end = Offset(x, h),
                    strokeWidth = 0.7.dp.toPx()
                )
                x += step
            }
        }
        Surface(
            shape = CircleShape,
            color = CardBackBottom.copy(alpha = 0.9f),
            border = BorderStroke(0.8.dp, CardBackTrim.copy(alpha = 0.85f)),
            modifier = Modifier.size(width * 0.42f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "♠",
                    color = CardBackTrim,
                    fontSize = (width.value * 0.25f).sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun OpponentCardStack(
    cardCount: Int,
    modifier: Modifier = Modifier
) {
    val visibleBacks = cardCount.coerceAtMost(5)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy((-20).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(visibleBacks) {
            CardBackView(width = 24.dp, height = 34.dp)
        }
        if (cardCount > 0) {
            Text(
                text = " $cardCount",
                color = EspressoPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 24.dp)
            )
        }
    }
}
