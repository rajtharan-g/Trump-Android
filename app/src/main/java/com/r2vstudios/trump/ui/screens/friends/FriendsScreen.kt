package com.r2vstudios.trump.ui.screens.friends

import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.role
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.r2vstudios.trump.R
import com.r2vstudios.trump.data.firebase.AppErrorHandler
import com.r2vstudios.trump.data.firebase.FriendAction
import com.r2vstudios.trump.data.firebase.FriendPlayer
import com.r2vstudios.trump.data.firebase.FriendState
import com.r2vstudios.trump.data.firebase.friendsOnlineFirst
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.notifications.InviteStatus
import com.r2vstudios.trump.notifications.NotificationInboxStore
import com.r2vstudios.trump.ui.components.BrandedLoadingScreen
import com.r2vstudios.trump.ui.components.RoyalGameDialog
import com.r2vstudios.trump.ui.components.RoyalSpadeCrest
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.components.UserAvatarContent
import com.r2vstudios.trump.ui.components.avatarBackgroundColor
import com.r2vstudios.trump.ui.screens.auth.GoogleSignInButton
import com.r2vstudios.trump.ui.screens.auth.GoogleSignInHelper
import com.r2vstudios.trump.ui.screens.auth.GoogleSignInResult
import com.r2vstudios.trump.ui.screens.home.FriendsSetupDialog
import com.r2vstudios.trump.ui.theme.TrumpTheme
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class FriendSection(
    @param:StringRes val title: Int,
    val icon: ImageVector,
    @param:StringRes val emptyTitle: Int,
    @param:StringRes val emptyBody: Int
) {
    FRIENDS(R.string.friends_title, Icons.Filled.Groups, R.string.friends_empty_title, R.string.friends_empty),
    RECENT(R.string.friends_recent, Icons.Filled.History, R.string.friends_recent_empty_title, R.string.friends_recent_empty),
    REQUESTS(R.string.friends_requests, Icons.Filled.Mail, R.string.friends_requests_empty_title, R.string.friends_requests_empty),
    BLOCKED(R.string.friends_blocked, Icons.Filled.Block, R.string.friends_blocked_empty_title, R.string.friends_blocked_empty)
}

/** Everything the list can ask for, so the layout can be drawn without Firebase. */
internal class FriendActions(
    val change: (FriendAction, FriendPlayer) -> Unit = { _, _ -> },
    val invite: (String) -> Unit = {},
    val join: (String, String) -> Unit = { _, _ -> },
    val declineInvite: (FriendPlayer) -> Unit = {},
    val search: (String) -> Unit = {},
    val clearSearch: () -> Unit = {},
    val clearError: () -> Unit = {},
    val claim: (String, () -> Unit) -> Unit = { _, _ -> },
    val retry: () -> Unit = {},
    val openTable: () -> Unit = {}
)

/** Google sign-in state shared by the Friends tab and the after-match Friends screen. */
internal class FriendsSignIn(
    val googleAvailable: Boolean,
    val busy: Boolean,
    val statusMessage: String?,
    val onGoogle: (GoogleSignInResult) -> Unit,
    val onOpenAccount: () -> Unit
)

@Composable
internal fun FriendsScreen(
    user: UserProfile?,
    preferences: AppPreferences,
    signIn: FriendsSignIn,
    showRecent: Boolean,
    onInvite: (String) -> Unit,
    onJoin: (String, String) -> Unit,
    onCreateRoom: (Int) -> Unit,
    onBack: (() -> Unit)?
) {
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
    if (user == null || user.isGuest || !user.isCloudBacked) {
        FriendsFrame(stringResource(R.string.friends_subtitle), onBack) {
            FriendsSignInContent(signIn, onOpenTable = { showTableSetup = true })
        }
    } else {
        val model = viewModel<FriendsViewModel>(key = user.uid) { FriendsViewModel(user.uid) }
        val inbox = NotificationInboxStore.get(LocalContext.current)
        val state by model.state.collectAsStateWithLifecycle()
        FriendsContent(
            state = state,
            photoUrl = user.photoUrl.takeUnless { preferences.useCustomAvatar },
            avatarIcon = preferences.avatarIcon,
            startSection = if (showRecent) FriendSection.RECENT else FriendSection.FRIENDS,
            onBack = onBack,
            actions = FriendActions(
                change = model::change,
                invite = onInvite,
                join = onJoin,
                declineInvite = { player -> model.declineInvite(player) { inbox.answerInvite(it, InviteStatus.DECLINED) } },
                search = model::search,
                clearSearch = model::clearSearch,
                clearError = model::clearError,
                claim = model::claim,
                retry = model::observe,
                openTable = { showTableSetup = true }
            )
        )
    }
}

