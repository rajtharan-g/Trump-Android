package com.r2vstudios.trump.ui.screens.rules

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.theme.SuitRed
import com.r2vstudios.trump.ui.theme.TrumpTheme
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily

private data class Lesson(
    val title: String,
    val rule: String,
    val prompt: String,
    val choices: List<String>,
    val answer: Int,
    val explanation: String,
    val leadCard: Card? = null,
    val leadLabel: String = "",
    val hand: List<Card> = emptyList()
)

private val lessons = listOf(
    Lesson(
        title = "Follow suit",
        rule = "You must play the led suit if you have it.",
        prompt = "Which card must you play?",
        choices = listOf("K♥", "A♠"),
        answer = 0,
        explanation = "You have a Heart, so you must follow Hearts. Save A♠ for later.",
        leadCard = Card(Suit.HEARTS, Rank.TEN),
        leadLabel = "CARD LED · HEARTS",
        hand = listOf(Card(Suit.HEARTS, Rank.KING), Card(Suit.SPADES, Rank.ACE))
    ),
    Lesson(
        title = "Use trump",
        rule = "If you can’t follow suit, a Spade can beat cards in the suit that was led.",
        prompt = "Which card can take the trick?",
        choices = listOf("K♦", "2♠"),
        answer = 1,
        explanation = "You’re out of Hearts, so a Spade can trump the lead. Even 2♠ beats A♥.",
        leadCard = Card(Suit.HEARTS, Rank.ACE),
        leadLabel = "CARD LED · HEARTS · TRUMP IS",
        hand = listOf(Card(Suit.DIAMONDS, Rank.KING), Card(Suit.SPADES, Rank.TWO))
    ),
    Lesson(
        title = "Make a bid",
        rule = "A bid is your prediction of how many tricks you’ll win.",
        prompt = "Look at your hand. How many tricks do you expect to win?",
        choices = listOf("0", "1", "2", "3"),
        answer = 2,
        explanation = "A♠, K♠ and A♥ are strong cards. Two tricks is a sensible estimate.",
        hand = listOf(
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.SPADES, Rank.KING),
            Card(Suit.HEARTS, Rank.ACE),
            Card(Suit.CLUBS, Rank.SEVEN),
            Card(Suit.DIAMONDS, Rank.FOUR)
        )
    )
)

