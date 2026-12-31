package com.r2vstudios.trump.ui.screens.onboarding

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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.theme.TrumpTheme

@Composable
fun FirstPlayScreen(
    completedLessons: Int,
    onLearnBasics: () -> Unit,
    onGuidedPractice: () -> Unit,
    onSkipToHome: () -> Unit
) {
    val tc = TrumpTheme.colors
    val isShortScreen = LocalConfiguration.current.screenHeightDp < 680

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tc.bgTop)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp, vertical = if (isShortScreen) 10.dp else 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onSkipToHome, modifier = Modifier.height(48.dp)) {
                Text(stringResource(R.string.first_play_skip_tutorial), color = tc.textSecondary, fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.height(if (isShortScreen) 4.dp else 10.dp))
            Surface(
                shape = CircleShape,
                color = tc.softGoldTint,
                modifier = Modifier.size(if (isShortScreen) 64.dp else 84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "♠",
                        color = tc.antiqueGoldLabel,
                        fontSize = if (isShortScreen) 36.sp else 48.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
            Spacer(Modifier.height(if (isShortScreen) 12.dp else 18.dp))
            Text(
                text = stringResource(R.string.first_play_learn_the_game_in_2_minutes),
                color = tc.textPrimary,
                fontSize = if (isShortScreen) 23.sp else 26.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                lineHeight = if (isShortScreen) 28.sp else 31.sp
            )
            Spacer(Modifier.height(if (isShortScreen) 6.dp else 8.dp))
            Text(
                text = stringResource(R.string.first_play_pick_up_the_rules_in_3_quick),
                color = tc.textSecondary,
                fontSize = if (isShortScreen) 14.sp else 15.sp,
                textAlign = TextAlign.Center,
                lineHeight = if (isShortScreen) 20.sp else 22.sp
            )
            Spacer(Modifier.height(if (isShortScreen) 16.dp else 24.dp))
            FirstPlayStep(number = "1", title = stringResource(R.string.first_play_learn_the_3_core_rules), detail = stringResource(R.string.first_play_matching_suits_using_spades_trump_and_picking))
            Spacer(Modifier.height(if (isShortScreen) 8.dp else 10.dp))
            FirstPlayStep(number = "2", title = stringResource(R.string.first_play_play_one_guided_game), detail = stringResource(R.string.first_play_helpful_live_hints_against_friendly_bots_no))
            Spacer(Modifier.height(if (isShortScreen) 8.dp else 10.dp))
            FirstPlayStep(number = "3", title = stringResource(R.string.first_play_unlock_every_mode), detail = stringResource(R.string.first_play_play_online_invite_friends_or_challenge_harder))
            Spacer(Modifier.height(if (isShortScreen) 10.dp else 16.dp))
        }

        Spacer(Modifier.height(8.dp))
        TactileGameButton(
            text = if (completedLessons >= 4) stringResource(R.string.first_play_play_guided_practice_game) else stringResource(R.string.first_play_learn_the_basics),
            onClick = if (completedLessons >= 4) onGuidedPractice else onLearnBasics,
            modifier = Modifier.fillMaxWidth(),
            height = if (isShortScreen) 50.dp else 54.dp
        )
        Spacer(Modifier.height(if (isShortScreen) 8.dp else 10.dp))
        TactileGameButton(
            text = if (completedLessons >= 4) stringResource(R.string.first_play_review_quick_rules) else stringResource(R.string.first_play_play_a_guided_practice_game),
            onClick = if (completedLessons >= 4) onLearnBasics else onGuidedPractice,
            tone = TactileButtonTone.SECONDARY,
            modifier = Modifier.fillMaxWidth(),
            height = if (isShortScreen) 48.dp else 52.dp
        )
        Spacer(Modifier.height(if (isShortScreen) 6.dp else 10.dp))
        Text(
            text = stringResource(R.string.first_play_you_can_do_either_in_any_order),
            color = tc.textSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FirstPlayStep(number: String, title: String, detail: String) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(15.dp),
        color = tc.surface,
        border = BorderStroke(1.dp, tc.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = tc.softGoldTint, modifier = Modifier.size(32.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(number, color = tc.antiqueGoldLabel, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, color = tc.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(detail, color = tc.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
    }
}
