package com.r2vstudios.trump.ui.screens.rules

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import com.r2vstudios.trump.ui.theme.TrumpTheme

private data class Lesson(
    val title: String,
    val prompt: String,
    val choices: List<String>,
    val answer: Int,
    val explanation: String,
    val leadCard: Card? = null,
    val hand: List<Card> = emptyList()
)

private val lessons = listOf(
    Lesson("Follow suit", "A heart was led. Play a card from that suit.", listOf("K", "A"), 0, "You had a heart, so you must follow suit.", Card(Suit.HEARTS, Rank.TEN), listOf(Card(Suit.HEARTS, Rank.KING), Card(Suit.SPADES, Rank.ACE))),
    Lesson("Use trump", "You’re out of hearts. Play a trump to take the trick.", listOf("K", "2"), 1, "Spades are trump. Even a low trump beats an off-suit card.", Card(Suit.HEARTS, Rank.ACE), listOf(Card(Suit.DIAMONDS, Rank.KING), Card(Suit.SPADES, Rank.TWO))),
    Lesson("Make a bid", "This practice hand can likely take 2 tricks. Make your call.", listOf("0", "1", "2", "3"), 2, "A bid is your prediction. Try to match the tricks you win.", hand = listOf(Card(Suit.SPADES, Rank.ACE), Card(Suit.SPADES, Rank.KING), Card(Suit.HEARTS, Rank.ACE), Card(Suit.CLUBS, Rank.SEVEN), Card(Suit.DIAMONDS, Rank.FOUR)))
)

@Composable
fun TrickSchoolScreen(
    completedLessons: Set<String>,
    onCompleteLesson: (String) -> Unit,
    onBack: () -> Unit
) {
    val tc = TrumpTheme.colors
    val haptics = LocalHapticFeedback.current
    var index by remember { mutableIntStateOf(lessons.indexOfFirst { idForLesson(it.title) !in completedLessons }.coerceAtLeast(0)) }
    var choice by remember(index) { mutableIntStateOf(-1) }
    var passed by remember(index) { mutableStateOf(false) }
    var checked by remember(index) { mutableStateOf(false) }
    val lesson = lessons[index]
    Column(
        Modifier.fillMaxSize().background(tc.bgTop).padding(horizontal = 22.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tc.textPrimary) }
            Text("TRICK SCHOOL", color = tc.gold, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Spacer(Modifier.weight(1f))
            Text("${index + 1} / 3", color = tc.textSecondary, fontWeight = FontWeight.Bold)
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Spacer(Modifier.height(18.dp))
        AnimatedContent(index, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "lesson") { active ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Surface(shape = CircleShape, color = tc.goldSoft, modifier = Modifier.size(72.dp)) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Text(listOf("♣", "♠", "🎯")[active], color = tc.gold, fontSize = 34.sp, fontWeight = FontWeight.Black)
                    }
                }
                Text(lessons[active].title, color = tc.textPrimary, fontSize = 26.sp, fontWeight = FontWeight.Black)
                Text(lessons[active].prompt, color = tc.textSecondary, fontSize = 16.sp, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(20.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = tc.surface,
            border = BorderStroke(1.dp, tc.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                if (lesson.leadCard != null) {
                    Text("TRICK SO FAR", color = tc.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    PlayingCardView(card = lesson.leadCard, width = 48.dp, height = 70.dp, isPlayable = false)
                    Text("YOUR HAND · TAP A CARD", color = tc.gold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                } else {
                    Text("YOUR PRACTICE HAND", color = tc.gold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy((-22).dp)) {
                        lesson.hand.forEach { card ->
                            PlayingCardView(card = card, width = 46.dp, height = 68.dp, isPlayable = false)
                        }
                    }
                }
                if (lesson.leadCard != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        lesson.hand.forEachIndexed { option, card ->
                            PlayingCardView(
                                card = card,
                                width = 64.dp,
                                height = 94.dp,
                                isPlayable = choice < 0 || choice == option,
                                isSelected = choice == option,
                                isWinnerGlow = passed && option == lesson.answer,
                                onClick = {
                                    if (!checked) {
                                        choice = option
                                    }
                                }
                            )
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        lesson.choices.forEachIndexed { option, label ->
                            val selected = choice == option
                            Surface(
                                modifier = Modifier.width(54.dp).heightIn(min = 48.dp).clickable(enabled = !checked) {
                                    choice = option
                                },
                                shape = RoundedCornerShape(13.dp),
                                color = if (selected) tc.goldSoft else tc.surfaceElevated,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) tc.gold else tc.border)
                            ) {
                                Text(label, Modifier.fillMaxWidth().padding(vertical = 13.dp), color = tc.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
        if (checked && choice >= 0) {
            Spacer(Modifier.height(14.dp))
            val explanation = when {
                passed -> lesson.explanation
                lesson.title == "Follow suit" -> "You still have a heart, so the rules require you to play a heart. Save the spade for another trick."
                lesson.title == "Use trump" -> "You’re out of hearts, but diamonds aren’t trump. A spade beats cards from the other suits."
                else -> "This hand has two high spades and an ace of hearts, so 2 tricks is a reasonable prediction."
            }
            LessonAnswerFeedback(lesson = lesson, choice = choice, passed = passed, explanation = explanation, completedBefore = idForLesson(lesson.title) in completedLessons)
        }
        }
        Spacer(Modifier.height(10.dp))
        TactileGameButton(
            text = when {
                passed && index == lessons.lastIndex -> "Finish Trick School"
                passed -> "Next lesson"
                checked -> "Try another choice"
                choice >= 0 -> "Check my move"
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
                    haptics.performHapticFeedback(if (passed) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            height = 52.dp
        )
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
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (passed) tc.goldSoft.copy(alpha = 0.45f) else tc.surfaceElevated,
        border = BorderStroke(1.dp, if (passed) tc.gold.copy(alpha = 0.65f) else tc.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (passed) "That’s right!" else "Not quite—here’s why", color = if (passed) tc.gold else tc.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            if (lesson.leadCard != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PlayingCardView(card = lesson.leadCard, width = 42.dp, height = 62.dp, isPlayable = false)
                        Text("LEAD", color = tc.textSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("→", color = tc.gold, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PlayingCardView(card = lesson.hand[choice], width = 42.dp, height = 62.dp, isPlayable = false, isWinnerGlow = passed)
                        Text("YOU PLAYED", color = tc.textSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    if (!passed) {
                        Text("✓ ${lesson.choices[lesson.answer]}", color = tc.gold, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Your bid", color = tc.textSecondary, fontSize = 12.sp)
                    Text(lesson.choices[choice], color = tc.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("→", color = tc.gold, fontSize = 18.sp)
                    Text("Best estimate ${lesson.choices[lesson.answer]}", color = tc.gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text(explanation, color = tc.textPrimary, textAlign = TextAlign.Center, lineHeight = 20.sp, fontSize = 13.sp)
            if (passed) Text(if (completedBefore) "Lesson complete · XP already earned" else "Lesson complete · +10 XP", color = tc.gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun idForLesson(title: String) = when (title) {
    "Follow suit" -> "follow_suit"
    "Use trump" -> "use_trump"
    else -> "make_bid"
}
