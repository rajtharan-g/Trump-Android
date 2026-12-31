package com.r2vstudios.trump.ui.screens.home

import androidx.compose.ui.semantics.Role
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.graphics.vector.ImageVector
import com.r2vstudios.trump.domain.model.QuickMode
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import com.r2vstudios.trump.ui.components.PlayModePicker
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.domain.model.extractRoomInviteCode
import com.r2vstudios.trump.domain.model.BotDifficulty
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.theme.TrumpTheme

@Composable
internal fun RoundsPickerRow(
    selectedRounds: Int,
    onSelect: (Int) -> Unit
) {
    val tc = TrumpTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(3 to "Quick", 5 to "Standard").forEach { (rounds, label) ->
            val selected = selectedRounds == rounds
            val modeIcon = if (rounds == 3) Icons.Rounded.Bolt else Icons.Rounded.EmojiEvents
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) tc.parchmentAccent else tc.elevatedSurface,
                border = BorderStroke(1.5.dp, if (selected) tc.medallionGold else tc.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(rounds) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) tc.goldAccent.copy(alpha = 0.2f) else tc.parchmentPanel,
                        border = BorderStroke(1.dp, if (selected) tc.goldAccent.copy(alpha = 0.55f) else tc.border.copy(alpha = 0.5f)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = modeIcon,
                                contentDescription = null,
                                tint = if (selected) tc.goldAccent else tc.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = stringResource(R.string.home_mode_setup_dialogs_rounds, label, rounds),
                            color = if (selected) tc.textPrimary else tc.textSecondary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (rounds == 3) stringResource(R.string.home_mode_setup_dialogs_fast_match_4_mins) else stringResource(R.string.home_mode_setup_dialogs_full_club_session_8_mins),
                            color = tc.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Box(
                        modifier = Modifier.size(22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Surface(
                                modifier = Modifier.size(22.dp),
                                shape = RoundedCornerShape(50),
                                color = tc.actionSurface
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.home_mode_setup_dialogs_selected), tint = tc.onActionSurface, modifier = Modifier.size(15.dp))
                                }
                            }
                        } else {
                            Surface(
                                modifier = Modifier.size(22.dp),
                                shape = RoundedCornerShape(50),
                                color = Color.Transparent,
                                border = BorderStroke(1.5.dp, tc.subtleBorder)
                            ) {}
                        }
                    }
                }
            }
        }
    }
}

