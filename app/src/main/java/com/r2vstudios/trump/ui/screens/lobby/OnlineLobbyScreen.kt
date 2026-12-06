package com.r2vstudios.trump.ui.screens.lobby

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HourglassTop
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
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.domain.model.OnlineSeat
import com.r2vstudios.trump.ui.components.BotBadgeIcon
import com.r2vstudios.trump.ui.theme.BeigeLight
import com.r2vstudios.trump.ui.theme.BeigeWarm
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldSoft
import com.r2vstudios.trump.ui.theme.BronzeInlay
import com.r2vstudios.trump.ui.theme.CreamBorder
import com.r2vstudios.trump.ui.theme.CreamElevated
import com.r2vstudios.trump.ui.theme.CreamSurface
import com.r2vstudios.trump.ui.theme.DangerCoral
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.EspressoSecondary
import com.r2vstudios.trump.ui.theme.ExactGreen
import com.r2vstudios.trump.ui.theme.OakDark
import com.r2vstudios.trump.ui.theme.OakLight
import com.r2vstudios.trump.ui.theme.OakMid

@Composable
fun OnlineLobbyScreen(
    viewModel: OnlineLobbyViewModel,
    autoQuickMatch: Boolean,
    autoCreateRoom: Boolean = false,
    autoJoinCode: String = "",
    initialDeals: Int = 3,
    onBack: () -> Unit,
    onEnterOnlineMatch: (String) -> Unit
) {
    val room by viewModel.currentRoom.collectAsState()
    val user by viewModel.currentUser.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()
    val error by viewModel.errorMessage.collectAsState()
    val startedRoomCode by viewModel.startedRoomCode.collectAsState()
    val countdown by viewModel.matchmakingSecondsRemaining.collectAsState()

    val context = LocalContext.current
    var joinCode by remember(autoJoinCode) { mutableStateOf(extractRoomCode(autoJoinCode)) }
    var selectedDeals by remember(initialDeals) { mutableIntStateOf(if (initialDeals == 5) 5 else 3) }
    var copiedNotice by remember { mutableStateOf(false) }

    LaunchedEffect(autoQuickMatch, autoCreateRoom, autoJoinCode, selectedDeals) {
        if (room != null || !viewModel.isOnlineAvailable) return@LaunchedEffect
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BeigeLight, BeigeWarm)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                if (room != null) viewModel.leaveRoom()
                onBack()
            }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = EspressoPrimary
                )
            }
            Text(
                text = if (autoQuickMatch) "Quick Match" else "Play with Friends",
                color = EspressoPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        if (!viewModel.isOnlineAvailable) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CreamSurface,
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Online service unavailable. Check internet connection.",
                    color = EspressoSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        error?.let { msg ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DangerCoral.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, DangerCoral),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = msg,
                    color = EspressoPrimary,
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
                    color = CreamSurface,
                    border = BorderStroke(1.2.dp, CreamBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(color = BrassGold)
                            Text("Finding Table…", color = EspressoPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Button(
                                onClick = { viewModel.startQuickMatch(selectedDeals) },
                                enabled = viewModel.isOnlineAvailable,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EspressoBtnTop,
                                    contentColor = EspressoBtnText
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
                    color = CreamSurface,
                    border = BorderStroke(1.2.dp, CreamBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Create Table", color = EspressoPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(3, 5).forEach { count ->
                                val selected = selectedDeals == count
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) EspressoBtnTop else CreamElevated,
                                    border = BorderStroke(1.dp, if (selected) BrassGold else CreamBorder.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedDeals = count }
                                ) {
                                    Text(
                                        text = "$count Rounds",
                                        color = if (selected) EspressoBtnText else EspressoSecondary,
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
                                containerColor = EspressoBtnTop,
                                contentColor = EspressoBtnText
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
                    color = CreamSurface,
                    border = BorderStroke(1.2.dp, CreamBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Join Table", color = EspressoPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { joinCode = extractRoomCode(it) },
                            label = { Text("Room Code or Invite Link") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrassGold,
                                focusedLabelColor = BrassGold,
                                unfocusedBorderColor = CreamBorder,
                                unfocusedTextColor = EspressoPrimary,
                                focusedTextColor = EspressoPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = { viewModel.joinRoom(joinCode) },
                            enabled = !isBusy && joinCode.length >= 4 && viewModel.isOnlineAvailable,
                            border = BorderStroke(1.2.dp, BrassGold),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text("Join Room", color = EspressoPrimary, fontWeight = FontWeight.Bold)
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
                color = CreamSurface,
                border = BorderStroke(1.5.dp, CreamBorder),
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
                                color = EspressoSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = activeRoom.roomCode,
                                color = EspressoPrimary,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 3.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CreamElevated,
                            border = BorderStroke(1.dp, CreamBorder)
                        ) {
                            Text(
                                text = "${activeRoom.totalRounds} Rounds • ♠",
                                color = EspressoPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (activeRoom.isPublicMatchmaking && countdown != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BrassGoldSoft,
                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "Matching players… Bots fill in ${countdown}s",
                                color = EspressoPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // North Seat (Index 2)
                    TableLobbySeatNode(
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
                                        text = if (activeRoom.isPublicMatchmaking) "Auto-matching" else "Tap + to invite",
                                        color = EspressoSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(0.28f), contentAlignment = Alignment.Center) {
                            TableLobbySeatNode(
                                seat = seatByIndex[3],
                                isPublicMatchmaking = activeRoom.isPublicMatchmaking,
                                onInviteClick = { shareInvite(context, inviteText, preferWhatsApp = false) }
                            )
                        }
                    }

                    // South Seat (Index 0 - Host/First Seat)
                    TableLobbySeatNode(
                        seat = seatByIndex[0],
                        isPublicMatchmaking = activeRoom.isPublicMatchmaking,
                        onInviteClick = { shareInvite(context, inviteText, preferWhatsApp = false) }
                    )

                    // Share Action Bar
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
                            border = BorderStroke(1.dp, CreamBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Share", color = EspressoPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                copyInviteToClipboard(context, inviteText)
                                copiedNotice = true
                            },
                            border = BorderStroke(1.dp, CreamBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy",
                                tint = EspressoPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (copiedNotice) {
                        Text("Invite link & code copied", color = ExactGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    if (isHost) {
                        Button(
                            onClick = { viewModel.startMatchWithBotFill() },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EspressoBtnTop,
                                contentColor = EspressoBtnText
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
                                containerColor = if (mySeat.isReady) CreamElevated else EspressoBtnTop,
                                contentColor = if (mySeat.isReady) EspressoPrimary else EspressoBtnText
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
                            viewModel.leaveRoom()
                            if (autoQuickMatch) onBack()
                        },
                        border = BorderStroke(1.dp, CreamBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Leave", color = EspressoPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun TableLobbySeatNode(
    seat: OnlineSeat?,
    isPublicMatchmaking: Boolean,
    onInviteClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (seat != null) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Surface(
                    shape = CircleShape,
                    color = if (seat.isHost) EspressoBtnTop else CreamElevated,
                    border = BorderStroke(1.5.dp, if (seat.isReady) ExactGreen else BrassGold),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = seat.displayName.trim().take(1).uppercase().ifEmpty { "P" },
                            color = if (seat.isHost) EspressoBtnText else EspressoPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                Icon(
                    imageVector = if (seat.isReady) Icons.Filled.CheckCircle else Icons.Filled.HourglassTop,
                    contentDescription = null,
                    tint = if (seat.isReady) ExactGreen else BrassGold,
                    modifier = Modifier
                        .size(16.dp)
                        .background(CreamSurface, CircleShape)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = seat.displayName + if (seat.isHost) " ★" else "",
                    color = EspressoPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (seat.isBot) {
                    BotBadgeIcon(badgeSize = 12.dp)
                }
            }
        } else {
            Surface(
                shape = CircleShape,
                color = CreamElevated,
                border = BorderStroke(1.4.dp, BrassGold),
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .then(if (!isPublicMatchmaking) Modifier.clickable { onInviteClick() } else Modifier)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Invite friend",
                        tint = BrassGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = if (isPublicMatchmaking) "Matching" else "Invite",
                    color = EspressoSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                BotBadgeIcon(badgeSize = 11.dp)
            }
        }
    }
}

private fun buildInviteMessage(roomCode: String): String {
    return "Join my Trump table:\nhttps://trump-576bd.web.app/join/$roomCode\nCode: $roomCode"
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
