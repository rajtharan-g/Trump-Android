package com.r2vstudios.trump.ui.screens.home

import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.AnimatedContent
import com.r2vstudios.trump.domain.model.QuickMode
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.r2vstudios.trump.R
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.data.local.activePlayerHandle
import com.r2vstudios.trump.domain.model.AvatarCatalog
import com.r2vstudios.trump.domain.model.BadgeCatalogState
import com.r2vstudios.trump.domain.model.BotDifficulty
import com.r2vstudios.trump.domain.model.CoinCosmeticKind
import com.r2vstudios.trump.domain.model.CoinShopItem
import com.r2vstudios.trump.domain.model.DailyQuestLoadState
import com.r2vstudios.trump.domain.model.MatchHistoryEntry
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.domain.model.StoreCatalogState
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.notifications.AppNotification
import com.r2vstudios.trump.ui.screens.auth.GoogleSignInResult
import com.r2vstudios.trump.ui.screens.friends.FriendsScreen
import com.r2vstudios.trump.ui.screens.friends.FriendsSignIn
import com.r2vstudios.trump.ui.screens.leaderboard.LeaderboardScreen
import com.r2vstudios.trump.ui.screens.leaderboard.LeaderboardViewModel
import com.r2vstudios.trump.ui.screens.notifications.NotificationsScreen
import com.r2vstudios.trump.ui.screens.profile.ProfileScreen
import com.r2vstudios.trump.ui.screens.profile.ProgressScreen
import com.r2vstudios.trump.ui.screens.rules.TrickSchoolScreen
import com.r2vstudios.trump.ui.sound.SoundEffectsManager
import com.r2vstudios.trump.ui.theme.TrumpTheme

private enum class HomeHubDestination {
    PLAY,
    FRIENDS,
    RANKS,
    LEARN,
    PROGRESS,
    NOTIFICATIONS,
    STORE;

    /** Left to right on the bottom bar. Inbox and lessons have no tab and open on top, so they come from the right. */
    val tabOrder: Int
        get() = when (this) {
            RANKS -> 0
            FRIENDS -> 1
            PLAY -> 2
            PROGRESS -> 3
            STORE -> 4
            NOTIFICATIONS -> 5
            LEARN -> 6
        }
}

