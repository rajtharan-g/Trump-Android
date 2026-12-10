package com.r2vstudios.trump.ui.screens.lobby

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.BuildConfig
import com.r2vstudios.trump.domain.model.OnlineSeat
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.domain.model.RoomStatus
import com.r2vstudios.trump.ui.components.BotBadgeIcon
import com.r2vstudios.trump.ui.components.RoyalBotAvatar
import com.r2vstudios.trump.ui.components.AnimojiAvatar
import com.r2vstudios.trump.ui.components.RoyalGameDialog
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BronzeInlay
import com.r2vstudios.trump.ui.theme.DangerCoral
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.EspressoSecondary
import com.r2vstudios.trump.ui.theme.ExactGreen
import com.r2vstudios.trump.ui.theme.OakDark
import com.r2vstudios.trump.ui.theme.OakLight
import com.r2vstudios.trump.ui.theme.OakMid
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily
import com.r2vstudios.trump.ui.theme.TrumpTheme

@Composable
fun OnlineLobbyScreen(
    viewModel: OnlineLobbyViewModel,
    autoQuickMatch: Boolean,
    autoCreateRoom: Boolean = false,
    autoJoinCode: String = "",
    initialDeals: Int = 3,
    isNetworkOnline: Boolean = true,
    onBack: () -> Unit,
    onPracticeOffline: (Int) -> Unit = {},
    onEnterOnlineMatch: (String) -> Unit
) {
    val room by viewModel.currentRoom.collectAsStateWithLifecycle()
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isMatchingPlayers by viewModel.isMatchingPlayers.collectAsStateWithLifecycle()
    val error by viewModel.errorMessage.collectAsStateWithLifecycle()
    val startedRoomCode by viewModel.startedRoomCode.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var joinCode by remember(autoJoinCode) { mutableStateOf(extractRoomCode(autoJoinCode)) }
    var selectedDeals by remember(initialDeals) { mutableIntStateOf(if (initialDeals == 5) 5 else 3) }
    var copiedNotice by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var exitAfterLeave by remember { mutableStateOf(false) }

    BackHandler(enabled = room != null) {
        exitAfterLeave = true
        showLeaveConfirm = true
    }

    LaunchedEffect(autoQuickMatch, autoCreateRoom, autoJoinCode, selectedDeals, isNetworkOnline) {
        if (room != null || !viewModel.isOnlineAvailable || !isNetworkOnline) return@LaunchedEffect
        val cleanedInvite = extractRoomCode(autoJoinCode)
        when {
            cleanedInvite.length >= 4 -> viewModel.joinRoom(cleanedInvite)
            autoQuickMatch -> viewModel.startQuickMatch(selectedDeals)
            autoCreateRoom -> viewModel.createPrivateRoom(selectedDeals)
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
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarm)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                if (room != null) {
                    exitAfterLeave = true
                    showLeaveConfirm = true
                } else {
                    onBack()
                }
            }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = tc.textPrimary
                )
            }
            Text(
                text = if (autoQuickMatch) "Quick Match" else "Play with Friends",
                color = tc.textPrimary,
                fontFamily = TrumpUiFontFamily,
                fontSize = 21.sp,
                fontWeight = FontWeight.Black
            )
        }

        if (!isNetworkOnline) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tc.dangerCoral.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, tc.dangerCoral),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Connection lost. Keep playing against bots offline.",
                        color = tc.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    TactileGameButton(
                        text = "Practice offline",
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
                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Online service unavailable. Check internet connection.",
                    color = tc.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        error?.let { msg ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tc.dangerCoral.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, tc.dangerCoral),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = msg,
                    color = tc.textPrimary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(12.dp)
                )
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
                                text = if (isMatchingPlayers) "Filling your table…" else "Finding a table…",
                                color = tc.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            QuickMatchSeatProgress(
                                playerName = user?.displayName.orEmpty(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Open seats may be filled by bots, marked BOT.",
                                color = tc.textSecondary,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Button(
                                onClick = { viewModel.startQuickMatch(selectedDeals) },
                                enabled = viewModel.isOnlineAvailable && isNetworkOnline,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tc.ctaTop,
                                    contentColor = tc.ctaText
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Find Table", fontWeight = FontWeight.Bold)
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
                        Text("Create Table", color = tc.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(3, 5).forEach { count ->
                                val selected = selectedDeals == count
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) tc.ctaTop else tc.surfaceElevated,
                                    border = BorderStroke(1.dp, if (selected) tc.gold else tc.border.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedDeals = count }
                                ) {
                                    Text(
                                        text = "$count Rounds",
                                        color = if (selected) tc.ctaText else tc.textSecondary,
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
                                containerColor = tc.ctaTop,
                                contentColor = tc.ctaText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Create Room", fontWeight = FontWeight.ExtraBold)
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
                        Text("Join Table", color = tc.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { joinCode = extractRoomCode(it) },
                            label = { Text("Room Code or Invite Link") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = tc.gold,
                                focusedLabelColor = tc.gold,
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
                            border = BorderStroke(1.2.dp, tc.gold),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text("Join Room", color = tc.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            val isHost = activeRoom.hostId == user?.uid
            val mySeat = activeRoom.seats.firstOrNull { it.playerId == user?.uid }
            val inviteText = buildInviteMessage(activeRoom.roomCode)
            val seatByIndex = activeRoom.seats.associateBy { it.seatIndex }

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
                                text = if (activeRoom.isPublicMatchmaking) "PUBLIC TABLE" else "TABLE CODE",
                                color = tc.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = if (activeRoom.isPublicMatchmaking) "Matching online…" else activeRoom.roomCode,
                                color = tc.textPrimary,
                                fontSize = if (activeRoom.isPublicMatchmaking) 18.sp else 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (activeRoom.isPublicMatchmaking) 0.4.sp else 3.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tc.surfaceElevated,
                            border = BorderStroke(1.dp, tc.border)
                        ) {
                            Text(
                                text = "${activeRoom.totalRounds} Rounds • ♠",
                                color = tc.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (activeRoom.isPublicMatchmaking) {
                        val humanSeats = activeRoom.seats.count { !it.isBot }
                        val botSeats = activeRoom.seats.count { it.isBot }
                        Text(
                            text = if (activeRoom.status == RoomStatus.IN_GAME) {
                                "$humanSeats player${if (humanSeats == 1) "" else "s"} · $botSeats BOT${if (botSeats == 1) "" else "s"}"
                            } else {
                                "$humanSeats of 4 players joined${if (botSeats > 0) " · $botSeats BOT${if (botSeats == 1) "" else "s"}" else ""}"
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
                        onInviteClick = { shareInvite(context, inviteText, preferWhatsApp = false) }
                    )

                    // Middle Row: West Seat (1) + Satin-Oak Mini Table + East Seat (3)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(modifier = Modifier.weight(0.28f), contentAlignment = Alignment.Center) {
                            TableLobbySeatNode(
                                seatIndex = 1,
                                seat = seatByIndex[1],
                                isPublicMatchmaking = activeRoom.isPublicMatchmaking,
                                onInviteClick = { shareInvite(context, inviteText, preferWhatsApp = false) }
                            )
                        }

                        // Mini Satin-Oak Table Center
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.5.dp, BronzeInlay),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .weight(0.44f)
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
                                        text = "${activeRoom.seats.size}/4 Seated",
                                        color = EspressoPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = if (activeRoom.isPublicMatchmaking) "Filling seats…" else "Tap seat to invite",
                                        color = EspressoSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(0.28f), contentAlignment = Alignment.Center) {
                            TableLobbySeatNode(
                                seatIndex = 3,
                                seat = seatByIndex[3],
                                isPublicMatchmaking = activeRoom.isPublicMatchmaking,
                                onInviteClick = { shareInvite(context, inviteText, preferWhatsApp = false) }
                            )
                        }
                    }

                    // South Seat (Index 0 - Host/First Seat)
                    TableLobbySeatNode(
                        seatIndex = 0,
                        seat = seatByIndex[0],
                        isPublicMatchmaking = activeRoom.isPublicMatchmaking,
                        onInviteClick = { shareInvite(context, inviteText, preferWhatsApp = false) }
                    )

                    if (activeRoom.isPublicMatchmaking) {
                        Text(
                            text = "Your match starts automatically when the table is ready. Open seats fill with bots after a short wait.",
                            color = tc.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        // Invites are only useful for private tables.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                        Button(
                            onClick = { shareInvite(context, inviteText, preferWhatsApp = true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ExactGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.4f)
                        ) {
                            Icon(imageVector = Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" WhatsApp", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = { shareInvite(context, inviteText, preferWhatsApp = false) },
                            border = BorderStroke(1.dp, tc.border),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Share", color = tc.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                copyInviteToClipboard(context, inviteText)
                                copiedNotice = true
                            },
                            border = BorderStroke(1.dp, tc.border),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy",
                                tint = tc.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        }

                        if (copiedNotice) {
                            Text("Invite link & code copied", color = tc.exactGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    if (isHost && !activeRoom.isPublicMatchmaking) {
                        Button(
                            onClick = { viewModel.startMatchWithBotFill() },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tc.ctaTop,
                                contentColor = tc.ctaText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Start Now", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        }
                    } else if (mySeat != null && !activeRoom.isPublicMatchmaking) {
                        Button(
                            onClick = { viewModel.toggleReady(!mySeat.isReady) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (mySeat.isReady) tc.surfaceElevated else tc.ctaTop,
                                contentColor = if (mySeat.isReady) tc.textPrimary else tc.ctaText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(if (mySeat.isReady) "Not Ready" else "Ready", fontWeight = FontWeight.Bold)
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
                        Text("Leave", color = tc.textPrimary)
                    }
                }
            }
        }
    }

    if (showLeaveConfirm) {
        RoyalGameDialog(
            title = "Leave Table?",
            subtitle = room?.roomCode?.let { "Room $it" },
            onDismiss = { showLeaveConfirm = false }
        ) {
            Text(
                text = "Are you sure you want to leave this lobby? Your seat will be vacated.",
                color = tc.textSecondary,
                fontSize = 14.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileGameButton(
                    text = "Stay",
                    tone = TactileButtonTone.SECONDARY,
                    height = 44.dp,
                    onClick = { showLeaveConfirm = false },
                    modifier = Modifier.weight(1f)
                )
                TactileGameButton(
                    text = "Leave",
                    tone = TactileButtonTone.DANGER,
                    height = 44.dp,
                    onClick = {
                        showLeaveConfirm = false
                        viewModel.leaveRoom()
                        if (exitAfterLeave) onBack()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun QuickMatchSeatProgress(
    playerName: String,
    modifier: Modifier = Modifier
) {
    val tc = TrumpTheme.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Top
    ) {
        repeat(4) { seatIndex ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (seatIndex == 0) tc.ctaTop else tc.surfaceElevated,
                    border = BorderStroke(1.4.dp, tc.gold),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (seatIndex == 0) {
                            Text(
                                text = playerName.trim().firstOrNull()?.uppercase() ?: "Y",
                                color = tc.ctaText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        } else {
                            CircularProgressIndicator(
                                modifier = Modifier.size(19.dp),
                                color = tc.gold,
                                strokeWidth = 2.dp
                            )
                        }
                    }
                }
                Text(
                    text = if (seatIndex == 0) "You" else "Finding…",
                    color = if (seatIndex == 0) tc.textPrimary else tc.textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TableLobbySeatNode(
    seatIndex: Int,
    seat: OnlineSeat?,
    isPublicMatchmaking: Boolean,
    onInviteClick: () -> Unit
) {
    val tc = TrumpTheme.colors
    val seatSpinner = rememberInfiniteTransition(label = "seatSpinner_$seatIndex")
    val ringAngle by seatSpinner.animateFloat(
        initialValue = seatIndex * 90f,
        targetValue = seatIndex * 90f + 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "seatRingAngle_$seatIndex"
    )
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

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (seat != null) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Surface(
                    shape = CircleShape,
                    color = if (seat.isHost || seat.isBot) EspressoBtnTop else tc.surfaceElevated,
                    border = BorderStroke(1.5.dp, if (seat.isReady) tc.exactGreen else tc.gold),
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
                                fontSize = if (seat.avatarIcon.isNotBlank() && seat.avatarIcon != "♠") 19.sp else 16.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (seat.isReady) Icons.Filled.CheckCircle else Icons.Filled.HourglassTop,
                    contentDescription = null,
                    tint = if (seat.isReady) tc.exactGreen else tc.gold,
                    modifier = Modifier
                        .size(16.dp)
                        .background(tc.surface, CircleShape)
                        .graphicsLayer {
                            rotationZ = if (seat.isReady) 0f else hourglassFlip
                        }
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val flag = if (!seat.isBot) ProfileCatalog.flagForCode(seat.countryCode) else ""
                if (flag.isNotEmpty()) {
                    Text(text = flag, fontSize = 11.sp)
                }
                Text(
                    text = seat.displayName + if (seat.isHost) " ★" else "",
                    color = tc.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (seat.isBot) {
                    BotBadgeIcon(badgeSize = 12.dp)
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = tc.goldSoft,
                        border = BorderStroke(0.7.dp, tc.gold)
                    ) {
                        Text(
                            text = "BOT",
                            color = tc.textPrimary,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier.size(50.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isPublicMatchmaking) {
                    Canvas(modifier = Modifier.size(50.dp)) {
                        drawArc(
                            color = BrassGold,
                            startAngle = ringAngle,
                            sweepAngle = 220f,
                            useCenter = false,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = tc.surfaceElevated,
                    border = BorderStroke(
                        width = 1.4.dp,
                        color = if (isPublicMatchmaking) tc.gold.copy(alpha = 0.45f) else tc.gold
                    ),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .then(if (!isPublicMatchmaking) Modifier.clickable { onInviteClick() } else Modifier)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPublicMatchmaking) Icons.Filled.HourglassTop else Icons.Filled.PersonAdd,
                            contentDescription = if (isPublicMatchmaking) "Finding player" else "Invite friend",
                            tint = tc.gold,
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
                text = if (isPublicMatchmaking) "Finding…" else "Invite",
                color = tc.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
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

private fun extractRoomCode(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    val linkRegex = Regex("""(?:join/|code=)([A-Za-z0-9]{4,8})""")
    val linkMatch = linkRegex.find(trimmed)?.groupValues?.getOrNull(1)
    if (linkMatch != null) return linkMatch.uppercase().take(6)

    val tokenMatch = Regex("""\b([A-HJ-NP-Z2-9]{6})\b""").find(trimmed.uppercase())?.groupValues?.getOrNull(1)
    if (tokenMatch != null) return tokenMatch

    return trimmed.uppercase().filter { it.isLetterOrDigit() }.take(6)
}