/** Shared bottom sheet for the three ways to start a match. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun MatchSetupSheet(
    eyebrow: String,
    title: String,
    icon: ImageVector,
    onDismiss: () -> Unit,
    headerExtra: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val tc = TrumpTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tc.surface,
        contentColor = tc.textPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = null,
        contentWindowInsets = { WindowInsets.navigationBars }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = tc.modalHeaderBg,
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tc.modalControl,
                        border = BorderStroke(1.dp, tc.modalControlBorder),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = tc.modalEyebrow, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(eyebrow, color = tc.modalEyebrow, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                        Text(title, color = tc.modalTitle, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    headerExtra()
                    Surface(
                        modifier = Modifier.minimumInteractiveComponentSize().size(36.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onDismiss),
                        shape = RoundedCornerShape(50),
                        color = tc.modalControl,
                        border = BorderStroke(1.dp, tc.modalControlBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.common_close), tint = tc.modalTitle, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun PlayOnlineSetupDialog(
    selectedRounds: Int,
    onlinePlayersCount: Int,
    isNetworkOnline: Boolean,
    onSelectRounds: (Int) -> Unit,
    onPlay: (QuickMode) -> Unit,
    onPracticeOffline: () -> Unit,
    onDismiss: () -> Unit
) {
    val tc = TrumpTheme.colors
    MatchSetupSheet(
        eyebrow = stringResource(R.string.home_mode_setup_dialogs_online_table),
        title = stringResource(R.string.home_mode_setup_dialogs_play_online),
        icon = Icons.Rounded.Public,
        onDismiss = onDismiss,
        headerExtra = {
            if (isNetworkOnline && onlinePlayersCount > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = tc.modalControl,
                    border = BorderStroke(1.dp, tc.modalControlBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(shape = CircleShape, color = Color(0xFF4CAF50), modifier = Modifier.size(7.dp)) {}
                        Text("$onlinePlayersCount live", color = tc.modalTitle, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) {
        var teams by rememberSaveable { mutableStateOf(false) }
        PlayModePicker(teamMode = teams, teamLabel = "Team") { teams = it }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = tc.parchmentPanel,
            border = BorderStroke(1.dp, tc.border.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (teams) Icons.Rounded.Groups else Icons.Rounded.SmartToy,
                    contentDescription = null,
                    tint = tc.goldAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (teams) "Teams assigned at random · Bots fill open seats"
                        else stringResource(R.string.home_mode_setup_dialogs_4_player_table_smart_bots_fill_open),
                    color = tc.textSecondary,
                    fontSize = 12.sp
                )
            }
        }
        Text(stringResource(R.string.home_mode_setup_dialogs_match_length), color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        RoundsPickerRow(selectedRounds = selectedRounds, onSelect = onSelectRounds)
        TactileGameButton(
            text = stringResource(R.string.home_mode_setup_dialogs_find_table),
            tone = TactileButtonTone.PRIMARY,
            height = 48.dp,
            enabled = isNetworkOnline,
            onClick = { onPlay(if (teams) QuickMode.TEAM else QuickMode.INDIVIDUAL) },
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp,
            leadingContent = {
                Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        )
        if (!isNetworkOnline) {
            TactileGameButton(
                text = stringResource(R.string.home_mode_setup_dialogs_practice_offline),
                tone = TactileButtonTone.SECONDARY,
                height = 48.dp,
                onClick = onPracticeOffline,
                modifier = Modifier.fillMaxWidth()
            )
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
    val context = LocalContext.current

    MatchSetupSheet(
        eyebrow = stringResource(R.string.home_mode_setup_dialogs_private_table),
        title = stringResource(R.string.home_mode_setup_dialogs_play_with_friends),
        icon = Icons.Rounded.Groups,
        onDismiss = onDismiss
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = tc.elevatedSurface,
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
                    val tabIcon = if (isCreate) Icons.Rounded.Add else Icons.AutoMirrored.Rounded.Login
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (selected) tc.setupSelectionBackground else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, tc.goldAccent) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { createTabSelected = isCreate }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = null,
                                tint = if (selected) tc.goldAccent else tc.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = label,
                                color = if (selected) tc.setupSelectionText else tc.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        if (createTabSelected) {
            Text(stringResource(R.string.home_mode_setup_dialogs_match_length), color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            RoundsPickerRow(selectedRounds = selectedRounds, onSelect = onSelectRounds)
        } else {
            OutlinedTextField(
                value = codeInput,
                onValueChange = { raw ->
                    codeInput = extractRoomInviteCode(raw)
                },
                label = { Text(stringResource(R.string.home_mode_setup_dialogs_enter_table_code)) },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp
                ),
                trailingIcon = {
                    TextButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clip = clipboard?.primaryClip
                        val pasted = if (clip != null && clip.itemCount > 0) {
                            clip.getItemAt(0).coerceToText(context)?.toString().orEmpty()
                        } else ""
                        codeInput = extractRoomInviteCode(pasted)
                    }) {
                        Text(stringResource(R.string.home_mode_setup_dialogs_paste), color = tc.antiqueGoldLabel, fontWeight = FontWeight.Bold)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = tc.outlinedFieldSurface,
                    unfocusedContainerColor = tc.outlinedFieldSurface,
                    focusedBorderColor = tc.goldAccent,
                    unfocusedBorderColor = tc.border,
                    focusedLabelColor = tc.goldAccent,
                    unfocusedLabelColor = tc.textSecondary,
                    unfocusedTextColor = tc.textPrimary,
                    focusedTextColor = tc.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        TactileGameButton(
            text = if (createTabSelected) stringResource(R.string.home_mode_setup_dialogs_create_room) else stringResource(R.string.home_mode_setup_dialogs_join_room),
            enabled = createTabSelected || codeInput.length in 4..8,
            tone = TactileButtonTone.PRIMARY,
            height = 48.dp,
            cornerRadius = 14.dp,
            onClick = { if (createTabSelected) onCreateRoom() else onJoinRoom(codeInput) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
internal fun SoloSetupDialog(
    selectedRounds: Int,
    selectedDifficulty: BotDifficulty,
    onSelectRounds: (Int) -> Unit,
    onSelectDifficulty: (BotDifficulty) -> Unit,
    onStart: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val tc = TrumpTheme.colors
    var teams by rememberSaveable { mutableStateOf(false) }
    MatchSetupSheet(
        eyebrow = stringResource(R.string.home_mode_setup_dialogs_offline_table),
        title = stringResource(R.string.home_mode_setup_dialogs_vs_computer),
        icon = Icons.Rounded.SmartToy,
        onDismiss = onDismiss
    ) {
        Text(stringResource(R.string.home_mode_setup_dialogs_match_length), color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        RoundsPickerRow(selectedRounds = selectedRounds, onSelect = onSelectRounds)

        PlayModePicker(teamMode = teams) { teams = it }
        Column(
            modifier = Modifier.fillMaxWidth().animateContentSize(tween(200)),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
        if (teams) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tc.parchmentPanel,
                border = BorderStroke(1.dp, tc.border.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = tc.goldAccent,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        stringResource(R.string.home_mode_setups_partner_sits_opposite_hard_bots_2),
                        color = tc.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            Text(stringResource(R.string.home_mode_setup_dialogs_bot_difficulty), color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BotDifficulty.entries.forEach { diff ->
                    val selected = selectedDifficulty == diff
                    val chipBg by animateColorAsState(
                        targetValue = if (selected) tc.setupSelectionBackground else tc.elevatedSurface,
                        animationSpec = tween(180),
                        label = "diffChipBg"
                    )
                    val chipBorder by animateColorAsState(
                        targetValue = if (selected) tc.goldAccent else tc.border.copy(alpha = 0.6f),
                        animationSpec = tween(180),
                        label = "diffChipBorder"
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = chipBg,
                        border = BorderStroke(1.dp, chipBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectDifficulty(diff) }
                    ) {
                        Text(
                            text = diff.name.lowercase().replaceFirstChar { it.uppercase() },
                            color = if (selected) tc.setupSelectionText else tc.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
        }

        TactileGameButton(
            text = stringResource(R.string.home_mode_setup_dialogs_start_match),
            tone = TactileButtonTone.PRIMARY,
            height = 48.dp,
            cornerRadius = 14.dp,
            onClick = { onStart(teams) },
            modifier = Modifier.fillMaxWidth(),
            leadingContent = {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        )
    }
}
