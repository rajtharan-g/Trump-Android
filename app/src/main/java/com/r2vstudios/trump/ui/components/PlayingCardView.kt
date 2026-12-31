package com.r2vstudios.trump.ui.components

import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.Role
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldBright
import com.r2vstudios.trump.ui.theme.CardBackBottom
import com.r2vstudios.trump.ui.theme.CardBackTop
import com.r2vstudios.trump.ui.theme.CardBorder
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.TrumpTheme
import com.r2vstudios.trump.ui.theme.SuitBlack
import com.r2vstudios.trump.ui.theme.SuitRed
import com.r2vstudios.trump.ui.theme.TrumpDisplayFontFamily
import com.r2vstudios.trump.ui.theme.trumpShadow

@Composable
fun PlayingCardView(
    card: Card,
    modifier: Modifier = Modifier,
    width: Dp = 64.dp,
    height: Dp = 94.dp,
    isPlayable: Boolean = true,
    isSelected: Boolean = false,
    isWinnerGlow: Boolean = false,
    highlightColor: Color? = null,
    playableBorderColor: Color = BrassGold,
    emphasizeSelection: Boolean = false,
    flatHeartSuit: Boolean = false,
    showCornerSuitPips: Boolean = true,
    showCourtCardMedallion: Boolean = true,
    cornerIndexInset: Dp = 4.dp,
    bottomRightIndexInset: Dp = 4.dp,
    cornerRadius: Dp = 10.dp,
    animateLift: Boolean = true,
    /** Read the card's name aloud even when it can't be played, for example while bidding. */
    announce: Boolean = false,
    /** Called when a card that breaks the rules is tapped. */
    onBlockedClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val (faceTop, faceBottom) = TrumpTheme.colors.cardFaceGradient
    val suitColor = when {
        card.suit == Suit.HEARTS && flatHeartSuit -> SuitRed
        card.suit.isRed -> SuitRed
        else -> SuitBlack
    }
    val isAceOfSpades = card == Card.ACE_OF_SPADES
    val isCourtCard = card.rank in setOf(Rank.JACK, Rank.QUEEN, Rank.KING)

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val glowTransition = if (isWinnerGlow) rememberInfiniteTransition(label = "cardWinGlow") else null
    val winPulse = if (glowTransition != null) {
        val animated by glowTransition.animateFloat(
            initialValue = 1.10f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 650),
                repeatMode = RepeatMode.Reverse
            ),
            label = "winPulse"
        )
        animated
    } else {
        1f
    }
    val winShimmerX = if (glowTransition != null) {
        val shimmer by glowTransition.animateFloat(
            initialValue = -0.4f,
            targetValue = 1.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "winShimmer"
        )
        shimmer
    } else {
        -1f
    }

    val liftOffset by animateDpAsState(
        targetValue = if (!animateLift) 0.dp else when {
            isSelected -> if (emphasizeSelection) (-14).dp else (-26).dp
            pressed && isPlayable && onClick != null -> (-2).dp
            isPlayable && onClick != null && !emphasizeSelection -> (-8).dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "cardLift"
    )
    val cardScale by animateFloatAsState(
        targetValue = when {
            pressed && isPlayable && onClick != null -> 0.94f
            isWinnerGlow -> winPulse
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cardWinnerScale"
    )
    val selectionScale by animateFloatAsState(
        targetValue = if (isSelected) 1.025f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "cardSelectionScale"
    )
    val selectionBorderColor by animateColorAsState(
        targetValue = if (isSelected) BrassGoldBright else BrassGold,
        animationSpec = tween(durationMillis = 180),
        label = "cardSelectionBorder"
    )
    val dimAlpha by animateFloatAsState(
        targetValue = if (isPlayable) 0f else 0.42f,
        animationSpec = tween(durationMillis = 200),
        label = "cardDim"
    )
    val animatedHighlightColor by animateColorAsState(
        targetValue = highlightColor ?: Color.Transparent,
        animationSpec = tween(durationMillis = 240),
        label = "cardAnswerHighlight"
    )

    val borderStroke = when {
        highlightColor != null -> BorderStroke(if (isSelected) 3.dp else 2.5.dp, animatedHighlightColor)
        isWinnerGlow -> BorderStroke(2.5.dp, BrassGoldBright)
        isSelected -> BorderStroke(3.dp, selectionBorderColor)
        onClick != null && isPlayable -> BorderStroke(if (emphasizeSelection) 1.2.dp else 2.dp, playableBorderColor)
        else -> BorderStroke(1.2.dp, CardBorder)
    }

    Surface(
        modifier = modifier
            .scale(cardScale * selectionScale)
            .offset(y = liftOffset)
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .then(
                if (announce || onClick != null || onBlockedClick != null) {
                    val rankName = stringResource(when (card.rank) {
                        Rank.TWO -> R.string.card_two
                        Rank.THREE -> R.string.card_three
                        Rank.FOUR -> R.string.card_four
                        Rank.FIVE -> R.string.card_five
                        Rank.SIX -> R.string.card_six
                        Rank.SEVEN -> R.string.card_seven
                        Rank.EIGHT -> R.string.card_eight
                        Rank.NINE -> R.string.card_nine
                        Rank.TEN -> R.string.card_ten
                        Rank.JACK -> R.string.card_jack
                        Rank.QUEEN -> R.string.card_queen
                        Rank.KING -> R.string.card_king
                        Rank.ACE -> R.string.card_ace
                    })
                    val suitName = stringResource(when (card.suit) {
                        Suit.SPADES -> R.string.card_spades
                        Suit.HEARTS -> R.string.card_hearts
                        Suit.CLUBS -> R.string.card_clubs
                        Suit.DIAMONDS -> R.string.card_diamonds
                    })
                    val cardDescription = stringResource(R.string.card_accessibility_description, rankName, suitName)
                    val blockedState = stringResource(R.string.card_not_playable)
                    val tapAction = if (isPlayable) onClick else onBlockedClick
                    Modifier
                        .semantics(mergeDescendants = true) {
                            contentDescription = cardDescription
                            if (!isPlayable) stateDescription = blockedState
                            if (isSelected) selected = true
                        }
                        .then(
                            if (tapAction == null) Modifier else Modifier.clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Button,
                                onClick = tapAction
                            )
                        )
                } else {
                    Modifier
                }
            )
            .trumpShadow(
                elevation = when {
                    emphasizeSelection && isSelected -> 9.dp
                    emphasizeSelection && onClick != null && isPlayable -> 2.dp
                    isPlayable -> 6.dp
                    else -> 1.5.dp
                },
                shape = RoundedCornerShape(cornerRadius)
            ),
        shape = RoundedCornerShape(cornerRadius),
        color = faceTop,
        border = borderStroke
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(faceTop, faceBottom)))
        ) {
            // Subtle inner card hairline trim + winner shimmer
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
                if (isWinnerGlow) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                BrassGoldBright.copy(alpha = 0.28f),
                                Color.Transparent
                            ),
                            start = Offset(size.width * (winShimmerX - 0.35f), 0f),
                            end = Offset(size.width * winShimmerX, size.height)
                        )
                    )
                }
            }

            // Top-Left Corner (Rank + Suit)
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = cornerIndexInset, top = cornerIndexInset),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = card.rank.shortLabel,
                    color = suitColor,
                    fontFamily = TrumpDisplayFontFamily,
                    fontSize = (width.value * 0.24f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = (width.value * 0.25f).sp
                )
                if (showCornerSuitPips) {
                    CardSuitGlyph(card.suit, suitColor, width * (if (isAceOfSpades) 0.15f else 0.20f), flatHeartSuit)
                }
            }

            // Center Art: Royal Court Medallion / Ace of Spades Crest / Classic Center Pip
            when {
                isAceOfSpades -> {
                    AceOfSpadesEmblem(
                        width = width,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                isCourtCard && showCourtCardMedallion -> {
                    CourtCardMedallion(
                        rank = card.rank,
                        suit = card.suit,
                        suitColor = suitColor,
                        width = width,
                        flatHeartSuit = flatHeartSuit,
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
                        CardSuitGlyph(card.suit, suitColor, width * 0.40f, flatHeartSuit)
                    }
                }
            }

            // Inverted 180-degree Bottom-Right Corner
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = bottomRightIndexInset, bottom = cornerIndexInset)
                    .graphicsLayer { rotationZ = 180f },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = card.rank.shortLabel,
                    color = suitColor,
                    fontFamily = TrumpDisplayFontFamily,
                    fontSize = (width.value * 0.24f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = (width.value * 0.25f).sp
                )
                if (showCornerSuitPips) {
                    CardSuitGlyph(card.suit, suitColor, width * (if (isAceOfSpades) 0.15f else 0.20f), flatHeartSuit)
                }
            }

            // Darken blocked cards but keep them solid, so overlapping cards stay readable.
            if (dimAlpha > 0f) {
                Box(Modifier.fillMaxSize().background(EspressoPrimary.copy(alpha = dimAlpha)))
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
        modifier = modifier.size(width * 0.48f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width * 0.44f)
                .background(
                    Brush.radialGradient(listOf(BrassGoldBright.copy(alpha = 0.14f), Color.Transparent)),
                    CircleShape
                )
        )
        CardSuitGlyph(Suit.SPADES, Color(0xFF382718), width * 0.30f, flatHeartSuit = false)
    }
}

