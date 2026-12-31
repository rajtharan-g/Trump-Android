package com.r2vstudios.trump.ui.screens.friends

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.r2vstudios.trump.R
import com.r2vstudios.trump.data.firebase.FriendAction
import com.r2vstudios.trump.data.firebase.FriendPlayer
import com.r2vstudios.trump.data.firebase.FriendState
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.ui.theme.TrumpTheme
import com.r2vstudios.trump.ui.screens.home.FriendsSetupDialog
import kotlinx.coroutines.delay

private enum class Section(@param:StringRes val title: Int, @param:StringRes val empty: Int) {
    FRIENDS(R.string.friends_title, R.string.friends_empty),
    RECENT(R.string.friends_recent, R.string.friends_recent_empty),
    REQUESTS(R.string.friends_requests, R.string.friends_requests_empty),
    BLOCKED(R.string.friends_blocked, R.string.friends_blocked_empty)
}

@Composable
internal fun FriendsScreen(
    user: UserProfile?,
    showRecent: Boolean,
    onSignIn: () -> Unit,
    onInvite: (String) -> Unit,
    onJoin: (String, String) -> Unit,
    onCreateRoom: (Int) -> Unit,
    onBack: () -> Unit
) {
    val colors = TrumpTheme.colors
    var showTableSetup by rememberSaveable { mutableStateOf(false) }
    var rounds by rememberSaveable { mutableIntStateOf(3) }
    if (showTableSetup) {
        FriendsSetupDialog(
            selectedRounds = rounds,
            onSelectRounds = { rounds = it },
            onCreateRoom = { showTableSetup = false; onCreateRoom(rounds) },
            onJoinRoom = { showTableSetup = false; onJoin(it, "") },
            onDismiss = { showTableSetup = false }
        )
    }
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.bgTop, colors.bgBase, colors.bgWarmEnd)))
            .safeDrawingPadding().padding(horizontal = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.common_back), tint = colors.textPrimary)
            }
            Text(stringResource(R.string.friends_title), color = colors.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(onClick = { showTableSetup = true }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.friends_table_action), color = colors.textPrimary)
        }
        if (user == null || user.isGuest || !user.isCloudBacked) {
            Text(stringResource(R.string.friends_sign_in_hint), color = colors.textSecondary, modifier = Modifier.padding(vertical = 16.dp))
            Button(onClick = onSignIn) { Text(stringResource(R.string.friends_sign_in)) }
        } else {
            val model = viewModel<FriendsViewModel>(key = user.uid) { FriendsViewModel(user.uid) }
            FriendDirectory(model, showRecent, onInvite, onJoin)
        }
    }
}

