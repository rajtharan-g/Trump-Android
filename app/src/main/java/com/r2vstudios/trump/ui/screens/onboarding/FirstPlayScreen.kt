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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
                Text("Skip Tutorial", color = tc.textSecondary, fontWeight = FontWeight.Bold)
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
                color = tc.goldSoft,
                modifier = Modifier.size(if (isShortScreen) 64.dp else 84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "♠",
                        color = tc.gold,
                        fontSize = if (isShortScreen) 36.sp else 48.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
            Spacer(Modifier.height(if (isShortScreen) 12.dp else 18.dp))
            Text(
                text = "Learn the game in 2 minutes",
                color = tc.textPrimary,
                fontSize = if (isShortScreen) 23.sp else 26.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                lineHeight = if (isShortScreen) 28.sp else 31.sp
            )
            Spacer(Modifier.height(if (isShortScreen) 6.dp else 8.dp))
            Text(
                text = "Pick up the rules in 3 quick steps, then try a guided practice game with hints.",
                color = tc.textSecondary,
                fontSize = if (isShortScreen) 14.sp else 15.sp,
                textAlign = TextAlign.Center,
                lineHeight = if (isShortScreen) 20.sp else 22.sp
            )
            Spacer(Modifier.height(if (isShortScreen) 16.dp else 24.dp))
            FirstPlayStep(number = "1", title = "Learn the 3 core rules", detail = "Matching suits, using Spades trump, and picking a bid.")
            Spacer(Modifier.height(if (isShortScreen) 8.dp else 10.dp))
            FirstPlayStep(number = "2", title = "Play one guided game", detail = "Helpful live hints against friendly bots — no timer.")
            Spacer(Modifier.height(if (isShortScreen) 8.dp else 10.dp))
            FirstPlayStep(number = "3", title = "Unlock every mode", detail = "Play online, invite friends, or challenge harder bots anytime.")
            Spacer(Modifier.height(if (isShortScreen) 10.dp else 16.dp))
        }

        Spacer(Modifier.height(8.dp))
        TactileGameButton(
            text = if (completedLessons >= 3) "Play guided practice game" else "Learn the basics",
            onClick = if (completedLessons >= 3) onGuidedPractice else onLearnBasics,
            modifier = Modifier.fillMaxWidth(),
            height = if (isShortScreen) 50.dp else 54.dp
        )
        Spacer(Modifier.height(if (isShortScreen) 8.dp else 10.dp))
        TactileGameButton(
            text = if (completedLessons >= 3) "Review quick rules" else "Play a guided practice game",
            onClick = if (completedLessons >= 3) onLearnBasics else onGuidedPractice,
            tone = TactileButtonTone.SECONDARY,
            modifier = Modifier.fillMaxWidth(),
            height = if (isShortScreen) 48.dp else 52.dp
        )
        Spacer(Modifier.height(if (isShortScreen) 6.dp else 10.dp))
        Text(
            text = "You can do either in any order, or skip the tutorial.",
            color = tc.textSecondary,
            fontSize = 11.sp,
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
            Surface(shape = CircleShape, color = tc.goldSoft, modifier = Modifier.size(32.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(number, color = tc.gold, fontSize = 14.sp, fontWeight = FontWeight.Black)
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
