package com.r2vstudios.trump.ui.screens.rules

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import com.r2vstudios.trump.domain.model.TrickSchoolLesson
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.sound.SoundEffectsManager
import com.r2vstudios.trump.ui.theme.SuitRed
import com.r2vstudios.trump.ui.theme.TrumpTheme
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily

private data class Lesson(
    val type: TrickSchoolLesson,
    @field:StringRes val title: Int,
    @field:StringRes val rule: Int,
    @field:StringRes val prompt: Int,
    val choices: List<String>,
    val answer: Int,
    @field:StringRes val explanation: Int,
    val leadCard: Card? = null,
    @field:StringRes val leadLabel: Int? = null,
    val hand: List<Card> = emptyList()
)

private val lessons = listOf(
    Lesson(
        type = TrickSchoolLesson.FOLLOW_SUIT,
        title = R.string.trick_school_follow_suit_title,
        rule = R.string.trick_school_follow_suit_rule,
        prompt = R.string.trick_school_follow_suit_prompt,
        choices = listOf("K♥", "A♠"),
        answer = 0,
        explanation = R.string.trick_school_follow_suit_explanation,
        leadCard = Card(Suit.HEARTS, Rank.TEN),
        leadLabel = R.string.trick_school_follow_suit_leadlabel,
        hand = listOf(Card(Suit.HEARTS, Rank.KING), Card(Suit.SPADES, Rank.ACE))
    ),
    Lesson(
        type = TrickSchoolLesson.USE_TRUMP,
        title = R.string.trick_school_use_trump_title,
        rule = R.string.trick_school_use_trump_rule,
        prompt = R.string.trick_school_use_trump_prompt,
        choices = listOf("K♦", "2♠"),
        answer = 1,
        explanation = R.string.trick_school_use_trump_explanation,
        leadCard = Card(Suit.HEARTS, Rank.ACE),
        leadLabel = R.string.trick_school_use_trump_leadlabel,
        hand = listOf(Card(Suit.DIAMONDS, Rank.KING), Card(Suit.SPADES, Rank.TWO))
    ),
    Lesson(
        type = TrickSchoolLesson.MAKE_BID,
        title = R.string.trick_school_make_bid_title,
        rule = R.string.trick_school_make_bid_rule,
        prompt = R.string.trick_school_make_bid_prompt,
        choices = listOf("1", "2", "3", "4"),
        answer = 1,
        explanation = R.string.trick_school_make_bid_explanation,
        hand = listOf(
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.SPADES, Rank.KING),
            Card(Suit.HEARTS, Rank.ACE),
            Card(Suit.CLUBS, Rank.SEVEN),
            Card(Suit.DIAMONDS, Rank.FOUR)
        )
    ),
    Lesson(
        type = TrickSchoolLesson.TEAM_PLAY,
        title = R.string.trick_school_team_play_title,
        rule = R.string.trick_school_team_play_rule,
        prompt = R.string.trick_school_team_play_prompt,
        choices = listOf("K♥", "4♥"),
        answer = 1,
        explanation = R.string.trick_school_team_play_explanation,
        leadCard = Card(Suit.HEARTS, Rank.ACE),
        leadLabel = R.string.trick_school_team_play_leadlabel,
        hand = listOf(Card(Suit.HEARTS, Rank.KING), Card(Suit.HEARTS, Rank.FOUR))
    )
)