@Composable
private fun FriendDirectory(
    model: FriendsViewModel,
    showRecent: Boolean,
    onInvite: (String) -> Unit,
    onJoin: (String, String) -> Unit
) {
    val state by model.state.collectAsStateWithLifecycle()
    val colors = TrumpTheme.colors
    val list = state.list
    if (state.loadFailed) {
        Text(stringResource(R.string.friends_failed), color = colors.danger)
        TextButton(onClick = model::observe) { Text(stringResource(R.string.friends_retry)) }
        return
    }
    if (list == null) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        return
    }

    var section by rememberSaveable { mutableStateOf(if (showRecent) Section.RECENT else Section.FRIENDS) }
    var query by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val invites = list.players.filter { it.hasInvite(now) }
    LaunchedEffect(list) {
        now = System.currentTimeMillis()
        while (true) {
            val until = list.players.map { it.inviteUntilMs }.filter { it > now }.minOrNull() ?: break
            delay(until - now)
            now = System.currentTimeMillis()
        }
    }
    val requests = list.players.count { it.state == FriendState.INCOMING }
    val players = when (section) {
        Section.FRIENDS -> list.players.filter { it.state == FriendState.FRIEND }.sortedBy { it.name.lowercase() }
        Section.RECENT -> list.players.filter { it.playedAtMs > 0 && it.state != FriendState.BLOCKED }
            .sortedByDescending { it.playedAtMs }.take(30)
        Section.REQUESTS -> list.players.filter { it.state == FriendState.OUTGOING || it.state == FriendState.INCOMING }
            .sortedBy { it.state }
        Section.BLOCKED -> list.players.filter { it.state == FriendState.BLOCKED }
    }
    val found = state.searchResult?.let { result ->
        list.players.firstOrNull { it.uid == result.uid } ?: result
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            if (list.username == null) {
                Text(stringResource(R.string.friends_need_username), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.friends_username_hint), color = colors.textSecondary, fontSize = 13.sp)
                UsernameField(username, true, state.busy, { username = it; model.clearSearch() }) {
                    model.claim(username)
                }
            } else {
                Text("@${list.username}", color = colors.textSecondary, fontWeight = FontWeight.SemiBold)
            }
        }
        item {
            if (list.username != null) {
                UsernameField(query, false, state.busy, { query = it; model.clearSearch() }) {
                    model.search(query)
                }
            }
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let { Text(stringResource(it), color = colors.danger) }
        }
        if (found != null && found.state != FriendState.BLOCKED) {
            item {
                PlayerCard(found, state.busy, model, onInvite)
            }
        }
        items(invites, key = { "invite_" + it.uid }) { player ->
            Surface(color = colors.softGoldTint, shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.friends_invited_you, player.name), Modifier.weight(1f), color = colors.textPrimary)
                    Button(onClick = { player.inviteCode?.let { onJoin(it, player.uid) } }) { Text(stringResource(R.string.friends_join)) }
                }
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Section.entries.forEach { tab ->
                    FilterChip(
                        selected = section == tab,
                        onClick = { section = tab; model.clearSearch() },
                        enabled = !state.busy,
                        label = {
                            val label = stringResource(tab.title)
                            Text(if (tab == Section.REQUESTS && requests > 0) "$label ($requests)" else label)
                        }
                    )
                }
            }
        }
        if (players.isEmpty() && found == null) {
            item { Text(stringResource(section.empty), color = colors.textSecondary, modifier = Modifier.padding(vertical = 12.dp)) }
        }
        items(players.filterNot { it.uid == found?.uid }, key = { it.uid }) { player ->
            PlayerCard(player, state.busy, model, onInvite)
        }
    }
}

@Composable
private fun UsernameField(
    value: String,
    claim: Boolean,
    busy: Boolean,
    onChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val colors = TrumpTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.trim().removePrefix("@").take(20)) },
        enabled = !busy,
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = if (claim) ImeAction.Done else ImeAction.Search),
        keyboardActions = KeyboardActions(
            onDone = { if (!busy && value.length >= 3) onSubmit() },
            onSearch = { if (!busy && value.length >= 3) onSubmit() }
        ),
        label = { Text(stringResource(if (claim) R.string.friends_username else R.string.friends_search)) },
        leadingIcon = { Text("@", color = colors.textSecondary) },
        trailingIcon = {
            if (claim) {
                TextButton(onClick = onSubmit, enabled = !busy && value.length >= 3) { Text(stringResource(R.string.friends_save)) }
            } else {
                IconButton(onClick = onSubmit, enabled = !busy && value.length >= 3) {
                    Icon(Icons.Filled.Search, stringResource(R.string.friends_search))
                }
            }
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surface, unfocusedContainerColor = colors.surface,
            focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary,
            focusedBorderColor = colors.goldAccent, unfocusedBorderColor = colors.border
        )
    )
}

