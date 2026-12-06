package com.rajtharangopal.trump.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajtharangopal.trump.ui.theme.BeigeWarm
import com.rajtharangopal.trump.ui.theme.BrassGold
import com.rajtharangopal.trump.ui.theme.BrassGoldSoft
import com.rajtharangopal.trump.ui.theme.CreamBorder
import com.rajtharangopal.trump.ui.theme.CreamElevated
import com.rajtharangopal.trump.ui.theme.CreamSurface
import com.rajtharangopal.trump.ui.theme.DangerCoral
import com.rajtharangopal.trump.ui.theme.EspressoBtnBottom
import com.rajtharangopal.trump.ui.theme.EspressoBtnText
import com.rajtharangopal.trump.ui.theme.EspressoBtnTop
import com.rajtharangopal.trump.ui.theme.EspressoPrimary
import com.rajtharangopal.trump.ui.theme.EspressoSecondary
import com.rajtharangopal.trump.ui.theme.ExactGreen
import kotlin.math.roundToInt

@Composable
fun BidPickerOverlay(
    playerName: String,
    maxBid: Int,
    existingBidsSummary: String,
    secondsRemaining: Int? = null,
    suggestedBid: Int? = null,
    onBidSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedBid by remember(playerName, maxBid, suggestedBid) {
        mutableIntStateOf((suggestedBid ?: 2).coerceIn(0, maxBid))
    }

    val payoutPreview = if (selectedBid == 0) {
        "Exact 0: +2 pts  •  Miss: -2× won"
    } else {
        "Exact $selectedBid: +${selectedBid * 2} pts  •  Miss: -1× diff"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(22.dp),
        color = CreamSurface.copy(alpha = 0.98f),
        border = BorderStroke(1.5.dp, CreamBorder),
        shadowElevation = 14.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Call Rounds ($playerName)",
                    color = EspressoPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (secondsRemaining != null) {
                    val urgent = secondsRemaining <= 5
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (urgent) DangerCoral.copy(alpha = 0.14f) else BrassGoldSoft,
                        border = BorderStroke(1.dp, if (urgent) DangerCoral else BrassGold)
                    ) {
                        Text(
                            text = if (suggestedBid != null) "${secondsRemaining}s • AI: $suggestedBid" else "${secondsRemaining}s",
                            color = if (urgent) DangerCoral else EspressoPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (secondsRemaining != null) {
                val progress = (secondsRemaining / 15f).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    color = if (secondsRemaining <= 5) DangerCoral else BrassGold,
                    trackColor = BeigeWarm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }

            if (existingBidsSummary.isNotBlank()) {
                Text(
                    text = existingBidsSummary,
                    color = EspressoSecondary,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }

            // Stepper (-  [Bid]  +)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                StepperButton(
                    icon = Icons.Filled.Remove,
                    enabled = selectedBid > 0,
                    onClick = { if (selectedBid > 0) selectedBid-- }
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = selectedBid.toString(),
                        color = EspressoPrimary,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (suggestedBid != null && selectedBid == suggestedBid) {
                        Text(
                            text = "AI Pick",
                            color = BrassGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                StepperButton(
                    icon = Icons.Filled.Add,
                    enabled = selectedBid < maxBid,
                    onClick = { if (selectedBid < maxBid) selectedBid++ }
                )
            }

            // Tactile 0-13 Sliding Bar
            Slider(
                value = selectedBid.toFloat(),
                onValueChange = { selectedBid = it.roundToInt().coerceIn(0, maxBid) },
                valueRange = 0f..maxBid.toFloat().coerceAtLeast(1f),
                steps = (maxBid - 1).coerceAtLeast(0),
                colors = SliderDefaults.colors(
                    thumbColor = EspressoBtnTop,
                    activeTrackColor = BrassGold,
                    inactiveTrackColor = BeigeWarm,
                    activeTickColor = EspressoBtnTop.copy(alpha = 0.45f),
                    inactiveTickColor = CreamBorder.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Live Payout Preview
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CreamElevated,
                border = BorderStroke(1.dp, CreamBorder.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = payoutPreview,
                    color = ExactGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            // Lock Bid Espresso CTA
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onBidSelected(selectedBid) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BrassGold),
                shadowElevation = 6.dp
            ) {
                Box(
                    modifier = Modifier
                        .background(Brush.verticalGradient(listOf(EspressoBtnTop, EspressoBtnBottom)))
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Lock Bid ($selectedBid)",
                        color = EspressoBtnText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (enabled) CreamElevated else BeigeWarm.copy(alpha = 0.5f),
        border = BorderStroke(1.2.dp, if (enabled) CreamBorder else CreamBorder.copy(alpha = 0.3f)),
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) EspressoPrimary else EspressoSecondary.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