@Composable
private fun CourtCardMedallion(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    width: Dp,
    flatHeartSuit: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = suitColor.copy(alpha = 0.05f),
        border = BorderStroke(0.8.dp, CardBorder.copy(alpha = 0.65f)),
        modifier = modifier.size(width = width * 0.52f, height = width * 0.64f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = rank.shortLabel,
                    color = suitColor,
                    fontFamily = TrumpDisplayFontFamily,
                    fontSize = (width.value * 0.25f).sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = (width.value * 0.25f).sp
                )
                CardSuitGlyph(suit, suitColor, width * 0.21f, flatHeartSuit)
            }
        }
        }
}

@Composable
private fun CardSuitGlyph(
    suit: Suit,
    color: Color,
    size: Dp,
    flatHeartSuit: Boolean
) {
    if (suit == Suit.HEARTS && flatHeartSuit) {
        Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(size)
        )
    } else {
        Text(
            text = suit.symbol,
            color = color,
            fontSize = size.value.sp,
            lineHeight = size.value.sp
        )
    }
}

@Composable
fun CardBackView(
    modifier: Modifier = Modifier,
    width: Dp = 36.dp,
    height: Dp = 52.dp,
    style: String = "CLASSIC"
) {
    val styleColors = when (style) {
        "RUBY" -> Triple(Color(0xFF9F3132), Color(0xFF541B23), Color(0xFFF3BA44))
        "EMERALD" -> Triple(Color(0xFF356B50), Color(0xFF183D32), Color(0xFFF3BA44))
        "GOLD" -> Triple(Color(0xFFD0A84C), Color(0xFF8E6226), Color(0xFFF3BA44))
        "ONYX" -> Triple(Color(0xFF48413B), Color(0xFF201D1A), Color(0xFFF3BA44))
        "CRIMSON" -> Triple(Color(0xFF9D2637), Color(0xFF501422), Color(0xFFF3BA44))
        "SAPPHIRE" -> Triple(Color(0xFF244B83), Color(0xFF142747), Color(0xFFF3BA44))
        "IMPERIAL" -> Triple(Color(0xFF264A82), Color(0xFF7B1F35), Color(0xFFF3BA44))
        "COPPER_SPADE" -> Triple(Color(0xFF8E4B30), Color(0xFF4E251D), Color(0xFFE7AB76))
        "IVORY_CLUB" -> Triple(Color(0xFFFFEBC5), Color(0xFFD8BC8A), Color(0xFF633C26))
        "JADE_LATTICE" -> Triple(Color(0xFF207A72), Color(0xFF114640), Color(0xFFBAE6D1))
        "AMETHYST_CROWN" -> Triple(Color(0xFF75478A), Color(0xFF43234F), Color(0xFFF0CDEB))
        "INDIGO_NOCTURNE" -> Triple(Color(0xFF434785), Color(0xFF20274D), Color(0xFFB9C9F5))
        "PLATINUM_ACE" -> Triple(Color(0xFF566777), Color(0xFF253541), Color(0xFFDDE9F0))
        else -> Triple(CardBackTop, CardBackBottom, Color(0xFFF3BA44))
    }
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(styleColors.first, styleColors.second)
                )
            )
            .border(1.4.dp, styleColors.third, RoundedCornerShape(6.dp))
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                color = styleColors.third.copy(alpha = 0.55f),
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
                    color = styleColors.third.copy(alpha = 0.18f),
                    start = Offset(x, 0f),
                    end = Offset(x + h, h),
                    strokeWidth = 0.7.dp.toPx()
                )
                drawLine(
                    color = styleColors.third.copy(alpha = 0.18f),
                    start = Offset(x + h, 0f),
                    end = Offset(x, h),
                    strokeWidth = 0.7.dp.toPx()
                )
                x += step
            }
            val cornerInset = minOf(w, h) * 0.13f
            val diamondRadius = 2.2.dp.toPx()
            val corners = listOf(
                Offset(cornerInset, cornerInset),
                Offset(w - cornerInset, cornerInset),
                Offset(cornerInset, h - cornerInset),
                Offset(w - cornerInset, h - cornerInset)
            )
            corners.forEach { center ->
                val diamond = androidx.compose.ui.graphics.Path().apply {
                    moveTo(center.x, center.y - diamondRadius)
                    lineTo(center.x + diamondRadius, center.y)
                    lineTo(center.x, center.y + diamondRadius)
                    lineTo(center.x - diamondRadius, center.y)
                    close()
                }
                drawPath(diamond, Color(0xFFF3BA44).copy(alpha = 0.95f), style = Stroke(width = 0.9.dp.toPx()))
            }
        }
        Text(
            text = "♠",
            color = Color(0xFFF3BA44),
            fontSize = (width.value * 0.33f).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SharedCardStack(
    cardCount: Int,
    modifier: Modifier = Modifier,
    style: String = "CLASSIC"
) {
    Row(
        modifier = modifier
            .height(34.dp)
            .animateContentSize(animationSpec = tween(180), alignment = Alignment.Center),
        horizontalArrangement = Arrangement.spacedBy((-15).dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(cardCount) {
            CardBackView(width = 24.dp, height = 34.dp, style = style)
        }
    }
}