@Composable
fun TrickSchoolScreen(
    completedLessons: Set<String>,
    onCompleteLesson: (String) -> Unit,
    onBack: () -> Unit,
    applyNavigationBarPadding: Boolean = true,
    showBackButton: Boolean = true,
    vibrateEnabled: Boolean = true
) {
    val tc = TrumpTheme.colors
    val haptics = LocalHapticFeedback.current
    val isShortScreen = LocalConfiguration.current.screenHeightDp < 680
    var index by remember {
        mutableIntStateOf(
            lessons.indexOfFirst { idForLesson(it.title) !in completedLessons }.coerceAtLeast(0)
        )
    }
    var choice by remember(index) { mutableIntStateOf(-1) }
    var passed by remember(index) { mutableStateOf(false) }
    var checked by remember(index) { mutableStateOf(false) }
    val lesson = lessons[index]
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarm)))
    ) {
        // Body & Bottom CTA Container
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (applyNavigationBarPadding) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
                .padding(horizontal = if (isShortScreen) 18.dp else 22.dp, vertical = if (isShortScreen) 10.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .height(48.dp)
                ) {
                    if (showBackButton) {
                        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart).size(48.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = tc.textPrimary
                            )
                        }
                    }
                    Text(
                        text = "TRICK SCHOOL",
                        color = tc.textPrimary,
                        fontFamily = TrumpUiFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.6.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = tc.goldSoft,
                        border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.35f)),
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Text(
                            text = "${index + 1} / ${lessons.size}",
                            color = tc.gold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(if (isShortScreen) 2.dp else 8.dp))
                AnimatedContent(
                    targetState = index,
                    transitionSpec = {
                        (slideInHorizontally { it / 8 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 8 } + fadeOut())
                    },
                    label = "lesson"
                ) { active ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isShortScreen) 10.dp else 14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when (active) {
                                0 -> Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = Color(0xFF9F3132),
                                    modifier = Modifier.size(22.dp)
                                )
                                1 -> Text("♠", color = tc.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Black)
                                else -> Icon(Icons.Filled.Gavel, contentDescription = null, tint = tc.gold, modifier = Modifier.size(20.dp))
                            }
                            Text(
                                text = lessons[active].title,
                                color = tc.textPrimary,
                                fontSize = if (isShortScreen) 22.sp else 25.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = tc.goldSoft,
                            border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.36f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "LEARN THIS",
                                    color = tc.gold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = lessons[active].rule,
                                    color = tc.textPrimary,
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Text(
                            text = lessons[active].prompt,
                            color = tc.textPrimary,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(Modifier.height(if (isShortScreen) 12.dp else 18.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tc.surface,
                    border = BorderStroke(1.dp, tc.border.copy(alpha = 0.68f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (lesson.leadCard != null) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(lesson.leadLabel, color = tc.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = Color(0xFF9F3132),
                                    modifier = Modifier.size(12.dp)
                                )
                                if (lesson.title == "Use trump") {
                                    Text("♠", color = tc.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tc.goldSoft.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.24f))
                            ) {
                                Box(modifier = Modifier.padding(5.dp), contentAlignment = Alignment.Center) {
                                    PlayingCardView(
                                        card = lesson.leadCard,
                                        width = 48.dp,
                                        height = 70.dp,
                                        isPlayable = true,
                                        flatHeartSuit = true
                                    )
                                }
                            }
                            Text(
                                text = if (checked) "YOUR HAND" else "YOUR HAND · TAP A CARD",
                                color = tc.gold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )
                            Spacer(Modifier.height(14.dp))
                        } else {
                            Text(
                                text = "YOUR PRACTICE HAND",
                                color = tc.gold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy((-22).dp)) {
                                lesson.hand.forEach { card ->
                                    PlayingCardView(
                                        card = card,
                                        width = 46.dp,
                                        height = 68.dp,
                                        isPlayable = false,
                                        flatHeartSuit = true,
                                        showCornerSuitPips = card != Card.ACE_OF_SPADES,
                                        showCourtCardMedallion = card != Card(Suit.HEARTS, Rank.KING)
                                    )
                                }
                            }
                        }

                        if (lesson.leadCard != null) {
                            val choiceCardHeight = if (isShortScreen) 82.dp else 94.dp
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                lesson.hand.forEachIndexed { option, card ->
                                    Column(
                                        modifier = Modifier.height(choiceCardHeight + 18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        PlayingCardView(
                                            card = card,
                                            width = if (isShortScreen) 56.dp else 64.dp,
                                            height = choiceCardHeight,
                                            isPlayable = true,
                                            isSelected = choice == option,
                                            flatHeartSuit = true,
                                            showCornerSuitPips = card != Card.ACE_OF_SPADES,
                                            showCourtCardMedallion = card != Card(Suit.HEARTS, Rank.KING),
                                            playableBorderColor = tc.border.copy(alpha = 0.9f),
                                            emphasizeSelection = true,
                                            highlightColor = when {
                                                checked && option == lesson.answer -> tc.exactGreen
                                                checked && option == choice && !passed -> tc.dangerCoral
                                                else -> null
                                            },
                                            onClick = if (checked) null else ({
                                                choice = if (choice == option) -1 else option
                                                if (vibrateEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            })
                                        )
                                        val cardCaption = when {
                                            checked && option == choice && passed -> "CORRECT"
                                            checked && option == choice -> "YOUR PLAY"
                                            checked && option == lesson.answer -> "PLAY THIS"
                                            choice == option -> "SELECTED"
                                            else -> null
                                        }
                                        AnimatedVisibility(
                                            visible = cardCaption != null,
                                            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f)
                                        ) {
                                            Text(
                                                text = cardCaption.orEmpty(),
                                                color = when {
                                                    checked && passed -> tc.exactGreen
                                                    checked && option == choice -> tc.dangerCoral
                                                    option == choice -> tc.gold
                                                    else -> tc.exactGreen
                                                },
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.4.sp
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                lesson.choices.forEachIndexed { option, label ->
                                    val selected = choice == option
                                    val correctAnswer = checked && option == lesson.answer
                                    val targetChoiceColor = when {
                                        correctAnswer -> tc.exactGreen.copy(alpha = 0.16f)
                                        selected && checked -> tc.dangerCoral.copy(alpha = 0.16f)
                                        selected -> tc.goldSoft
                                        else -> tc.surfaceElevated
                                    }
                                    val targetChoiceBorder = when {
                                        correctAnswer -> tc.exactGreen
                                        selected && checked -> tc.dangerCoral
                                        selected -> tc.gold
                                        else -> tc.border
                                    }
                                    val selectedColor by animateColorAsState(
                                        targetValue = targetChoiceColor,
                                        animationSpec = tween(220),
                                        label = "bidChoiceColor$option"
                                    )
                                    val selectedBorderColor by animateColorAsState(
                                        targetValue = targetChoiceBorder,
                                        animationSpec = tween(220),
                                        label = "bidChoiceBorder$option"
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .width(54.dp)
                                            .heightIn(min = 48.dp)
                                            .clickable(enabled = !checked) {
                                                choice = if (choice == option) -1 else option
                                            },
                                        shape = RoundedCornerShape(13.dp),
                                        color = selectedColor,
                                        border = BorderStroke(
                                            if (selected || correctAnswer) 2.dp else 1.dp,
                                            selectedBorderColor
                                        )
                                    ) {
                                        if (label.endsWith("♥")) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(label.dropLast(1), color = tc.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                                Icon(
                                                    imageVector = Icons.Filled.Favorite,
                                                    contentDescription = null,
                                                    tint = Color(0xFF9F3132),
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = label,
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
                                                color = tc.textPrimary,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }

                    }
                }
            }

            AnimatedVisibility(
                visible = checked && choice >= 0,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val explanation = when {
                    passed -> lesson.explanation
                    lesson.title == "Follow suit" -> "You still have K♥. Follow Hearts when you can; save A♠ for later."
                    lesson.title == "Use trump" -> "You’re out of Hearts. A Spade is trump, so 2♠ can beat A♥."
                    else -> "A♠, K♠ and A♥ are strong cards. Two tricks is a sensible estimate."
                }
                LessonAnswerFeedback(
                    lesson = lesson,
                    choice = choice,
                    passed = passed,
                    explanation = explanation,
                    completedBefore = idForLesson(lesson.title) in completedLessons
                )
            }
            Spacer(Modifier.height(12.dp))
            TactileGameButton(
                text = when {
                    passed && index == lessons.lastIndex -> "Finish Trick School"
                    passed -> "Next lesson"
                    checked -> "Try another choice"
                    choice >= 0 && lesson.leadCard != null -> "Check selected card"
                    choice >= 0 -> "Check selected bid"
                    lesson.leadCard == null -> "Choose your bid"
                    else -> "Choose a card"
                },
                enabled = passed || choice >= 0,
                onClick = {
                    if (passed) {
                        onCompleteLesson(idForLesson(lesson.title))
                        if (index < lessons.lastIndex) index++ else onBack()
                    } else if (checked) {
                        checked = false
                        choice = -1
                    } else if (choice >= 0) {
                        checked = true
                        passed = choice == lesson.answer
                        if (vibrateEnabled) {
                            haptics.performHapticFeedback(
                                if (passed) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                height = 52.dp
            )
        }
    }
}

@Composable
private fun LessonAnswerFeedback(
    lesson: Lesson,
    choice: Int,
    passed: Boolean,
    explanation: String,
    completedBefore: Boolean
) {
    val tc = TrumpTheme.colors
    // AnimatedVisibility can keep its content composed briefly while exiting after
    // the user resets the answer, so never index choices with the transient state.
    val selectedChoice = lesson.choices.getOrNull(choice)
    val correctChoice = lesson.choices.getOrNull(lesson.answer)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (passed) tc.exactGreen.copy(alpha = 0.10f) else tc.dangerCoral.copy(alpha = 0.10f),
        border = BorderStroke(
            1.dp,
            if (passed) tc.exactGreen.copy(alpha = 0.44f) else tc.dangerCoral.copy(alpha = 0.42f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = if (passed) "Correct!" else "Not quite",
                color = if (passed) tc.exactGreen else tc.dangerCoral,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp
            )
            if (lesson.leadCard == null && selectedChoice != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Your bid: $selectedChoice",
                        color = if (passed) tc.exactGreen else tc.dangerCoral,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (!passed && correctChoice != null) {
                        Text(
                            text = "Try $correctChoice",
                            color = tc.exactGreen,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
            Text(
                text = explanation.withFlatSuitColors(tc.textPrimary),
                color = tc.textPrimary,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp,
                fontSize = 13.sp
            )
            if (passed) {
                Text(
                    text = if (completedBefore) "Lesson complete · rewards already earned" else "Lesson complete · +10 XP · +10 coins",
                    color = tc.gold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun String.withFlatSuitColors(blackSuitColor: Color) = buildAnnotatedString {
    append(this@withFlatSuitColors)
    listOf("♥", "♦", "♠", "♣").forEach { suit ->
        val color = if (suit == "♥" || suit == "♦") SuitRed else blackSuitColor
        var start = this@withFlatSuitColors.indexOf(suit)
        while (start >= 0) {
            addStyle(SpanStyle(color = color), start, start + suit.length)
            start = this@withFlatSuitColors.indexOf(suit, start + suit.length)
        }
    }
}

private fun idForLesson(title: String) = when (title) {
    "Follow suit" -> "follow_suit"
    "Use trump" -> "use_trump"
    else -> "make_bid"
}