@Composable
private fun PlayerCard(player: FriendPlayer, busy: Boolean, model: FriendsViewModel, onInvite: (String) -> Unit) {
    val colors = TrumpTheme.colors
    var menu by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<FriendAction?>(null) }
    Surface(color = colors.surface, border = BorderStroke(1.dp, colors.border), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(player.name, Modifier.weight(1f), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                if (player.state != FriendState.BLOCKED) {
                    Box {
                        IconButton(onClick = { menu = true }, enabled = !busy) {
                            Icon(Icons.Filled.MoreVert, stringResource(R.string.friends_options, player.name), tint = colors.textSecondary)
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            if (player.state == FriendState.FRIEND) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.friends_remove)) },
                                    onClick = { menu = false; confirm = FriendAction.REMOVE })
                            }
                            DropdownMenuItem(text = { Text(stringResource(R.string.friends_block)) },
                                onClick = { menu = false; confirm = FriendAction.BLOCK })
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (player.state) {
                    FriendState.RECENT -> TextButton(enabled = !busy, onClick = { model.change(FriendAction.REQUEST, player) }) {
                        Icon(Icons.Filled.PersonAdd, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.friends_add))
                    }
                    FriendState.INCOMING -> {
                        Button(enabled = !busy, onClick = { model.change(FriendAction.ACCEPT, player) }) {
                            Text(stringResource(R.string.friends_accept))
                        }
                        TextButton(enabled = !busy, onClick = { model.change(FriendAction.DECLINE, player) }) {
                            Text(stringResource(R.string.friends_decline))
                        }
                    }
                    FriendState.OUTGOING -> TextButton(enabled = !busy, onClick = { model.change(FriendAction.DECLINE, player) }) {
                        Text(stringResource(R.string.friends_cancel_request))
                    }
                    FriendState.FRIEND -> Button(enabled = !busy, onClick = { onInvite(player.uid) }) {
                        Text(stringResource(R.string.friends_invite))
                    }
                    FriendState.HIDDEN -> Unit
                    FriendState.BLOCKED -> TextButton(enabled = !busy, onClick = { model.change(FriendAction.UNBLOCK, player) }) {
                        Text(stringResource(R.string.friends_unblock))
                    }
                }
            }
        }
    }
    confirm?.let { action ->
        val label = if (action == FriendAction.BLOCK) R.string.friends_block else R.string.friends_remove
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(stringResource(label)) },
            text = { Text(player.name) },
            confirmButton = {
                TextButton(onClick = { model.change(action, player); confirm = null }) { Text(stringResource(label)) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = null }) { Text(stringResource(R.string.common_cancel)) }
            }
        )
    }
}

@Composable
internal fun InviteFriendsDialog(
    uid: String,
    roomCode: String,
    seated: Set<String>,
    onClose: () -> Unit,
    onSent: () -> Unit
) {
    val model = viewModel<FriendsViewModel>(key = uid) { FriendsViewModel(uid) }
    LaunchedEffect(roomCode) { model.clearError() }
    val state by model.state.collectAsStateWithLifecycle()
    val eligible = state.list?.players.orEmpty().filter { it.state == FriendState.FRIEND && it.uid !in seated }
    AlertDialog(
        onDismissRequest = { model.clearError(); onClose() },
        title = { Text(stringResource(R.string.friends_invite_title)) },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                if (state.busy || state.list == null) {
                    item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                }
                if (state.loadFailed) {
                    item { Text(stringResource(R.string.friends_failed), color = TrumpTheme.colors.danger) }
                } else {
                    state.error?.let { err ->
                        item { Text(stringResource(err), color = TrumpTheme.colors.danger) }
                    }
                    if (state.list != null && eligible.isEmpty()) {
                        item { Text(stringResource(R.string.friends_no_eligible)) }
                    }
                }
                items(eligible, key = { it.uid }) { player ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(player.name, Modifier.weight(1f))
                        TextButton(enabled = !state.busy, onClick = { model.invite(player, roomCode, onSent) }) {
                            Text(stringResource(R.string.friends_send))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { model.clearError(); onClose() }) { Text(stringResource(R.string.common_back)) } }
    )
}