@Composable
fun TrickSchoolScreen(
    completedLessons: Set<String>,
    onCompleteLesson: (String) -> Unit,
    onBack: () -> Unit,
    applyNavigationBarPadding: Boolean = true,
    showBackButton: Boolean = true,
    vibrateEnabled: Boolean = true,
    soundEffectsManager: SoundEffectsManager? = null,
    onGoToPlay: () -> Unit = onBack
) {
    val tc = TrumpTheme.colors
    val haptics = LocalHapticFeedback.current
    val isShortScreen = LocalConfiguration.current.screenHeightDp < 680
    var index by remember {
        mutableIntStateOf(
            lessons.indexOfFirst { it.type.id !in completedLessons }.coerceAtLeast(0)
        )
    }
    var choice by remember(index) { mutableIntStateOf(-1) }
    var passed by remember(index) { mutableStateOf(false) }
    var checked by remember(index) { mutableStateOf(false) }
    val allLessonsComplete = TrickSchoolLesson.areAllCompleted(completedLessons)
    var showCompletionSummary by remember { mutableStateOf(allLessonsComplete) }
    var returningToSummary by remember { mutableStateOf(false) }
    LaunchedEffect(allLessonsComplete) {
        if (allLessonsComplete) showCompletionSummary = true
    }
    val lesson = lessons[index]
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarmEnd)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .then(if (applyNavigationBarPadding) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = if (isShortScreen) 16.dp else 20.dp, vertical = 4.dp)
                .height(44.dp)
        ) {
            if (showBackButton || returningToSummary) {
                Surface(
                    onClick = {
                        if (returningToSummary) {
                            showCompletionSummary = true
                            returningToSummary = false
                        } else onBack()
                    },
                    shape = RoundedCornerShape(50),
                    color = tc.ivoryControl,
                    border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                    modifier = Modifier.align(Alignment.CenterStart).size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.common_back),
                        tint = tc.navigationIcon,
                        modifier = Modifier.padding(7.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.trick_school_trick_school),
                color = tc.textPrimary,
                fontFamily = TrumpUiFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.6.sp,
                modifier = Modifier.align(Alignment.Center)
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = tc.softGoldTint,
                border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.35f)),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Text(
                    text = if (showCompletionSummary) stringResource(R.string.trick_school_complete) else "${index + 1} / ${lessons.size}",
                    color = tc.antiqueGoldLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 48.dp, bottom = 68.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isShortScreen) 16.dp else 20.dp, vertical = if (isShortScreen) 6.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showCompletionSummary) {
                Spacer(Modifier.height(18.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = tc.surface,
                    border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(shape = RoundedCornerShape(50), color = tc.softGoldTint, modifier = Modifier.size(54.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = tc.goldAccent, modifier = Modifier.size(30.dp))
                            }
                        }
                        Text(stringResource(R.string.trick_school_trick_school_complete), color = tc.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                        Text(stringResource(R.string.trick_school_all_3_lessons_completed), color = tc.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(stringResource(R.string.trick_school_30_xp_30_coins_earned), color = tc.antiqueGoldLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.trick_school_onyx_card_back_unlocked), color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.trick_school_replay_or_review), color = tc.antiqueGoldLabel, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp, modifier = Modifier.fillMaxWidth())
                val lessonNames = listOf(
                    R.string.trick_school_review_follow_suit,
                    R.string.trick_school_review_use_trump,
                    R.string.trick_school_review_make_a_bid,
                    R.string.trick_school_review_team_play
                )
                lessons.forEachIndexed { lessonIndex, _ ->
                    Surface(
                        onClick = {
                            index = lessonIndex
                            returningToSummary = true
                            showCompletionSummary = false
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = tc.surface,
                        border = BorderStroke(1.dp, tc.border.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("${lessonIndex + 1}.", color = tc.antiqueGoldLabel, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            Text(stringResource(lessonNames[lessonIndex]), color = tc.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.trick_school_completed), tint = tc.success, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(6.dp))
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when (active) {
                                0 -> Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = SuitRed,
                                    modifier = Modifier.size(22.dp)
                                )
                                1 -> Text("♠", color = tc.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Black)
                                2 -> Icon(Icons.Filled.Gavel, contentDescription = null, tint = tc.goldAccent, modifier = Modifier.size(20.dp))
                                else -> Icon(Icons.Filled.Groups, contentDescription = null, tint = tc.goldAccent, modifier = Modifier.size(22.dp))
                            }
                            Text(
                                text = stringResource(lessons[active].title),
                                color = tc.textPrimary,
                                fontSize = if (isShortScreen) 22.sp else 23.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = tc.surface,
                            border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.30f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(42.dp)
                                        .background(tc.goldAccent, RoundedCornerShape(999.dp))
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(stringResource(R.string.trick_school_learn_this), color = tc.antiqueGoldLabel, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp)
                                    Text(
                                        text = stringResource(lessons[active].rule),
                                        color = tc.textPrimary,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(lessons[active].prompt),
                            color = tc.textPrimary,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tc.surface,
                    border = BorderStroke(1.dp, tc.border.copy(alpha = 0.68f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(11.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (lesson.leadCard != null) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(lesson.leadLabel?.let { stringResource(it) }.orEmpty(), color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = SuitRed,
                                    modifier = Modifier.size(12.dp)
                                )
                                if (lesson.type == TrickSchoolLesson.USE_TRUMP) {
                                    Text("♠", color = tc.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tc.softGoldTint.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.24f))
                            ) {
                                Box(modifier = Modifier.padding(5.dp), contentAlignment = Alignment.Center) {
                                    PlayingCardView(
                                        card = lesson.leadCard,
                                        width = 48.dp,
                                        height = 64.dp,
                                        isPlayable = true,
                                        flatHeartSuit = true
                                    )
                                }
                            }
                            Text(
                                text = if (checked) stringResource(R.string.trick_school_your_hand) else stringResource(R.string.trick_school_your_hand_tap_a_card),
                                color = tc.antiqueGoldLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )
                            Spacer(Modifier.height(2.dp))
                        } else {
                            Text(
                                text = stringResource(R.string.trick_school_your_practice_hand),
                                color = tc.antiqueGoldLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy((-22).dp)) {
                                lesson.hand.forEach { card ->
                                    PlayingCardView(
                                        card = card,
                                        width = 46.dp,
                                        height = 68.dp,
                                        // Keep the practice hand crisp and opaque; these
                                        // cards are examples, not disabled game cards.
                                        isPlayable = true,
                                        flatHeartSuit = true,
                                        showCornerSuitPips = true,
                                        showCourtCardMedallion = false
                                    )
                                }
                            }
                        }

                        if (lesson.leadCard != null) {
                            val choiceCardHeight = if (isShortScreen) 82.dp else 94.dp
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                                            showCornerSuitPips = true,
                                            showCourtCardMedallion = false,
                                            playableBorderColor = tc.border.copy(alpha = 0.9f),
                                            emphasizeSelection = true,
                                            animateLift = false,
                                            bottomRightIndexInset = 10.dp,
                                            highlightColor = when {
                                                checked && option == lesson.answer -> Color(0xFF1E8E5A)
                                                checked && option == choice && !passed -> Color(0xFFC93B2B)
                                                else -> null
                                            },
                                            onClick = if (checked) null else ({
                                                choice = if (choice == option) -1 else option
                                                soundEffectsManager?.playCardSnap()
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
                                                    checked && passed -> Color(0xFF1E8E5A)
                                                    checked && option == choice -> Color(0xFFC93B2B)
                                                    option == choice -> tc.goldAccent
                                                    else -> tc.success
                                                },
                                                fontSize = 12.sp,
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
                                        correctAnswer -> tc.success.copy(alpha = 0.16f)
                                        selected && checked -> tc.danger.copy(alpha = 0.16f)
                                        selected -> tc.softGoldTint
                                        else -> tc.elevatedSurface
                                    }
                                    val targetChoiceBorder = when {
                                        correctAnswer -> tc.success
                                        selected && checked -> tc.danger
                                        selected -> tc.goldAccent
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
                                                soundEffectsManager?.playCardSnap()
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
                                                    tint = SuitRed,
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

                AnimatedVisibility(
                    visible = checked && choice >= 0,
                    enter = fadeIn(tween(180)) + expandVertically() + scaleIn(initialScale = 0.97f),
                    exit = fadeOut() + shrinkVertically(),
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    val explanation = when {
                        passed -> stringResource(lesson.explanation)
                        lesson.type == TrickSchoolLesson.FOLLOW_SUIT -> stringResource(R.string.trick_school_follow_suit_incorrect)
                        lesson.type == TrickSchoolLesson.USE_TRUMP -> stringResource(R.string.trick_school_use_trump_incorrect)
                        lesson.type == TrickSchoolLesson.TEAM_PLAY -> stringResource(R.string.trick_school_team_play_incorrect)
                        else -> stringResource(R.string.trick_school_make_bid_explanation)
                    }
                    LessonAnswerFeedback(
                        lesson = lesson,
                        choice = choice,
                        passed = passed,
                        explanation = explanation,
                        completedBefore = lesson.type.id in completedLessons
                    )
                }
            }
            }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = if (isShortScreen) 16.dp else 20.dp, vertical = 8.dp)
        ) {
            TactileGameButton(
                text = when {
                    showCompletionSummary -> stringResource(R.string.trick_school_back_to_play)
                    passed && index == lessons.lastIndex -> stringResource(R.string.trick_school_finish_trick_school)
                    passed -> stringResource(R.string.trick_school_next_lesson)
                    checked && !passed -> stringResource(R.string.trick_school_got_it_next, (index + 2).coerceAtMost(lessons.size), lessons.size)
                    choice >= 0 && lesson.leadCard != null -> stringResource(R.string.trick_school_check_selected_card)
                    choice >= 0 -> stringResource(R.string.trick_school_check_selected_bid)
                    lesson.leadCard == null -> stringResource(R.string.bid_picker_choose_your_bid)
                    else -> stringResource(R.string.trick_school_choose_a_card)
                },
                enabled = if (showCompletionSummary) allLessonsComplete else passed || choice >= 0,
                onClick = {
                    if (showCompletionSummary) {
                        onGoToPlay()
                    } else if (passed || checked) {
                        if (lesson.type.id !in completedLessons) soundEffectsManager?.playCoinReward()
                        onCompleteLesson(lesson.type.id)
                        if (index < lessons.lastIndex) index++
                        else if (returningToSummary || lessons.dropLast(1).all { it.type.id in completedLessons }) showCompletionSummary = true
                        else onBack()
                    } else if (choice >= 0) {
                        checked = true
                        passed = choice == lesson.answer
                        if (passed) soundEffectsManager?.playTrickWin()
                        else soundEffectsManager?.playIncorrectAnswer()
                        if (vibrateEnabled) {
                            haptics.performHapticFeedback(
                                if (passed) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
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
        color = if (passed) tc.success.copy(alpha = 0.10f) else tc.danger.copy(alpha = 0.10f),
        border = BorderStroke(
            1.dp,
            if (passed) tc.success.copy(alpha = 0.44f) else tc.danger.copy(alpha = 0.42f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = if (passed) stringResource(R.string.trick_school_correct) else stringResource(R.string.trick_school_not_quite),
                color = if (passed) tc.success else tc.danger,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp
            )
            if (lesson.leadCard == null && selectedChoice != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.trick_school_your_bid, selectedChoice),
                        color = if (passed) tc.success else tc.danger,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (!passed && correctChoice != null) {
                        Text(
                            text = stringResource(R.string.trick_school_try, correctChoice),
                            color = tc.success,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
            Text(
                text = buildSuitInlineText(explanation),
                inlineContent = suitInlineContent(),
                color = tc.textPrimary,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp,
                fontSize = 13.sp
            )
            if (passed) {
                Text(
                    text = if (completedBefore) stringResource(R.string.trick_school_lesson_complete_rewards_already_earned) else stringResource(R.string.trick_school_lesson_complete_10_xp_10_coins),
                    color = tc.antiqueGoldLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun buildSuitInlineText(value: String) = buildAnnotatedString {
    var cursor = 0
    while (cursor < value.length) {
        val suit = value.getOrNull(cursor)
        val id = when (suit) {
            '♥' -> "heart"
            '♠' -> "spade"
            else -> null
        }
        if (id == null) {
            append(value[cursor])
            cursor++
        } else {
            appendInlineContent(id, suit.toString())
            cursor++
        }
    }
}

@Composable
private fun suitInlineContent() = mapOf(
    "heart" to InlineTextContent(Placeholder(15.sp, 15.sp, PlaceholderVerticalAlign.Center)) {
        Icon(Icons.Filled.Favorite, contentDescription = null, tint = Color(0xFFB8292F), modifier = Modifier.fillMaxSize())
    },
    "spade" to InlineTextContent(Placeholder(15.sp, 15.sp, PlaceholderVerticalAlign.Center)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * .5f, h * .03f)
                cubicTo(w * .37f, h * .28f, w * .08f, h * .43f, w * .12f, h * .64f)
                cubicTo(w * .16f, h * .82f, w * .39f, h * .82f, w * .48f, h * .68f)
                cubicTo(w * .47f, h * .84f, w * .42f, h * .92f, w * .31f, h * .94f)
                lineTo(w * .69f, h * .94f)
                cubicTo(w * .58f, h * .92f, w * .53f, h * .84f, w * .52f, h * .68f)
                cubicTo(w * .61f, h * .82f, w * .84f, h * .82f, w * .88f, h * .64f)
                cubicTo(w * .92f, h * .43f, w * .63f, h * .28f, w * .5f, h * .03f)
                close()
            }
            drawPath(path, Color(0xFF231709))
        }
    }
)
