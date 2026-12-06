package com.r2vstudios.trump.ui.screens.rules

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.ui.components.RoyalSpadeCrest
import com.r2vstudios.trump.ui.theme.BeigeLight
import com.r2vstudios.trump.ui.theme.BeigeWarm
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.CreamBorder
import com.r2vstudios.trump.ui.theme.CreamSurface
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.EspressoSecondary

@Composable
fun RulesScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BeigeLight, BeigeWarm)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = EspressoPrimary
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "How to Play",
                    color = EspressoPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            RoyalSpadeCrest(size = 38.dp)
        }

        RuleCard(
            title = "Deck & Rounds",
            body = "52 cards (A > K > Q > J > 10…2) • 4 players • 13 cards each • 3 or 5 rounds."
        )
        RuleCard(
            title = "Calling (One by One)",
            body = "♠A holder starts Round 1, then rotates clockwise each round. Call 0–13 hands in 15s (or AI pick auto-selects)."
        )
        RuleCard(
            title = "♠ Spades Trump",
            body = "Follow the led suit if you can. If void, play any card — ♠ Spades beats all other suits."
        )
        RuleCard(
            title = "Scoring",
            body = "• Exact (1+): +2 × Bid\n• Miss (1+): -1 × Difference\n• Bid 0 Exact: +2 pts\n• Bid 0 Miss: -2 × Won"
        )
    }
}

@Composable
private fun RuleCard(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CreamSurface,
        border = BorderStroke(1.2.dp, CreamBorder),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                color = BrassGold,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = body,
                color = EspressoSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }
    }
}
