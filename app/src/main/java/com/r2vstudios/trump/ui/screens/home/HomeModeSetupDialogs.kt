package com.r2vstudios.trump.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.domain.model.BotDifficulty
import com.r2vstudios.trump.ui.components.RoyalGameDialog
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.theme.TrumpTheme

@Composable
internal fun RoundsPickerRow(
    selectedRounds: Int,
    onSelect: (Int) -> Unit,
    showDescriptions: Boolean = false
) {
    val tc = TrumpTheme.colors
    if (showDescriptions) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(3 to "Quick", 5 to "Standard").forEach { (rounds, label) ->
                val selected = selectedRounds == rounds
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) tc.goldSoft else tc.surfaceElevated,
                    border = BorderStroke(1.4.dp, if (selected) tc.gold else tc.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(rounds) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$label · $rounds rounds",
                            color = if (selected) tc.textPrimary else tc.textSecondary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (selected) {
                            Text("✓", color = tc.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
        return
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tc.surfaceElevated,
        border = BorderStroke(1.dp, tc.border.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(3, 5).forEach { count ->
                val selected = selectedRounds == count
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) tc.ctaTop else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, tc.gold) else null,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelect(count) }
                ) {
                    Text(
                        text = "$count Rounds",
                        color = if (selected) tc.ctaText else tc.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun PlayOnlineSetupDialog(
    selectedRounds: Int,
    onlinePlayersCount: Int,
    isNetworkOnline: Boolean,
    onSelectRounds: (Int) -> Unit,
    onPlay: () -> Unit,
    onPracticeOffline: () -> Unit,
    onDismiss: () -> Unit
) {
    val tc = TrumpTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tc.surface,
        contentColor = tc.textPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Play Online", color = tc.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                text = if (onlinePlayersCount > 1) {
                    "$onlinePlayersCount online now · Bots fill open seats"
                } else {
                    "4-player table · Bots fill open seats"
                },
                color = tc.textSecondary,
                fontSize = 13.sp
            )
            Text("Match length", color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            RoundsPickerRow(selectedRounds = selectedRounds, onSelect = onSelectRounds, showDescriptions = true)
            TactileGameButton(
                text = "Find Table",
                tone = TactileButtonTone.PRIMARY,
                height = 50.dp,
                enabled = isNetworkOnline,
                onClick = onPlay,
                modifier = Modifier.fillMaxWidth()
            )
            if (!isNetworkOnline) {
                TactileGameButton(
                    text = "Practice offline",
                    tone = TactileButtonTone.SECONDARY,
                    height = 48.dp,
                    onClick = onPracticeOffline,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
internal fun FriendsSetupDialog(
    selectedRounds: Int,
    onSelectRounds: (Int) -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tc = TrumpTheme.colors
    var createTabSelected by remember { mutableStateOf(true) }
    var codeInput by remember { mutableStateOf("") }

    RoyalGameDialog(
        title = "Play with Friends",
        subtitle = "Private Card Table",
        onDismiss = onDismiss
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = tc.surfaceElevated,
            border = BorderStroke(1.dp, tc.border.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(true to "Create", false to "Join").forEach { (isCreate, label) ->
                    val selected = createTabSelected == isCreate
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (selected) tc.ctaTop else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, tc.gold) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { createTabSelected = isCreate }
                    ) {
                        Text(
                            text = label,
                            color = if (selected) tc.ctaText else tc.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (createTabSelected) {
            Text("Select Rounds", color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            RoundsPickerRow(selectedRounds = selectedRounds, onSelect = onSelectRounds)
        } else {
            OutlinedTextField(
                value = codeInput,
                onValueChange = { raw ->
                    codeInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(8)
                },
                label = { Text("Enter Table Code") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tc.gold,
                    unfocusedBorderColor = tc.border,
                    focusedLabelColor = tc.gold,
                    unfocusedLabelColor = tc.textSecondary,
                    unfocusedTextColor = tc.textPrimary,
                    focusedTextColor = tc.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TactileGameButton(
                text = "Cancel",
                tone = TactileButtonTone.SECONDARY,
                height = 46.dp,
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            )
            TactileGameButton(
                text = if (createTabSelected) "Create Room" else "Join Table",
                enabled = createTabSelected || codeInput.length >= 4,
                tone = TactileButtonTone.PRIMARY,
                height = 46.dp,
                onClick = { if (createTabSelected) onCreateRoom() else onJoinRoom(codeInput) },
                modifier = Modifier.weight(1.4f)
            )
        }
    }
}

@Composable
internal fun SoloSetupDialog(
    selectedRounds: Int,
    selectedDifficulty: BotDifficulty,
    onSelectRounds: (Int) -> Unit,
    onSelectDifficulty: (BotDifficulty) -> Unit,
    onStart: () -> Unit,
    onDismiss: () -> Unit
) {
    val tc = TrumpTheme.colors
    RoyalGameDialog(
        title = "Vs Computer",
        subtitle = "Offline Instant Table",
        onDismiss = onDismiss
    ) {
        Text("Match Length", color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        RoundsPickerRow(selectedRounds = selectedRounds, onSelect = onSelectRounds)

        Text("Bot Difficulty", color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BotDifficulty.entries.forEach { diff ->
                val selected = selectedDifficulty == diff
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) tc.ctaTop else tc.surfaceElevated,
                    border = BorderStroke(1.dp, if (selected) tc.gold else tc.border.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectDifficulty(diff) }
                ) {
                    Text(
                        text = diff.name.lowercase().replaceFirstChar { it.uppercase() },
                        color = if (selected) tc.ctaText else tc.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TactileGameButton(
                text = "Cancel",
                tone = TactileButtonTone.SECONDARY,
                height = 46.dp,
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            )
            TactileGameButton(
                text = "Start Match",
                tone = TactileButtonTone.PRIMARY,
                height = 46.dp,
                onClick = onStart,
                modifier = Modifier.weight(1.4f)
            )
        }
    }
}
