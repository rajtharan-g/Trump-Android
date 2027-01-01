package com.r2vstudios.trump.ui.screens.lobby

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.layout.PaddingValues
import com.r2vstudios.trump.domain.model.QuickMode
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import com.r2vstudios.trump.ui.components.PlayModePicker
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.data.local.activePlayerHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.r2vstudios.trump.BuildConfig
import com.r2vstudios.trump.R
import com.r2vstudios.trump.domain.model.extractRoomInviteCode
import com.r2vstudios.trump.domain.model.OnlineSeat
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.domain.model.RoomStatus
import com.r2vstudios.trump.ui.components.AnimojiAvatar
import com.r2vstudios.trump.ui.components.RoyalBotAvatar
import com.r2vstudios.trump.ui.components.RoyalGameDialog
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.screens.friends.InviteFriendsDialog
import com.r2vstudios.trump.ui.theme.BronzeInlay
import com.r2vstudios.trump.ui.theme.DangerCoral
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.EspressoSecondary
import com.r2vstudios.trump.ui.theme.OakDark
import com.r2vstudios.trump.ui.theme.OakLight
import com.r2vstudios.trump.ui.theme.OakMid
import com.r2vstudios.trump.ui.theme.TrumpTheme
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily
import kotlinx.coroutines.delay