@Composable
internal fun FriendsFrame(subtitle: String, onBack: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    val tc = TrumpTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarmEnd)))
            // As a Home tab, the bottom bar already covers the lower inset.
            .windowInsetsPadding(
                if (onBack == null) WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                else WindowInsets.safeDrawing
            )
            .padding(top = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 14.dp)) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart).size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.common_back), tint = tc.textPrimary)
                }
            }
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    stringResource(R.string.friends_title),
                    color = tc.textPrimary,
                    fontFamily = TrumpUiFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp
                )
                Text(subtitle, color = tc.mutedLabel, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
        content()
    }
}

@Composable
internal fun ColumnScope.FriendsSignInContent(signIn: FriendsSignIn, onOpenTable: () -> Unit) {
    val tc = TrumpTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var requesting by remember { mutableStateOf(false) }
    var googleError by remember { mutableStateOf<String?>(null) }
    val busy = requesting || signIn.busy
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StatusCard {
            RoyalSpadeCrest(size = 68.dp)
            StatusText(stringResource(R.string.friends_sign_in_title), stringResource(R.string.friends_sign_in_hint))
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Benefit(Icons.Filled.PersonSearch, R.string.friends_benefit_find)
                Benefit(Icons.Filled.Circle, R.string.friends_benefit_online)
                Benefit(Icons.Filled.Mail, R.string.friends_benefit_invite)
            }
            if (signIn.googleAvailable) {
                GoogleSignInButton(
                    label = stringResource(R.string.auth_continue_with_google),
                    loading = busy,
                    enabled = !busy,
                    onClick = {
                        scope.launch {
                            requesting = true
                            googleError = null
                            GoogleSignInHelper.requestGoogleSignIn(context)
                                .onSuccess(signIn.onGoogle)
                                .onFailure { error ->
                                    if (!error.message.orEmpty().contains("cancel", ignoreCase = true)) {
                                        googleError = AppErrorHandler.message(context, "google_credential", error)
                                    }
                                }
                            requesting = false
                        }
                    }
                )
            } else {
                TactileGameButton(
                    text = stringResource(R.string.friends_sign_in),
                    onClick = signIn.onOpenAccount,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            (googleError ?: signIn.statusMessage)?.let {
                Text(it, color = tc.textSecondary, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        }
        TactileGameButton(
            text = stringResource(R.string.friends_table_action),
            tone = TactileButtonTone.SECONDARY,
            onClick = onOpenTable,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            stringResource(R.string.friends_guest_table_hint),
            color = tc.textSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun Benefit(icon: ImageVector, @StringRes text: Int) {
    val tc = TrumpTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconMedallion(icon, 36.dp, if (icon == Icons.Filled.Circle) tc.success else tc.goldAccent)
        Text(stringResource(text), color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun IconMedallion(icon: ImageVector, size: Dp, tint: Color = TrumpTheme.colors.goldAccent) {
    val tc = TrumpTheme.colors
    Surface(
        shape = CircleShape,
        color = tc.softGoldTint,
        border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.45f)),
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.48f)) }
    }
}

@Composable
private fun StatusCard(content: @Composable ColumnScope.() -> Unit) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = tc.surface,
        border = BorderStroke(1.2.dp, tc.border.copy(alpha = 0.8f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun StatusText(title: String, body: String) {
    val tc = TrumpTheme.colors
    Text(title, color = tc.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
    Text(body, color = tc.textSecondary, fontSize = 13.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
}

@Composable
internal fun FriendsContent(
    state: FriendsUiState,
    photoUrl: String?,
    avatarIcon: String,
    startSection: FriendSection,
    actions: FriendActions,
    onBack: (() -> Unit)?
) {
    val list = state.list
    val people = state.players
    val friends = people.friendsOnlineFirst(state.online)
    val onlineCount = friends.count { it.uid in state.online }
    val subtitle = when {
        state.loadFailed || friends.isEmpty() -> stringResource(R.string.friends_subtitle)
        else -> stringResource(R.string.friends_online_count, onlineCount, friends.size)
    }
    FriendsFrame(subtitle, onBack) {
        when {
            state.loadFailed -> Box(Modifier.weight(1f).fillMaxWidth().padding(16.dp)) {
                StatusCard {
                    IconMedallion(Icons.Filled.CloudOff, 72.dp)
                    StatusText(stringResource(R.string.friends_unavailable), stringResource(R.string.friends_failed))
                    TactileGameButton(stringResource(R.string.friends_retry), actions.retry, Modifier.fillMaxWidth())
                }
            }
            list == null -> BrandedLoadingScreen(stringResource(R.string.friends_loading), Modifier.weight(1f))
            else -> FriendDirectory(state, list.username, people, friends, photoUrl, avatarIcon, startSection, actions)
        }
    }
}

@Composable
private fun ColumnScope.FriendDirectory(
    state: FriendsUiState,
    username: String?,
    people: List<FriendPlayer>,
    friends: List<FriendPlayer>,
    photoUrl: String?,
    avatarIcon: String,
    startSection: FriendSection,
    actions: FriendActions
) {
    val tc = TrumpTheme.colors
    var section by rememberSaveable { mutableStateOf(startSection) }
    var query by rememberSaveable { mutableStateOf("") }
    var choosing by rememberSaveable { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(people) {
        now = System.currentTimeMillis()
        while (true) {
            val until = people.map { it.inviteUntilMs }.filter { it > now }.minOrNull() ?: break
            delay(until - now)
            now = System.currentTimeMillis()
        }
    }
    val invites = people.filter { it.hasInvite(now) }
    val requests = people.count { it.state == FriendState.INCOMING }
    val players = when (section) {
        FriendSection.FRIENDS -> friends
        FriendSection.RECENT -> people.filter { it.playedAtMs > 0 && it.state != FriendState.BLOCKED }
            .sortedByDescending { it.playedAtMs }.take(30)
        FriendSection.REQUESTS -> people.filter { it.state == FriendState.OUTGOING || it.state == FriendState.INCOMING }
            .sortedBy { it.state }
        FriendSection.BLOCKED -> people.filter { it.state == FriendState.BLOCKED }
    }
    val found = state.searchResult?.let { result -> people.firstOrNull { it.uid == result.uid } ?: result }
        ?.takeIf { it.state != FriendState.BLOCKED && section == FriendSection.FRIENDS }

    if (choosing) UsernameDialog(state, actions) { choosing = false; actions.clearError() }

    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { UsernameCard(username, photoUrl, avatarIcon) { actions.clearError(); choosing = true } }
        items(invites, key = { "invite_" + it.uid }) { InviteCard(it, state.busy, actions) }
        item {
            SectionTabs(section, requests, enabled = !state.busy) {
                section = it
                query = ""
                actions.clearSearch()
            }
        }
        if (section == FriendSection.FRIENDS && username != null) {
            item {
                UsernameField(
                    value = query,
                    label = stringResource(R.string.friends_search),
                    imeAction = ImeAction.Search,
                    enabled = !state.busy,
                    onChange = { query = it; actions.clearSearch() },
                    onSubmit = { actions.search(query) }
                ) {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = ""; actions.clearSearch() }) {
                            Icon(Icons.Filled.Close, stringResource(R.string.friends_clear_search), tint = tc.textSecondary)
                        }
                    }
                    IconButton(onClick = { actions.search(query) }, enabled = !state.busy && query.length >= 3) {
                        Icon(Icons.Filled.Search, stringResource(R.string.friends_search), tint = if (query.length >= 3) tc.goldAccent else tc.textSecondary)
                    }
                }
            }
        }
        if (state.busy && !choosing) item { BusyBar() }
        if (state.error != null && !choosing) item { ErrorText(state.error) }
        if (found != null) {
            item { SectionLabel(R.string.friends_search_result) }
            item(key = "found") { PlayerCard(found, found.uid in state.online, state.busy, now, actions) }
        }
        val rest = players.filterNot { it.uid == found?.uid }
        if (rest.isEmpty() && found == null) {
            item { EmptySection(section, onShowRecent = { section = FriendSection.RECENT }, onOpenTable = actions.openTable) }
        }
        if (found != null && rest.isNotEmpty()) item { SectionLabel(R.string.friends_yours) }
        items(rest, key = { it.uid }) { PlayerCard(it, it.uid in state.online, state.busy, now, actions) }
    }
    // Empty sections that need a table already offer this in their card.
    if (players.isNotEmpty() || section == FriendSection.REQUESTS || section == FriendSection.BLOCKED) {
        TactileGameButton(
            text = stringResource(R.string.friends_table_action),
            tone = TactileButtonTone.SECONDARY,
            onClick = actions.openTable,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp)
        )
    }
}

@Composable
private fun UsernameCard(username: String?, photoUrl: String?, avatarIcon: String, onChoose: () -> Unit) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tc.surface,
        border = BorderStroke(1.2.dp, tc.medallionGold),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = CircleShape, color = tc.softGoldTint, border = BorderStroke(2.dp, tc.medallionGold), modifier = Modifier.size(48.dp)) {
                UserAvatarContent(photoUrl, avatarIcon, tc.textPrimary, 20.sp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(R.string.friends_username).uppercase(),
                    color = tc.antiqueGoldLabel, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp
                )
                Text(
                    username?.let { "@$it" } ?: stringResource(R.string.friends_need_username),
                    color = tc.textPrimary, fontSize = if (username == null) 14.sp else 16.sp, fontWeight = FontWeight.ExtraBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
            // Only needed if the automatic username could not be saved.
            if (username == null) {
                Surface(
                    onClick = onChoose,
                    shape = CircleShape,
                    color = tc.ivoryControl,
                    border = BorderStroke(1.dp, tc.medallionGold),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        stringResource(R.string.friends_choose),
                        color = tc.bronzeLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InviteCard(player: FriendPlayer, busy: Boolean, actions: FriendActions) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tc.parchmentAccent,
        border = BorderStroke(1.5.dp, tc.goldAccent),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PlayerAvatar(player.displayName, online = false)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(R.string.friends_invite_notification_title).uppercase(),
                        color = tc.antiqueGoldLabel, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp
                    )
                    Text(
                        stringResource(R.string.friends_invited_you, player.displayName),
                        color = tc.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
            ButtonPair(
                primary = R.string.friends_join,
                secondary = R.string.friends_decline,
                enabled = !busy,
                onPrimary = { player.inviteCode?.let { actions.join(it, player.uid) } },
                onSecondary = { actions.declineInvite(player) }
            )
        }
    }
}

@Composable
private fun ButtonPair(
    @StringRes primary: Int,
    @StringRes secondary: Int,
    enabled: Boolean,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
    primaryTone: TactileButtonTone = TactileButtonTone.PRIMARY
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TactileGameButton(stringResource(secondary), onSecondary, Modifier.weight(1f), TactileButtonTone.SECONDARY, enabled)
        TactileGameButton(stringResource(primary), onPrimary, Modifier.weight(1f), primaryTone, enabled)
    }
}

/** Same segmented control as the leaderboard. It scrolls when large text needs more room. */
@Composable
private fun SectionTabs(current: FriendSection, requests: Int, enabled: Boolean, onSelect: (FriendSection) -> Unit) {
    val tc = TrumpTheme.colors
    val scrolls = LocalDensity.current.fontScale > 1.1f
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tc.surface,
        border = BorderStroke(1.dp, tc.border.copy(alpha = 0.65f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth()
                .then(if (scrolls) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                .padding(4.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FriendSection.entries.forEach { tab ->
                val selected = tab == current
                val background by animateColorAsState(if (selected) tc.primaryBtnTop else Color.Transparent, tween(220), label = "friendsTab")
                val content by animateColorAsState(if (selected) tc.primaryBtnText else tc.textSecondary, tween(220), label = "friendsTabText")
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = background,
                    border = if (selected) BorderStroke(1.dp, tc.goldAccent) else null,
                    modifier = Modifier
                        .then(if (scrolls) Modifier else Modifier.weight(if (tab == FriendSection.REQUESTS && requests > 0) 1.35f else 1f))
                        .clip(RoundedCornerShape(10.dp))
                        .selectable(selected, enabled = enabled, role = Role.Tab) { onSelect(tab) }
                ) {
                    Row(
                        Modifier.heightIn(min = 40.dp).padding(horizontal = if (scrolls) 14.dp else 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                    ) {
                        Text(
                            stringResource(tab.title),
                            color = content,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                        if (tab == FriendSection.REQUESTS && requests > 0) {
                            val label = stringResource(R.string.friends_waiting, requests)
                            Badge(
                                containerColor = tc.destructiveAccent,
                                contentColor = tc.onDestructiveAccent,
                                modifier = Modifier.semantics { contentDescription = label }
                            ) { Text("$requests", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySection(section: FriendSection, onShowRecent: () -> Unit, onOpenTable: () -> Unit) {
    StatusCard {
        IconMedallion(section.icon, 72.dp)
        StatusText(stringResource(section.emptyTitle), stringResource(section.emptyBody))
        when (section) {
            FriendSection.FRIENDS -> {
                TactileGameButton(stringResource(R.string.friends_see_recent), onShowRecent, Modifier.fillMaxWidth())
                TactileGameButton(stringResource(R.string.friends_table_action), onOpenTable, Modifier.fillMaxWidth(), TactileButtonTone.SECONDARY)
            }
            FriendSection.RECENT ->
                TactileGameButton(stringResource(R.string.friends_table_action), onOpenTable, Modifier.fillMaxWidth())
            else -> Unit
        }
    }
}

@Composable
private fun SectionLabel(@StringRes text: Int) {
    Text(
        stringResource(text).uppercase(),
        color = TrumpTheme.colors.antiqueGoldLabel,
        fontSize = 12.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun BusyBar() {
    val tc = TrumpTheme.colors
    LinearProgressIndicator(
        color = tc.goldAccent,
        trackColor = tc.border.copy(alpha = 0.3f),
        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(3.dp))
    )
}

@Composable
private fun ErrorText(@StringRes error: Int) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tc.danger.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, tc.danger.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            stringResource(error), color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun UsernameField(
    value: String,
    label: String,
    imeAction: ImeAction,
    enabled: Boolean,
    onChange: (String) -> Unit,
    onSubmit: () -> Unit,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val tc = TrumpTheme.colors
    val submit = { if (enabled && value.length >= 3) onSubmit() }
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.trim().removePrefix("@").take(20)) },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { submit() }, onSearch = { submit() }),
        placeholder = { Text(label, color = tc.textSecondary, fontSize = 14.sp) },
        leadingIcon = { Text("@", color = tc.antiqueGoldLabel, fontSize = 17.sp, fontWeight = FontWeight.Black) },
        trailingIcon = trailing?.let { { Row(content = it) } },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = tc.fieldSurface, unfocusedContainerColor = tc.surface, disabledContainerColor = tc.surface,
            focusedTextColor = tc.textPrimary, unfocusedTextColor = tc.textPrimary,
            cursorColor = tc.goldAccent,
            focusedBorderColor = tc.goldAccent, unfocusedBorderColor = tc.border, disabledBorderColor = tc.border
        )
    )
}

@Composable
private fun UsernameDialog(state: FriendsUiState, actions: FriendActions, onClose: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    RoyalGameDialog(title = stringResource(R.string.friends_username), onDismiss = onClose, eyebrow = stringResource(R.string.friends_title).uppercase()) {
        Text(stringResource(R.string.friends_username_hint), color = TrumpTheme.colors.textSecondary, fontSize = 13.sp)
        UsernameField(
            value = name,
            label = stringResource(R.string.friends_username),
            imeAction = ImeAction.Done,
            enabled = !state.busy,
            onChange = { name = it; actions.clearError() },
            onSubmit = { actions.claim(name, onClose) }
        )
        if (state.busy) BusyBar()
        state.error?.let { ErrorText(it) }
        TactileGameButton(
            text = stringResource(R.string.friends_save),
            enabled = !state.busy && name.length >= 3,
            onClick = { actions.claim(name, onClose) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PlayerAvatar(name: String, online: Boolean) {
    val tc = TrumpTheme.colors
    Box(Modifier.size(44.dp)) {
        Surface(
            shape = CircleShape,
            color = avatarBackgroundColor(name),
            border = BorderStroke(1.5.dp, tc.medallionGold.copy(alpha = 0.75f)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(contentAlignment = Alignment.Center) {
                // The backdrop stays pale in dark mode, so the initial stays dark.
                Text(name.removePrefix("@").take(1).uppercase(), color = Color(0xFF2B1B08), fontSize = 17.sp, fontWeight = FontWeight.Black)
            }
        }
        if (online) {
            val onlineLabel = stringResource(R.string.friends_online)
            Box(
                Modifier.align(Alignment.BottomEnd).size(14.dp).semantics { contentDescription = onlineLabel }.background(tc.surface, CircleShape).padding(2.dp)
                    .background(tc.success, CircleShape)
            )
        }
    }
}

@Composable
private fun PlayerName(player: FriendPlayer) {
    val country = ProfileCatalog.countryForCode(player.profile?.countryCode)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            player.displayName, color = TrumpTheme.colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
        )
        if (country != null) Text(country.flag, fontSize = 14.sp, modifier = Modifier.semantics { contentDescription = country.name })
    }
    // Player names are not unique, so the username stays below them.
    if (player.displayName != player.name) {
        Text(
            player.name, color = TrumpTheme.colors.mutedLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlayerCard(player: FriendPlayer, online: Boolean, busy: Boolean, now: Long, actions: FriendActions) {
    val tc = TrumpTheme.colors
    var confirm by remember { mutableStateOf<FriendAction?>(null) }
    val status = when (player.state) {
        FriendState.FRIEND -> null // PlayerName shows the username, and the avatar dot shows who is online.
        FriendState.INCOMING -> stringResource(R.string.friends_wants_to_add)
        FriendState.OUTGOING -> stringResource(R.string.friends_request_sent)
        FriendState.BLOCKED -> stringResource(R.string.friends_blocked_hint)
        else -> if (player.playedAtMs > 0) {
            stringResource(
                R.string.friends_played,
                DateUtils.getRelativeTimeSpanString(player.playedAtMs, maxOf(now, player.playedAtMs), DateUtils.MINUTE_IN_MILLIS).toString()
            )
        } else stringResource(R.string.friends_player)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tc.elevatedSurface,
        border = BorderStroke(1.dp, if (online) tc.medallionGold.copy(alpha = 0.8f) else tc.border.copy(alpha = 0.45f)),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 9.dp, bottom = 9.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PlayerAvatar(player.displayName, online && player.state == FriendState.FRIEND)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    PlayerName(player)
                    if (status != null) Text(
                        status, color = tc.mutedLabel,
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                when (player.state) {
                    // Offline friends get no phone alert, so their invite is in the menu.
                    FriendState.FRIEND -> if (online) InvitePill(!busy) { actions.invite(player.uid) }
                    FriendState.RECENT -> RowButton(R.string.friends_add_short, TactileButtonTone.PRIMARY, !busy, Icons.Filled.PersonAdd) {
                        actions.change(FriendAction.REQUEST, player)
                    }
                    FriendState.OUTGOING -> RowButton(R.string.common_cancel, TactileButtonTone.SECONDARY, !busy) {
                        actions.change(FriendAction.DECLINE, player)
                    }
                    FriendState.BLOCKED -> RowButton(R.string.friends_unblock, TactileButtonTone.SECONDARY, !busy) {
                        actions.change(FriendAction.UNBLOCK, player)
                    }
                    else -> Unit
                }
                if (player.state == FriendState.BLOCKED) Spacer(Modifier.width(0.dp))
                else PlayerMenu(
                    player, !busy,
                    onInvite = if (player.state == FriendState.FRIEND && !online) ({ actions.invite(player.uid) }) else null
                ) { confirm = it }
            }
            if (player.state == FriendState.INCOMING) {
                Box(Modifier.padding(end = 8.dp)) {
                    ButtonPair(
                        primary = R.string.friends_accept,
                        secondary = R.string.friends_decline,
                        enabled = !busy,
                        onPrimary = { actions.change(FriendAction.ACCEPT, player) },
                        onSecondary = { actions.change(FriendAction.DECLINE, player) }
                    )
                }
            }
        }
    }
    confirm?.let { action ->
        val blocking = action == FriendAction.BLOCK
        RoyalGameDialog(
            title = stringResource(if (blocking) R.string.friends_block else R.string.friends_remove),
            onDismiss = { confirm = null },
            eyebrow = player.displayName
        ) {
            Text(
                stringResource(if (blocking) R.string.friends_block_explained else R.string.friends_remove_explained, player.displayName),
                color = TrumpTheme.colors.textSecondary, fontSize = 14.sp, lineHeight = 20.sp
            )
            ButtonPair(
                primary = if (blocking) R.string.friends_block_short else R.string.friends_remove_short,
                secondary = R.string.common_cancel,
                enabled = !busy,
                onPrimary = { actions.change(action, player); confirm = null },
                onSecondary = { confirm = null },
                primaryTone = TactileButtonTone.DANGER
            )
        }
    }
}

@Composable
private fun RowButton(@StringRes text: Int, tone: TactileButtonTone, enabled: Boolean, icon: ImageVector? = null, onClick: () -> Unit) {
    val tc = TrumpTheme.colors
    TactileGameButton(
        text = stringResource(text),
        onClick = onClick,
        tone = tone,
        enabled = enabled,
        fontSize = 13.sp,
        maxLines = 1,
        leadingContent = icon?.let { { Icon(it, null, tint = tc.primaryBtnText, modifier = Modifier.size(16.dp)) } }
    )
}

@Composable
private fun InvitePill(enabled: Boolean, onClick: () -> Unit) {
    val tc = TrumpTheme.colors
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, tc.medallionGold),
        modifier = Modifier.minimumInteractiveComponentSize().alpha(if (enabled) 1f else 0.5f).semantics { role = Role.Button }
    ) {
        Text(
            stringResource(R.string.friends_invite_short),
            color = tc.bronzeLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PlayerMenu(player: FriendPlayer, enabled: Boolean, onInvite: (() -> Unit)?, onPick: (FriendAction) -> Unit) {
    val tc = TrumpTheme.colors
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, enabled = enabled, modifier = Modifier.size(width = 36.dp, height = 48.dp)) {
            Icon(Icons.Filled.MoreVert, stringResource(R.string.friends_options, player.displayName), tint = tc.textSecondary)
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(14.dp),
            containerColor = tc.surface,
            border = BorderStroke(1.dp, tc.border)
        ) {
            if (onInvite != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.friends_invite_to_play), color = tc.textPrimary, fontWeight = FontWeight.SemiBold) },
                    onClick = { open = false; onInvite() }
                )
            }
            if (player.state == FriendState.FRIEND) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.friends_remove), color = tc.textPrimary, fontWeight = FontWeight.SemiBold) },
                    onClick = { open = false; onPick(FriendAction.REMOVE) }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.friends_block), color = tc.destructiveAccent, fontWeight = FontWeight.SemiBold) },
                onClick = { open = false; onPick(FriendAction.BLOCK) }
            )
        }
    }
}

@Composable
internal fun InviteFriendsDialog(
    uid: String,
    roomCode: String,
    seated: Set<String>,
    onClose: () -> Unit,
    onShareLink: () -> Unit,
    onSent: () -> Unit
) {
    val model = viewModel<FriendsViewModel>(key = uid) { FriendsViewModel(uid) }
    LaunchedEffect(roomCode) { model.clearError() }
    val state by model.state.collectAsStateWithLifecycle()
    InviteFriendsContent(state, seated, onClose = { model.clearError(); onClose() }, onShareLink = onShareLink) { model.invite(it, roomCode, onSent) }
}

@Composable
internal fun InviteFriendsContent(state: FriendsUiState, seated: Set<String>, onClose: () -> Unit, onShareLink: () -> Unit, onSend: (FriendPlayer) -> Unit) {
    val tc = TrumpTheme.colors
    val eligible = state.players.friendsOnlineFirst(state.online).filter { it.uid !in seated }
    RoyalGameDialog(
        title = stringResource(R.string.friends_invite_title),
        onDismiss = onClose,
        eyebrow = stringResource(R.string.friends_private_table)
    ) {
        if (state.busy || (state.list == null && !state.loadFailed)) BusyBar()
        if (state.loadFailed) ErrorText(R.string.friends_failed) else state.error?.let { ErrorText(it) }
        if (state.list != null && eligible.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconMedallion(Icons.Filled.Groups, 64.dp)
                StatusText(stringResource(R.string.friends_no_eligible_title), stringResource(R.string.friends_no_eligible))
            }
        }
        eligible.forEach { player ->
            val online = player.uid in state.online
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PlayerAvatar(player.displayName, online)
                Column(Modifier.weight(1f)) {
                    PlayerName(player)
                }
                InvitePill(!state.busy) { onSend(player) }
            }
        }
        TactileGameButton(
            text = stringResource(R.string.friends_share_link),
            tone = TactileButtonTone.SECONDARY,
            height = 46.dp,
            onClick = onShareLink,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
