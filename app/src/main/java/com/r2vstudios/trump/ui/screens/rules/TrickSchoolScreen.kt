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
    val retryHint: String,
    val leadCard: Card? = null,
    val hand: List<Card> = emptyList()
)

private val lessons = listOf(
    Lesson("Follow suit", "A heart was led. Play a card from that suit.", listOf("K", "A"), 0, "You had a heart, so you must follow suit.", "You have a heart in your hand. Follow the lead suit.", Card(Suit.HEARTS, Rank.TEN), listOf(Card(Suit.HEARTS, Rank.KING), Card(Suit.SPADES, Rank.ACE))),
    Lesson("Use trump", "You’re out of hearts. Play a trump to take the trick.", listOf("K", "2"), 1, "Spades are trump. Even a low trump beats an off-suit card.", "No hearts left? A spade is trump and can beat the other suits.", Card(Suit.HEARTS, Rank.ACE), listOf(Card(Suit.DIAMONDS, Rank.KING), Card(Suit.SPADES, Rank.TWO))),
    Lesson("Make a bid", "This practice hand can likely take 2 tricks. Make your call.", listOf("0", "1", "2", "3"), 2, "A bid is your prediction. Try to match the tricks you win.", "Count the strongest cards, then choose your best prediction.", hand = listOf(Card(Suit.SPADES, Rank.ACE), Card(Suit.SPADES, Rank.KING), Card(Suit.HEARTS, Rank.ACE), Card(Suit.CLUBS, Rank.SEVEN), Card(Suit.DIAMONDS, Rank.FOUR)))
)

@Composable
fun TrickSchoolScreen(
    completedLessons: Set<String>,
    onCompleteLesson: (String) -> Boolean,
    onBack: () -> Unit
) {
    val tc = TrumpTheme.colors
    val haptics = LocalHapticFeedback.current
    var index by remember { mutableIntStateOf(lessons.indexOfFirst { idForLesson(it.title) !in completedLessons }.coerceAtLeast(0)) }
    var choice by remember(index) { mutableIntStateOf(-1) }
    var passed by remember(index) { mutableStateOf(false) }
    var retryHint by remember(index) { mutableStateOf<String?>(null) }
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
        Spacer(Modifier.height(30.dp))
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
                                isPlayable = !passed,
                                isSelected = choice == option,
                                isWinnerGlow = passed && option == lesson.answer,
                                onClick = {
                                    if (!passed) {
                                        choice = option
                                        if (option == lesson.answer) {
                                            passed = true
                                            retryHint = null
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        } else {
                                            retryHint = lesson.retryHint
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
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
                                modifier = Modifier.width(54.dp).clickable(enabled = !passed) {
                                    choice = option
                                    if (option == lesson.answer) {
                                        passed = true
                                        retryHint = null
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    } else {
                                        retryHint = lesson.retryHint
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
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
        retryHint?.let { Text(it, Modifier.padding(top = 12.dp), color = tc.dangerCoral, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
        if (passed) {
            Spacer(Modifier.height(14.dp))
            Text(
                "${lesson.explanation}\n\n${if (idForLesson(lesson.title) in completedLessons) "Lesson complete · XP already earned" else "Lesson complete · +10 XP"}",
                color = tc.textPrimary, textAlign = TextAlign.Center, lineHeight = 22.sp
            )
        }
        Spacer(Modifier.weight(1f))
        TactileGameButton(
            text = if (passed && index == lessons.lastIndex) "Finish Trick School" else if (passed) "Next lesson" else if (lesson.leadCard == null) "Choose your bid" else "Play selected card",
            enabled = passed,
            onClick = {
                if (passed) {
                    onCompleteLesson(idForLesson(lesson.title))
                    if (index < lessons.lastIndex) index++ else onBack()
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun idForLesson(title: String) = when (title) {
    "Follow suit" -> "follow_suit"
    "Use trump" -> "use_trump"
    else -> "make_bid"
}
