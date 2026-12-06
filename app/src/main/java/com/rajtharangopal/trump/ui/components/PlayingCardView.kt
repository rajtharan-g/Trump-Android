package com.rajtharangopal.trump.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajtharangopal.trump.domain.model.Card
import com.rajtharangopal.trump.ui.theme.BrassGold
import com.rajtharangopal.trump.ui.theme.BrassGoldBright
import com.rajtharangopal.trump.ui.theme.CardBackBottom
import com.rajtharangopal.trump.ui.theme.CardBackTop
import com.rajtharangopal.trump.ui.theme.CardBackTrim
import com.rajtharangopal.trump.ui.theme.CardBorder
import com.rajtharangopal.trump.ui.theme.CardIvory
import com.rajtharangopal.trump.ui.theme.CardWhite
import com.rajtharangopal.trump.ui.theme.EspressoPrimary
import com.rajtharangopal.trump.ui.theme.SuitBlack
import com.rajtharangopal.trump.ui.theme.SuitRed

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
                .padding(horizontal = 5.dp, vertical = 4.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = card.rank.shortLabel,
                    color = suitColor,
                    fontSize = (width.value * 0.24f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = (width.value * 0.25f).sp
                )
                Text(
                    text = card.suit.symbol,
                    color = suitColor,
                    fontSize = (width.value * 0.21f).sp,
                    lineHeight = (width.value * 0.22f).sp
                )
            }

            Text(
                text = card.suit.symbol,
                color = suitColor,
                fontSize = (width.value * 0.44f).sp,
                modifier = Modifier.align(Alignment.Center)
            )

            Row(
                modifier = Modifier.align(Alignment.BottomEnd),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = card.rank.shortLabel,
                    color = suitColor.copy(alpha = 0.72f),
                    fontSize = (width.value * 0.17f).sp,
                    fontWeight = FontWeight.Bold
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
            .border(1.5.dp, CardBackTrim, RoundedCornerShape(6.dp))
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(0.8.dp, CardBackTrim.copy(alpha = 0.55f), RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "♠",
                color = CardBackTrim,
                fontSize = (width.value * 0.36f).sp,
                fontWeight = FontWeight.Bold
            )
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
