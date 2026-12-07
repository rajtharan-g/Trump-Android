package com.r2vstudios.trump.ui.screens.onboarding

import androidx.compose.foundation.background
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    Column(
        modifier = Modifier.fillMaxSize().background(tc.bgTop).padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onSkipToHome, modifier = Modifier.height(48.dp)) {
                Text("Skip to Home", color = tc.textSecondary, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.weight(0.6f))
        Surface(shape = CircleShape, color = tc.goldSoft, modifier = Modifier.size(84.dp)) {
            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                Text("♠", color = tc.gold, fontSize = 48.sp, fontWeight = FontWeight.Black)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Your first hand, step by step", color = tc.textPrimary, fontSize = 26.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, lineHeight = 31.sp)
        Spacer(Modifier.height(8.dp))
        Text("Learn the basics, then try a guided practice round. No pressure and no timer.", color = tc.textSecondary, fontSize = 15.sp, textAlign = TextAlign.Center, lineHeight = 22.sp)
        Spacer(Modifier.height(24.dp))
        FirstPlayStep(number = "1", title = "Learn the moves", detail = "Try follow suit, trump, and bidding in Trick School.")
        Spacer(Modifier.height(10.dp))
        FirstPlayStep(number = "2", title = "Play one guided round", detail = "Get helpful hints while you play against friendly bots.")
        Spacer(Modifier.height(10.dp))
        FirstPlayStep(number = "3", title = "Then choose your game", detail = "Practice more, play with friends, or find an online table.")
        Spacer(Modifier.weight(1f))
        TactileGameButton(
            text = if (completedLessons >= 3) "Play your guided practice round" else "Learn the basics",
            onClick = if (completedLessons >= 3) onGuidedPractice else onLearnBasics,
            modifier = Modifier.fillMaxWidth(),
            height = 54.dp
        )
        Spacer(Modifier.height(10.dp))
        TactileGameButton(
            text = if (completedLessons >= 3) "Review Trick School" else "Play a guided practice round",
            onClick = if (completedLessons >= 3) onLearnBasics else onGuidedPractice,
            tone = TactileButtonTone.SECONDARY,
            modifier = Modifier.fillMaxWidth(),
            height = 52.dp
        )
        Spacer(Modifier.height(10.dp))
        Text("You can do either in any order, or skip straight to Home.", color = tc.textSecondary, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun FirstPlayStep(number: String, title: String, detail: String) {
    val tc = TrumpTheme.colors
    Surface(shape = RoundedCornerShape(15.dp), color = tc.surface, border = androidx.compose.foundation.BorderStroke(1.dp, tc.border), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = tc.goldSoft, modifier = Modifier.size(32.dp)) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Text(number, color = tc.gold, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.width(11.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = tc.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                Text(detail, color = tc.textSecondary, fontSize = 11.5.sp, lineHeight = 15.sp)
            }
        }
    }
}