@Composable
fun OnlineLobbyScreen(
    viewModel: OnlineLobbyViewModel,
    autoQuickMatch: Boolean,
    quickMode: QuickMode,
    autoCreateRoom: Boolean = false,
    inviteFriend: String = "",
    inviteHost: String = "",
    isRematch: Boolean = false,
    autoJoinCode: String = "",
    initialDeals: Int = 3,
    isNetworkOnline: Boolean = true,
    onBack: () -> Unit,
    onPracticeOffline: (Int) -> Unit = {},
    onEnterOnlineMatch: (String) -> Unit
) {
    val room by viewModel.currentRoom.collectAsStateWithLifecycle()
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val appPreferences by viewModel.appPreferences.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val inviteNotice by viewModel.inviteNotice.collectAsStateWithLifecycle()
    var showFriendPicker by remember(room?.roomCode) { mutableStateOf(false) }
    val isMatchingPlayers by viewModel.isMatchingPlayers.collectAsStateWithLifecycle()
    val error by viewModel.errorMessage.collectAsStateWithLifecycle()
    val startedRoomCode by viewModel.startedRoomCode.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var joinCode by remember(autoJoinCode) { mutableStateOf(extractRoomInviteCode(autoJoinCode)) }
    var selectedDeals by remember(initialDeals) { mutableIntStateOf(if (initialDeals == 5) 5 else 3) }
    var copiedNotice by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var exitAfterLeave by remember { mutableStateOf(false) }
    val isQuickMatchActive = autoQuickMatch && (isBusy || isMatchingPlayers || room?.isPublicMatchmaking == true)
    val shouldConfirmLeave = room != null || isQuickMatchActive

    LaunchedEffect(copiedNotice) {
        if (copiedNotice) {
            delay(1_500)
            copiedNotice = false
        }
    }

    BackHandler(enabled = shouldConfirmLeave && !showLeaveConfirm) {
        exitAfterLeave = true
        showLeaveConfirm = true
    }

    LaunchedEffect(autoQuickMatch, quickMode, autoCreateRoom, autoJoinCode, selectedDeals, isNetworkOnline) {
        if (room != null || !viewModel.isOnlineAvailable || !isNetworkOnline) return@LaunchedEffect
        val cleanedInvite = extractRoomInviteCode(autoJoinCode)
        when {
            cleanedInvite.length >= 4 -> viewModel.joinRoom(cleanedInvite, inviteHost)
            autoQuickMatch -> viewModel.startQuickMatch(selectedDeals, quickMode)
            autoCreateRoom -> viewModel.createPrivateRoom(selectedDeals, inviteFriend, isRematch)
        }
    }

    LaunchedEffect(startedRoomCode) {
        val code = startedRoomCode ?: return@LaunchedEffect
        viewModel.clearStartedNavigationFlag()
        onEnterOnlineMatch(code)
    }

    val tc = TrumpTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarmEnd)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                if (shouldConfirmLeave) {
                    exitAfterLeave = true
                    showLeaveConfirm = true
                } else {
                    onBack()
                }
            }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.common_back),
                    tint = tc.textPrimary
                )
            }
            Text(
                text = if (autoQuickMatch) stringResource(R.string.online_lobby_quick_match) else stringResource(R.string.home_mode_setup_dialogs_play_with_friends),
                color = tc.textPrimary,
                fontFamily = TrumpUiFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black
            )
        }

        if (!isNetworkOnline) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tc.danger.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, tc.danger),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.online_lobby_connection_lost_keep_playing_against_bots_offline),
                        color = tc.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    TactileGameButton(
                        text = stringResource(R.string.home_mode_setup_dialogs_practice_offline),
                        tone = TactileButtonTone.PRIMARY,
                        height = 44.dp,
                        onClick = {
                            viewModel.cancelQuickMatchOrLeave()
                            onPracticeOffline(selectedDeals)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (!viewModel.isOnlineAvailable) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tc.surface,
                border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.online_lobby_online_service_unavailable_check_internet_connection),
                    color = tc.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        error?.let { msg ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tc.danger.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, tc.danger),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = msg,
                        color = tc.textPrimary,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f).padding(vertical = 12.dp)
                    )
                    IconButton(onClick = viewModel::clearError) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(R.string.common_close),
                            tint = tc.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        val activeRoom = room
        if (activeRoom == null) {
            if (autoQuickMatch) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = tc.surface,
                    border = BorderStroke(1.2.dp, tc.border),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isBusy || isMatchingPlayers) {
                            Text(
                                text = if (isMatchingPlayers) stringResource(R.string.online_lobby_waiting_for_players) else stringResource(R.string.online_lobby_finding_a_table),
                                color = tc.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            QuickMatchSeatProgress(
                                playerName = appPreferences.activePlayerHandle(user),
                                avatarIcon = appPreferences.avatarIcon,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = stringResource(R.string.online_lobby_match_starts_automatically_when_full),
                                color = tc.textSecondary,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = {
                                    exitAfterLeave = true
                                    showLeaveConfirm = true
                                },
                                border = BorderStroke(1.dp, tc.border),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.scoreboard_leave), color = tc.textPrimary, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = { viewModel.startQuickMatch(selectedDeals, quickMode) },
                                enabled = viewModel.isOnlineAvailable && isNetworkOnline,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tc.primaryBtnTop,
                                    contentColor = tc.primaryBtnText
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.home_mode_setup_dialogs_find_table), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                // Create Private Room
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = tc.surface,
                    border = BorderStroke(1.2.dp, tc.border),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(stringResource(R.string.online_lobby_create_table), color = tc.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(3, 5).forEach { count ->
                                val selected = selectedDeals == count
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) tc.primaryBtnTop else tc.elevatedSurface,
                                    border = BorderStroke(1.dp, if (selected) tc.goldAccent else tc.border.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedDeals = count }
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_mode_setup_dialogs_rounds_2, count),
                                        color = if (selected) tc.primaryBtnText else tc.textSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 9.dp)
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { viewModel.createPrivateRoom(selectedDeals) },
                            enabled = !isBusy && viewModel.isOnlineAvailable,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tc.primaryBtnTop,
                                contentColor = tc.primaryBtnText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(stringResource(R.string.home_mode_setup_dialogs_create_room), fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                // Join Room
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = tc.surface,
                    border = BorderStroke(1.2.dp, tc.border),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(stringResource(R.string.online_lobby_join_table), color = tc.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { joinCode = extractRoomInviteCode(it) },
                            label = { Text(stringResource(R.string.online_lobby_room_code_or_invite_link)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = tc.goldAccent,
                                focusedLabelColor = tc.goldAccent,
                                unfocusedLabelColor = tc.textSecondary,
                                unfocusedBorderColor = tc.border,
                                unfocusedTextColor = tc.textPrimary,
                                focusedTextColor = tc.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = { viewModel.joinRoom(joinCode) },
                            enabled = !isBusy && joinCode.length >= 4 && viewModel.isOnlineAvailable,
                            border = BorderStroke(1.2.dp, tc.goldAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text(stringResource(R.string.home_mode_setup_dialogs_join_room), color = tc.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            val isHost = activeRoom.hostId == user?.uid
            val mySeat = activeRoom.seats.firstOrNull { it.playerId == user?.uid }
            val inviteText = buildInviteMessage(activeRoom.roomCode)
            val seatByIndex = activeRoom.seats
                .map { seat ->
                    if (seat.playerId == user?.uid) seat.copy(avatarIcon = appPreferences.avatarIcon)
                    else seat
                }
                .associateBy { it.seatIndex }

            val account = user
            val canPickFriends = isHost && account != null && !account.isGuest && account.isCloudBacked &&
                activeRoom.seats.size < 4 && isNetworkOnline
            val inviteToSeat = {
                if (canPickFriends) showFriendPicker = true
                else shareInvite(context, inviteText, preferWhatsApp = false)
            }

            // Visual 4-Seat Satin-Oak Table Lobby (N / W / E / S)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = tc.surface,
                border = BorderStroke(1.5.dp, tc.border),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header Strip: Room Code + Rounds Badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (activeRoom.isPublicMatchmaking) stringResource(R.string.online_lobby_public_table) else stringResource(R.string.online_lobby_table_code),
                                color = tc.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = if (activeRoom.isPublicMatchmaking) "Matching online…" else activeRoom.roomCode,
                                color = tc.textPrimary,
                                fontSize = if (activeRoom.isPublicMatchmaking) 18.sp else 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (activeRoom.isPublicMatchmaking) 0.4.sp else 3.sp,
                                modifier = if (activeRoom.isPublicMatchmaking) Modifier else Modifier.clickable {
                                    copyInviteToClipboard(context, inviteText)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    copiedNotice = true
                                }
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tc.elevatedSurface,
                            border = BorderStroke(1.dp, tc.border)
                        ) {
                            Text(
                                text = stringResource(R.string.online_lobby_rounds, activeRoom.totalRounds),
                                color = tc.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (activeRoom.isPublicMatchmaking) {
                        val seatedCount = activeRoom.seats.size
                        Text(
                            text = when (activeRoom.quickMode) {
                                QuickMode.INDIVIDUAL -> stringResource(R.string.online_lobby_of_4_seats_filled, seatedCount)
                                QuickMode.TEAM -> stringResource(R.string.online_lobby_team_random_teams_4_players, seatedCount)
                            },
                            color = tc.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // North Seat (Index 2)
                    TableLobbySeatNode(
                        seatIndex = 2,
                        seat = seatByIndex[2],
                        isPublicMatchmaking = activeRoom.isPublicMatchmaking,
                        onInviteClick = inviteToSeat
                    )

                    // Middle Row: West Seat (1) + Satin-Oak Mini Table + East Seat (3)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            TableLobbySeatNode(
                                seatIndex = 1,
                                seat = seatByIndex[1],
                                isPublicMatchmaking = activeRoom.isPublicMatchmaking,
                                onInviteClick = inviteToSeat,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Mini Satin-Oak Table Center
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.5.dp, BronzeInlay),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .weight(1.5f)
                                .height(104.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(listOf(OakLight, OakMid, OakDark))),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "♠",
                                        color = EspressoPrimary,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = stringResource(R.string.online_lobby_4_seated, activeRoom.seats.size),
                                        color = EspressoPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    if (!activeRoom.isPublicMatchmaking) {
                                        Text(
                                            text = stringResource(R.string.online_lobby_tap_seat_to_invite),
                                            color = EspressoSecondary,
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            TableLobbySeatNode(
                                seatIndex = 3,
                                seat = seatByIndex[3],
                                isPublicMatchmaking = activeRoom.isPublicMatchmaking,
                                onInviteClick = inviteToSeat,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // South Seat (Index 0 - Host/First Seat)
                    TableLobbySeatNode(
                        seatIndex = 0,
                        seat = seatByIndex[0],
                        isPublicMatchmaking = activeRoom.isPublicMatchmaking,
                        onInviteClick = inviteToSeat
                    )

                    if (activeRoom.isPublicMatchmaking) {
                        Text(
                            text = stringResource(R.string.online_lobby_match_starts_automatically_when_full),
                            color = tc.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        if (isHost && account != null && !account.isGuest && account.isCloudBacked && activeRoom.seats.size < 4) {
                            OutlinedButton(
                                onClick = { showFriendPicker = true },
                                enabled = !isBusy && isNetworkOnline,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.friends_invite_title), color = tc.textPrimary)
                            }
                            inviteNotice?.let { Text(it, color = tc.success, fontSize = 13.sp) }
                            if (showFriendPicker) {
                                InviteFriendsDialog(
                                    uid = account.uid,
                                    roomCode = activeRoom.roomCode,
                                    seated = activeRoom.seats.map { it.playerId }.toSet(),
                                    onClose = { showFriendPicker = false },
                                    onShareLink = {
                                        showFriendPicker = false
                                        shareInvite(context, inviteText, preferWhatsApp = false)
                                    },
                                    onSent = {
                                        showFriendPicker = false
                                        viewModel.showInviteResult()
                                    }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                        Button(
                            onClick = { shareInvite(context, inviteText, preferWhatsApp = true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tc.success,
                                contentColor = tc.onSuccess
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1.6f)
                        ) {
                            Icon(imageVector = Icons.Rounded.ChatBubble, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(stringResource(R.string.online_lobby_whatsapp), maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = { shareInvite(context, inviteText, preferWhatsApp = false) },
                            border = BorderStroke(1.dp, tc.border),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.online_lobby_share), maxLines = 1, softWrap = false, color = tc.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        if (copiedNotice) {
                            Button(
                                onClick = {},
                                colors = ButtonDefaults.buttonColors(containerColor = tc.success, contentColor = tc.onSuccess),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.online_lobby_copied), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    copyInviteToClipboard(context, inviteText)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    copiedNotice = true
                                },
                                border = BorderStroke(1.dp, tc.border),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = stringResource(R.string.online_lobby_copy),
                                    tint = tc.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        }

                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    if (isHost && !activeRoom.isPublicMatchmaking) {
                        var teams by rememberSaveable(activeRoom.roomCode) { mutableStateOf(false) }
                        var selected by rememberSaveable(activeRoom.roomCode) { mutableStateOf<String?>(null) }
                        val friends = activeRoom.seats.filter { !it.isBot && it.playerId != activeRoom.hostId }
                        val partner = friends.firstOrNull { it.playerId == selected }
                        PlayModePicker(teamMode = teams, enabled = !isBusy) { teams = it }
                        if (teams) {
                            Text(
                                stringResource(R.string.online_lobby_opposite_seats_share_a_score_hit),
                                color = tc.textSecondary, fontSize = 12.sp
                            )
                            Text(stringResource(R.string.online_lobby_choose_your_partner), color = tc.textPrimary, fontWeight = FontWeight.Bold)
                            val options = listOf(null) + friends
                            options.forEach { option ->
                                androidx.compose.material3.TextButton(
                                    onClick = { selected = option?.playerId },
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val label = option?.displayName ?: "Keep opposite seats"
                                    val picked = selected == option?.playerId
                                    Text(if (picked) "✓  $label" else label,
                                        color = if (picked) tc.antiqueGoldLabel else tc.textPrimary)
                                }
                            }
                        }
                        val partnerLeft = teams && selected != null && partner == null
                        if (partnerLeft) {
                            Text(stringResource(R.string.online_lobby_your_partner_left_choose_another_option), color = tc.textSecondary)
                        }
                        val waiting = activeRoom.waitingForReady
                        if (waiting > 0) {
                            Text(stringResource(R.string.online_lobby_waiting_for_to_tap_ready, waiting), color = tc.textSecondary, fontSize = 13.sp)
                        }
                        Button(
                            onClick = { viewModel.startMatchWithBotFill(teams, partner?.playerId.takeIf { teams }) },
                            enabled = !isBusy && waiting == 0 && !partnerLeft,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tc.primaryBtnTop,
                                contentColor = tc.primaryBtnText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            val humanCount = activeRoom.seats.count { !it.isBot }
                            Text(
                                if (humanCount < 4) stringResource(R.string.online_lobby_start_with_bots_open, 4 - humanCount) else stringResource(R.string.home_mode_setup_dialogs_start_match),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                    } else if (mySeat != null && !activeRoom.isPublicMatchmaking) {
                        Button(
                            onClick = { viewModel.toggleReady(!mySeat.isReady) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (mySeat.isReady) tc.elevatedSurface else tc.primaryBtnTop,
                                contentColor = if (mySeat.isReady) tc.textPrimary else tc.primaryBtnText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(if (mySeat.isReady) stringResource(R.string.online_lobby_not_ready) else stringResource(R.string.online_lobby_ready), fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            exitAfterLeave = autoQuickMatch
                            showLeaveConfirm = true
                        },
                        border = BorderStroke(1.dp, tc.border),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.scoreboard_leave), color = tc.textPrimary)
                    }
                }
            }
        }
    }

    val leavingRoom = room
    val isLeavingHost = leavingRoom != null && leavingRoom.hostId == user?.uid

    if (showLeaveConfirm) {
        RoyalGameDialog(
            title = stringResource(R.string.online_lobby_leave_table),
            onDismiss = { showLeaveConfirm = false },
            eyebrow = leavingRoom?.roomCode?.let { "ROOM $it" } ?: "QUICK MATCH"
        ) {
            Text(
                text = if (isLeavingHost) {
                    stringResource(R.string.online_lobby_leaving_will_close_room_for_everyone, leavingRoom?.roomCode.orEmpty())
                } else if (leavingRoom != null) {
                    stringResource(R.string.online_lobby_are_you_sure_you_want_to)
                } else {
                    stringResource(R.string.online_lobby_stop_searching_for_a_table_and)
                },
                color = tc.textSecondary,
                fontSize = 14.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showLeaveConfirm = false },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = tc.ivoryControl,
                        contentColor = tc.textPrimary
                    ),
                    border = BorderStroke(1.dp, tc.subtleBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(stringResource(R.string.home_stay), fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        showLeaveConfirm = false
                        when {
                            isLeavingHost -> viewModel.closeRoom()
                            leavingRoom != null -> viewModel.leaveRoom()
                            isQuickMatchActive -> viewModel.cancelQuickMatchOrLeave()
                        }
                        if (exitAfterLeave) onBack()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tc.destructiveAccent,
                        contentColor = tc.onDanger
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(
                        when {
                            isLeavingHost -> stringResource(R.string.online_lobby_close_room)
                            leavingRoom != null -> stringResource(R.string.scoreboard_leave)
                            else -> stringResource(R.string.online_lobby_stop_search)
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickMatchSeatProgress(
    playerName: String,
    avatarIcon: String,
    modifier: Modifier = Modifier
) {
    val tc = TrumpTheme.colors
    val localSeat = OnlineSeat(
        seatIndex = 0,
        playerId = "quick_match_local",
        displayName = playerName.ifBlank { "You" },
        avatarIcon = avatarIcon,
        isHost = true
    )
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.online_lobby_1_of_4_seats_filled),
            color = tc.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        TableLobbySeatNode(
            seatIndex = 2,
            seat = null,
            isPublicMatchmaking = true,
            onInviteClick = {}
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                TableLobbySeatNode(
                    seatIndex = 1,
                    seat = null,
                    isPublicMatchmaking = true,
                    onInviteClick = {},
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, BronzeInlay),
                shadowElevation = 4.dp,
                modifier = Modifier.weight(1.5f).height(104.dp)
            ) {
                Box(
                    modifier = Modifier.background(Brush.verticalGradient(listOf(OakLight, OakMid, OakDark))),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("♠", color = EspressoPrimary, fontSize = 22.sp, fontWeight = FontWeight.Black)
                        Text(stringResource(R.string.online_lobby_1_4_seated), color = EspressoPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                TableLobbySeatNode(
                    seatIndex = 3,
                    seat = null,
                    isPublicMatchmaking = true,
                    onInviteClick = {},
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        TableLobbySeatNode(
            seatIndex = 0,
            seat = localSeat,
            isPublicMatchmaking = true,
            onInviteClick = {}
        )
    }
}

@Composable
private fun TableLobbySeatNode(
    seatIndex: Int,
    seat: OnlineSeat?,
    isPublicMatchmaking: Boolean,
    onInviteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = TrumpTheme.colors
    val seatSpinner = rememberInfiniteTransition(label = "seatSpinner_$seatIndex")
    val hourglassFlip by seatSpinner.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1400 + (seatIndex % 3) * 180,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "seatHourglassFlip_$seatIndex"
    )
    // Pop the seat when someone sits down while the lobby is open.
    val seatPop = remember { Animatable(1f) }
    var seatedPlayer by remember { mutableStateOf(seat?.playerId) }
    LaunchedEffect(seat?.playerId) {
        val joined = seat != null && seat.playerId != seatedPlayer
        seatedPlayer = seat?.playerId
        if (joined) {
            seatPop.snapTo(0.4f)
            seatPop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 380f))
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (seat != null) {
            Box(
                contentAlignment = Alignment.BottomEnd,
                modifier = Modifier.graphicsLayer {
                    scaleX = seatPop.value
                    scaleY = seatPop.value
                }
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (seat.isHost || seat.isBot) EspressoBtnTop else tc.elevatedSurface,
                    border = BorderStroke(1.5.dp, if (seat.isReady) tc.success else tc.goldAccent),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (seat.isBot) {
                            RoyalBotAvatar(size = 28.dp)
                        } else if (seat.avatarIcon in ProfileCatalog.ANIMOJI_AVATARS) {
                            AnimojiAvatar(icon = seat.avatarIcon, modifier = Modifier.size(40.dp))
                        } else {
                            Text(
                                text = seat.avatarIcon.takeIf { it.isNotBlank() && it != "♠" }
                                    ?: seat.displayName.trim().take(1).uppercase().ifEmpty { "P" },
                                color = if (seat.isHost) EspressoBtnText else tc.textPrimary,
                                fontSize = if (seat.avatarIcon.isNotBlank() && seat.avatarIcon != "♠") 20.sp else 16.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
                if (!seat.isReady) {
                    Icon(
                        imageVector = Icons.Filled.HourglassTop,
                        contentDescription = stringResource(R.string.online_lobby_seat_not_ready),
                        tint = tc.goldAccent,
                        modifier = Modifier
                            .size(16.dp)
                            .background(tc.surface, CircleShape)
                            .graphicsLayer { rotationZ = hourglassFlip }
                    )
                }
            }

            val cleanBotName = seat.displayName
                .replace(Regex("\\s*\\(Bot\\)", RegexOption.IGNORE_CASE), "")
                .replace("🤖", "")
                .trim()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val flag = if (!seat.isBot) ProfileCatalog.flagForCode(seat.countryCode) else ""
                if (flag.isNotEmpty()) {
                    Text(text = flag, fontSize = 12.sp)
                }
                Text(
                    text = (if (seat.isBot) cleanBotName else seat.displayName)
                        .replace("🤖", ""),
                    color = tc.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Box(
                modifier = Modifier.size(50.dp)
                    .then(if (!isPublicMatchmaking) Modifier.clip(CircleShape).clickable(onClick = onInviteClick) else Modifier),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = tc.elevatedSurface,
                    border = BorderStroke(
                        width = 1.4.dp,
                        color = if (isPublicMatchmaking) tc.goldAccent.copy(alpha = 0.45f) else tc.goldAccent
                    ),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPublicMatchmaking) Icons.Filled.HourglassTop else Icons.Filled.PersonAdd,
                            contentDescription = if (isPublicMatchmaking) stringResource(R.string.online_lobby_finding_player) else stringResource(R.string.online_lobby_invite_friend),
                            tint = tc.goldAccent,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    rotationZ = if (isPublicMatchmaking) hourglassFlip else 0f
                                }
                        )
                    }
                }
            }
            Text(
                text = if (isPublicMatchmaking) stringResource(R.string.online_lobby_finding) else stringResource(R.string.online_lobby_invite),
                color = tc.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private fun buildInviteMessage(roomCode: String): String {
    return "Join my Trump table:\nhttps://${BuildConfig.INVITE_HOST}/join/$roomCode\nCode: $roomCode"
}

private fun shareInvite(context: Context, message: String, preferWhatsApp: Boolean) {
    val baseIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
    }
    if (preferWhatsApp) {
        val waIntent = Intent(baseIntent).setPackage("com.whatsapp")
        val resolved = context.packageManager.resolveActivity(waIntent, 0)
        if (resolved != null) {
            context.startActivity(waIntent)
            return
        }
    }
    context.startActivity(Intent.createChooser(baseIntent, "Invite Friends"))
}

private fun copyInviteToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Trump Invite", text))
}