@Composable
fun HomeHubScreen(
    userProfile: UserProfile?,
    preferences: AppPreferences,
    avatarCatalog: AvatarCatalog = ProfileCatalog.defaultAvatars,
    gamesPlayed: Int,
    homePlayerStats: PlayerStats?,
    profileStats: PlayerStats,
    dailyQuestState: DailyQuestLoadState = DailyQuestLoadState.Loading,
    storeCatalog: StoreCatalogState,
    badgeCatalog: BadgeCatalogState,
    onRefreshBadgeCatalog: (Boolean) -> Unit,
    onRefreshStoreCatalog: (Boolean) -> Unit,
    profileHistory: List<MatchHistoryEntry>,
    onlinePlayersCount: Int,
    isNetworkOnline: Boolean,
    pendingMatch: MatchState?,
    notifications: List<AppNotification>,
    notificationsEnabled: Boolean,
    leaderboardViewModel: LeaderboardViewModel,
    isFirebaseConfigured: Boolean,
    googleSignInEnabled: Boolean,
    isAccountBusy: Boolean,
    accountStatusMessage: String?,
    onGoogleSignIn: (GoogleSignInResult) -> Unit,
    onResumeMatch: () -> Unit,
    onDiscardMatch: () -> Unit,
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onQuickMatch: (Int, QuickMode) -> Unit,
    onPrivateRoom: (Int) -> Unit,
    onSoloMatch: (Int, BotDifficulty, Boolean) -> Unit,
    onOpenRules: () -> Unit,
    onPlayPracticeMatch: () -> Unit,
    openPlayRequested: Boolean,
    onOpenPlayRequestConsumed: () -> Unit,
    onPracticeOffline: (Int) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onMarkAllNotificationsRead: () -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearNotifications: () -> Unit,
    onOpenInviteRoom: (String, String) -> Unit,
    onOpenAccount: () -> Unit,
    onInviteFriend: (String) -> Unit,
    onJoinRoom: (String, String) -> Unit,
    friendUpdates: Int,
    hasDismissedFirstRoundSpotlight: Boolean,
    firstRoundSpotlightEnabled: Boolean = true,
    onDismissFirstRoundSpotlight: () -> Unit,
    onSignOut: () -> Unit,
    completedLessons: Set<String> = emptySet(),
    onCompleteLesson: (String) -> Unit = {},
    soundEffectsManager: SoundEffectsManager? = null,
    onPurchaseCosmetic: suspend (CoinShopItem) -> Boolean = { false }
) {
    var destination by rememberSaveable { mutableStateOf(HomeHubDestination.PLAY) }
    LaunchedEffect(openPlayRequested) {
        if (openPlayRequested) {
            destination = HomeHubDestination.PLAY
            onOpenPlayRequestConsumed()
        }
    }
    LaunchedEffect(destination, userProfile?.uid) {
        if (destination == HomeHubDestination.STORE) onRefreshStoreCatalog(false)
        if (destination == HomeHubDestination.PROGRESS) onRefreshBadgeCatalog(false)
    }
    var storeReturnDestination by rememberSaveable { mutableStateOf(HomeHubDestination.PLAY) }
    var learnReturnDestination by rememberSaveable { mutableStateOf(HomeHubDestination.PLAY) }
    var showProfilePopup by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showProfilePopup || destination != HomeHubDestination.PLAY) {
        if (showProfilePopup) {
            showProfilePopup = false
        } else {
            destination = when (destination) {
                HomeHubDestination.STORE -> storeReturnDestination
                HomeHubDestination.LEARN -> learnReturnDestination
                else -> HomeHubDestination.PLAY
            }
        }
    }

    val coinBalance = profileStats.coins
    val displayedCoinBalance by animateIntAsState(coinBalance, tween(700), label = "hubCoinBalance")
    val unreadCount = notifications.count { !it.isRead }
    val openLessons = {
        learnReturnDestination = destination
        destination = HomeHubDestination.LEARN
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = destination,
                transitionSpec = {
                    val forward = targetState.tabOrder > initialState.tabOrder
                    val direction = if (forward) SlideDirection.Start else SlideDirection.End
                    (slideIntoContainer(direction, tween(230, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(200)))
                        .togetherWith(
                            slideOutOfContainer(direction, tween(230, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(140))
                        )
                        .using(SizeTransform(clip = false))
                },
                modifier = Modifier.fillMaxSize(),
                label = "homeHubDestination"
            ) { currentDestination ->
            when (currentDestination) {
                HomeHubDestination.PLAY -> HomeScreen(
                    userProfile = userProfile,
                    preferences = preferences,
                    gamesPlayed = gamesPlayed,
                    playerStats = homePlayerStats,
                    coinBalance = coinBalance,
                    dailyQuestState = dailyQuestState,
                    onlinePlayersCount = onlinePlayersCount,
                    isNetworkOnline = isNetworkOnline,
                    pendingMatch = pendingMatch,
                    onResumeMatch = onResumeMatch,
                    onDiscardMatch = onDiscardMatch,
                    onUpdatePreferences = onUpdatePreferences,
                    onQuickMatch = onQuickMatch,
                    onSoloMatch = onSoloMatch,
                    onOpenLeaderboard = { destination = HomeHubDestination.RANKS },
                    onOpenFullProfile = { showProfilePopup = true },
                    onOpenStats = { destination = HomeHubDestination.PROGRESS },
                    onOpenRules = onOpenRules,
                    onOpenTrickSchool = openLessons,
                    onPlayPracticeMatch = onPlayPracticeMatch,
                    onPracticeOffline = onPracticeOffline,
                    unreadNotificationsCount = unreadCount,
                    applyNavigationBarPadding = false,
                    hasDismissedFirstRoundSpotlight = hasDismissedFirstRoundSpotlight,
                    firstRoundSpotlightEnabled = firstRoundSpotlightEnabled,
                    onDismissFirstRoundSpotlight = onDismissFirstRoundSpotlight,
                    onOpenNotifications = { destination = HomeHubDestination.NOTIFICATIONS },
                    onOpenAccount = onOpenAccount,
                    onOpenFriends = { destination = HomeHubDestination.FRIENDS },
                    onPrivateRoom = onPrivateRoom,
                    onJoinRoom = { onJoinRoom(it, "") },
                    isFirebaseConfigured = isFirebaseConfigured,
                    isAccountBusy = isAccountBusy,
                    accountStatusMessage = accountStatusMessage,
                    onGoogleSignIn = onGoogleSignIn,
                    googleSignInEnabled = googleSignInEnabled,
                    onSignOut = onSignOut,
                    onPurchaseCosmetic = onPurchaseCosmetic,
                    onOpenClubStore = {
                        storeReturnDestination = HomeHubDestination.PLAY
                        destination = HomeHubDestination.STORE
                    }
                )

                HomeHubDestination.FRIENDS -> FriendsScreen(
                    user = userProfile,
                    preferences = preferences,
                    signIn = FriendsSignIn(
                        googleAvailable = isFirebaseConfigured && googleSignInEnabled,
                        busy = isAccountBusy,
                        statusMessage = accountStatusMessage,
                        onGoogle = onGoogleSignIn,
                        onOpenAccount = onOpenAccount
                    ),
                    showRecent = false,
                    onInvite = onInviteFriend,
                    onJoin = onJoinRoom,
                    onCreateRoom = onPrivateRoom,
                    onBack = null
                )

                HomeHubDestination.RANKS -> LeaderboardScreen(
                    viewModel = leaderboardViewModel,
                    isFirebaseConfigured = isFirebaseConfigured,
                    currentCountryCode = preferences.countryCode.takeIf { preferences.showCountryInOnline }.orEmpty(),
                    currentDisplayName = preferences.activePlayerHandle(userProfile),
                    currentAvatarIcon = preferences.avatarIcon,
                    currentPhotoUrl = userProfile?.photoUrl,
                    currentUseCustomAvatar = preferences.useCustomAvatar,
                    showBackButton = false,
                    applyNavigationBarPadding = false,
                    onSignIn = onOpenAccount.takeIf { userProfile == null || userProfile.isGuest || !userProfile.isCloudBacked },
                    onBack = { destination = HomeHubDestination.PLAY }
                )

                HomeHubDestination.LEARN -> TrickSchoolScreen(
                    completedLessons = completedLessons,
                    onCompleteLesson = onCompleteLesson,
                    onBack = { destination = learnReturnDestination },
                    onGoToPlay = { destination = HomeHubDestination.PLAY },
                    applyNavigationBarPadding = false,
                    vibrateEnabled = preferences.vibrateEnabled,
                    soundEffectsManager = soundEffectsManager
                )

                HomeHubDestination.PROGRESS -> ProgressScreen(
                    completedLessons = completedLessons.size,
                    onOpenLessons = openLessons,
                    stats = profileStats,
                    displayedCoinBalance = displayedCoinBalance,
                    onOpenClubStore = {
                        storeReturnDestination = HomeHubDestination.PROGRESS
                        destination = HomeHubDestination.STORE
                    },
                    dailyQuestState = dailyQuestState,
                    badgeCatalog = badgeCatalog,
                    onRefreshBadgeCatalog = { onRefreshBadgeCatalog(true) },
                    onPlayFirstMatch = onPlayPracticeMatch,
                    onPlayBadgeMatch = { destination = HomeHubDestination.PLAY }
                )

                HomeHubDestination.NOTIFICATIONS -> NotificationsScreen(
                    notifications = notifications,
                    notificationsEnabled = notificationsEnabled,
                    friendInvitesEnabled = preferences.friendInvitesEnabled,
                    onToggleFriendInvites = { enabled -> onUpdatePreferences { it.copy(friendInvitesEnabled = enabled) } },
                    onToggleNotifications = onToggleNotifications,
                    onMarkRead = onMarkNotificationRead,
                    onMarkAllRead = onMarkAllNotificationsRead,
                    onDismissNotification = onDismissNotification,
                    onClearAll = onClearNotifications,
                    onOpenInviteRoom = onOpenInviteRoom,
                    onOpenRewards = { showProfilePopup = true },
                    onCreateInviteRoom = { onPrivateRoom(3) },
                    onBack = { destination = HomeHubDestination.PLAY },
                    applyNavigationBarPadding = false
                )

                HomeHubDestination.STORE -> TrumpClubStoreScreen(
                    stats = profileStats,
                    displayedCoinBalance = displayedCoinBalance,
                    vibrateEnabled = preferences.vibrateEnabled,
                    catalog = storeCatalog,
                    avatarCatalog = avatarCatalog,
                    activeCardBack = preferences.cardBackStyle,
                    activeTableTheme = preferences.tableTheme,
                    activeAvatar = preferences.avatarIcon.takeIf {
                        preferences.useCustomAvatar || userProfile?.photoUrl.isNullOrBlank()
                    },
                    dailyQuestState = dailyQuestState,
                    onRefreshCatalog = { onRefreshStoreCatalog(true) },
                    onEquip = { item -> onUpdatePreferences { current ->
                        when (item.kind) {
                            CoinCosmeticKind.CARD_BACK -> current.copy(cardBackStyle = item.key)
                            CoinCosmeticKind.TABLE_THEME -> current.copy(tableTheme = item.key)
                            CoinCosmeticKind.AVATAR -> current.copy(avatarIcon = item.key, useCustomAvatar = true)
                        }
                    } },
                    onOpenPlay = { destination = HomeHubDestination.PLAY },
                    onOpenProgress = { destination = HomeHubDestination.PROGRESS },
                    onOpenLearn = openLessons,
                    onPurchase = onPurchaseCosmetic
                )

            }
        }
        }

        val tc = TrumpTheme.colors
        Column(modifier = Modifier.fillMaxWidth().background(tc.surface)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(if (tc.isDark) tc.border.copy(alpha = 0.5f) else Color(0xFFE6DEC8)))
            NavigationBar(
                containerColor = tc.surface,
                tonalElevation = 0.dp
            ) {
                // Lessons and Inbox have no tab, so keep the tab they were opened from selected.
                val selectedTab = when (destination) {
                    HomeHubDestination.LEARN -> learnReturnDestination
                    HomeHubDestination.NOTIFICATIONS -> HomeHubDestination.PLAY
                    else -> destination
                }
                HubNavigationItem(
                    selectedTab == HomeHubDestination.RANKS,
                    stringResource(R.string.home_hub_ranks),
                    Icons.Filled.EmojiEvents
                ) { destination = HomeHubDestination.RANKS }
                HubNavigationItem(
                    selectedTab == HomeHubDestination.FRIENDS,
                    stringResource(R.string.friends_title),
                    Icons.Filled.Groups,
                    friendUpdates
                ) { destination = HomeHubDestination.FRIENDS }
                HubNavigationItem(selectedTab == HomeHubDestination.PLAY, "Play", Icons.Filled.Home) { destination = HomeHubDestination.PLAY }
                HubNavigationItem(selectedTab == HomeHubDestination.PROGRESS, "Progress", Icons.Filled.BarChart) { destination = HomeHubDestination.PROGRESS }
                HubNavigationItem(
                    selectedTab == HomeHubDestination.STORE,
                    stringResource(R.string.home_hub_store),
                    Icons.Filled.Storefront
                ) {
                    storeReturnDestination = HomeHubDestination.PLAY
                    destination = HomeHubDestination.STORE
                }
            }
        }
    }

    if (showProfilePopup) {
        Dialog(
            onDismissRequest = { showProfilePopup = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 620.dp),
                shape = RoundedCornerShape(24.dp),
                color = TrumpTheme.colors.surface,
                border = BorderStroke(1.2.dp, TrumpTheme.colors.goldAccent),
                shadowElevation = 14.dp
            ) {
                ProfileScreen(
                    userProfile = userProfile,
                    stats = profileStats,
                    dailyQuestState = dailyQuestState,
                    preferences = preferences,
                    avatarCatalog = avatarCatalog,
                    onUpdatePreferences = onUpdatePreferences,
                    onGoogleSignIn = onGoogleSignIn,
                    isFirebaseConfigured = isFirebaseConfigured,
                    isAccountBusy = isAccountBusy,
                    accountStatusMessage = accountStatusMessage,
                    onOpenAccount = {
                        showProfilePopup = false
                        onOpenAccount()
                    },
                    onOpenPlay = {
                        showProfilePopup = false
                        destination = HomeHubDestination.PLAY
                    },
                    popupMode = true,
                    showBackButton = false,
                    applyNavigationBarPadding = false,
                    onBack = { showProfilePopup = false }
                )
            }
        }
    }

}

@Composable
private fun AnimatedNavigationIcon(
    selected: Boolean,
    tapAnimation: Int,
    content: @Composable () -> Unit
) {
    val tc = TrumpTheme.colors
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(tapAnimation) {
        if (tapAnimation > 0) {
            bounce.snapTo(0.92f)
            bounce.animateTo(1.12f, tween(durationMillis = 90))
            bounce.animateTo(
                1f,
                spring(dampingRatio = 0.48f, stiffness = 850f)
            )
        }
    }
    val bubbleColor by animateColorAsState(
        targetValue = if (selected) tc.softGoldTint else Color.Transparent,
        animationSpec = tween(durationMillis = 140),
        label = "navigationIconBubble"
    )
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(bubbleColor)
            .then(if (selected) Modifier.border(1.dp, tc.goldAccent, CircleShape) else Modifier)
            .graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
            },
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) { content() }
}

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
private fun PlayTabAnimatedIcon(selected: Boolean, tint: Color) {
    val image = AnimatedImageVector.animatedVectorResource(R.drawable.avd_home_tab)
    Icon(
        painter = rememberAnimatedVectorPainter(image, atEnd = selected),
        contentDescription = null,
        modifier = Modifier.size(24.dp),
        tint = tint
    )
}

@Composable
private fun RowScope.HubNavigationItem(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val tc = TrumpTheme.colors
    var tapAnimation by remember { mutableIntStateOf(0) }
    NavigationBarItem(
        selected = selected,
        onClick = {
            tapAnimation += 1
            onClick()
        },
        icon = {
            BadgedBox(badge = {
                if (badgeCount > 0) Badge(
                    modifier = Modifier.border(1.5.dp, Color.White, CircleShape),
                    containerColor = Color(0xFFC83D34),
                    contentColor = Color.White
                ) { Text(if (badgeCount > 99) "99+" else badgeCount.toString(), fontWeight = FontWeight.Bold) }
            }) {
                AnimatedNavigationIcon(selected, tapAnimation) {
                    if (label == "Play") {
                        PlayTabAnimatedIcon(selected, if (selected) tc.goldAccent else tc.textSecondary)
                    } else {
                        Icon(
                            icon,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = if (selected) tc.goldAccent else tc.textSecondary
                        )
                    }
                }
            }
        },
        label = {
            Text(
                label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = tc.goldAccent,
            selectedTextColor = tc.textPrimary,
            indicatorColor = Color.Transparent,
            unselectedIconColor = tc.textSecondary,
            unselectedTextColor = tc.textSecondary
        )
    )
}
