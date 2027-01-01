package com.r2vstudios.trump.ui.navigation

import androidx.compose.animation.scaleOut
import com.r2vstudios.trump.domain.model.QuickMode
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.credentials.exceptions.ClearCredentialException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.r2vstudios.trump.R
import com.r2vstudios.trump.data.local.activePlayerHandle
import com.r2vstudios.trump.data.firebase.AppErrorHandler
import com.r2vstudios.trump.data.firebase.FirebaseAvailability
import com.r2vstudios.trump.data.firebase.FriendsRepository
import com.r2vstudios.trump.data.firebase.FriendState
import com.r2vstudios.trump.data.firebase.INVITE_TTL_MS
import com.r2vstudios.trump.data.firebase.FriendPlayer
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.delay
import com.r2vstudios.trump.data.firebase.FirebaseAnalyticsEvents
import com.r2vstudios.trump.domain.model.BotDifficulty
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.notifications.NotificationHelper
import com.r2vstudios.trump.ui.AppContainer
import com.r2vstudios.trump.ui.components.AppUpdateDialog
import com.r2vstudios.trump.ui.components.BlockingLoadingDialog
import com.r2vstudios.trump.ui.screens.auth.AuthScreen
import com.r2vstudios.trump.ui.screens.auth.AuthViewModel
import com.r2vstudios.trump.ui.screens.auth.GoogleSignInHelper
import com.r2vstudios.trump.ui.screens.game.GameTableScreen
import com.r2vstudios.trump.ui.screens.game.GameViewModel
import com.r2vstudios.trump.ui.screens.home.HomeHubScreen
import com.r2vstudios.trump.ui.screens.home.HomeViewModel
import com.r2vstudios.trump.ui.screens.leaderboard.LeaderboardScreen
import com.r2vstudios.trump.ui.screens.leaderboard.LeaderboardViewModel
import com.r2vstudios.trump.ui.screens.lobby.OnlineLobbyScreen
import com.r2vstudios.trump.ui.screens.lobby.OnlineLobbyViewModel
import com.r2vstudios.trump.ui.screens.friends.FriendsScreen
import com.r2vstudios.trump.ui.screens.friends.FriendsSignIn
import com.r2vstudios.trump.ui.screens.notifications.NotificationsScreen
import com.r2vstudios.trump.ui.screens.notifications.NotificationInboxViewModel
import com.r2vstudios.trump.ui.screens.onboarding.FirstPlayScreen
import com.r2vstudios.trump.ui.screens.profile.ProfileScreen
import com.r2vstudios.trump.ui.screens.profile.StatsScreen
import com.r2vstudios.trump.ui.screens.profile.ProfileViewModel
import com.r2vstudios.trump.ui.screens.rules.RulesScreen
import com.r2vstudios.trump.ui.screens.rules.TrickSchoolScreen
import com.r2vstudios.trump.ui.screens.rules.TrickSchoolViewModel
import com.r2vstudios.trump.ui.screens.splash.SplashScreen
import kotlinx.coroutines.withTimeoutOrNull

private const val OPEN_PLAY_REQUEST = "openPlayRequested"

private object Routes {
    const val SPLASH = "splash"
    const val WELCOME_AUTH = "welcome_auth"
    const val FIRST_PLAY = "first_play"
    const val HOME = "home"
    const val FRIENDS = "friends/{recent}"
    const val ONLINE_LOBBY = "online_lobby/{quick}?inviteCode={inviteCode}&deals={deals}&create={create}&quickMode={quickMode}&inviteFriend={inviteFriend}&inviteHost={inviteHost}&rematch={rematch}"
    const val ONLINE_GAME = "online_game/{roomCode}"
    const val SOLO_GAME = "solo_game"
    const val LEADERBOARD = "leaderboard"
    const val PROFILE = "profile"
    const val STATS = "stats"
    const val NOTIFICATIONS = "notifications"
    const val AUTH = "auth"
    const val RULES = "rules"
    const val TRICK_SCHOOL = "trick_school"

    fun onlineLobby(
        quick: Boolean,
        inviteCode: String = "",
        deals: Int = 3,
        create: Boolean = false,
        mode: QuickMode = QuickMode.INDIVIDUAL,
        inviteFriend: String = "",
        inviteHost: String = "",
        rematch: Boolean = false
    ) = "online_lobby/$quick?inviteCode=$inviteCode&deals=$deals&create=$create&quickMode=${mode.name}&inviteFriend=${android.net.Uri.encode(inviteFriend)}&inviteHost=${android.net.Uri.encode(inviteHost)}&rematch=$rematch"

    fun onlineGame(roomCode: String) = "online_game/$roomCode"
}

@Composable
fun TrumpNavGraph(
    container: AppContainer,
    pendingInviteRoomCode: String? = null,
    onInviteConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val avatarCatalog by container.avatarCatalog.collectAsStateWithLifecycle()
    val currentUser by container.authRepository.currentUser.collectAsStateWithLifecycle(initialValue = null)
    val preferences by container.appPreferences.collectAsStateWithLifecycle()
    val pushSnackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(currentUser?.uid, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            container.onlineMatchRepository.keepPresence(currentUser?.uid)
        }
    }
    val friendUid = currentUser?.takeIf { !it.isGuest && it.isCloudBacked }?.uid
    LaunchedEffect(friendUid) {
        val uid = friendUid ?: return@LaunchedEffect
        // Friends asks for a username instead if this fails, for example while offline.
        try {
            FriendsRepository(uid).ensureUsername(preferences.activePlayerHandle(currentUser))
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            com.r2vstudios.trump.data.firebase.AppErrorHandler.reportUnexpected(context, "default_username", error)
        }
    }
    LaunchedEffect(friendUid, preferences.countryCode, preferences.showCountryInOnline) {
        friendUid?.let { container.statsRepository.syncCountry(it) }
    }
    val friendFeed = remember(friendUid) {
        if (friendUid == null) flowOf(emptyList<FriendPlayer>())
        else FriendsRepository(friendUid).observePeople().catch { emit(emptyList()) }
    }
    val friendLinks by friendFeed.collectAsStateWithLifecycle(initialValue = emptyList())
    var now by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(friendLinks) {
        now = System.currentTimeMillis()
        while (true) {
            val expiration = friendLinks.map { it.inviteUntilMs }.filter { it > now }.minOrNull() ?: break
            delay(expiration - now)
            now = System.currentTimeMillis()
        }
    }
    // Keeps friend invites in Inbox after they are answered or expire.
    LaunchedEffect(friendUid, friendLinks, now) {
        val inbox = container.notificationInbox
        inbox.markMissedInvites()
        val uid = friendUid ?: return@LaunchedEffect
        for (friend in friendLinks) {
            val code = friend.inviteCode ?: continue
            if (friend.state != FriendState.FRIEND || !inbox.isNewFriendInvite(friend.uid, friend.inviteUntilMs)) continue
            inbox.recordFriendInvite(
                title = context.getString(R.string.friends_invite_notification_title),
                body = context.getString(R.string.friends_invited_you, FriendsRepository(uid).inviteSender(friend)),
                sender = friend.uid,
                roomCode = code,
                sentAtMs = friend.inviteUntilMs - INVITE_TTL_MS,
                untilMs = friend.inviteUntilMs
            )
        }
    }
    val incomingInvite = friendLinks.filter { it.hasInvite(now) }.maxByOrNull { it.inviteUntilMs }
    val friendUpdates = friendLinks.count { it.state == FriendState.INCOMING || it.hasInvite(now) }
    LaunchedEffect(incomingInvite, preferences.friendInvitesEnabled, preferences.notificationsEnabled) {
        val invite = incomingInvite ?: return@LaunchedEffect
        if (!preferences.friendInvitesEnabled || !preferences.notificationsEnabled ||
            navController.currentDestination?.route != Routes.HOME
        ) return@LaunchedEffect
        val sender = friendUid?.let { FriendsRepository(it).inviteSender(invite) } ?: invite.name
        val outcome = pushSnackbarHostState.showSnackbar(
            message = context.getString(R.string.friends_invited_you, sender),
            actionLabel = context.getString(R.string.friends_join),
            withDismissAction = true,
            duration = SnackbarDuration.Long
        )
        if (outcome == SnackbarResult.ActionPerformed && invite.hasInvite(System.currentTimeMillis()) &&
            navController.currentDestination?.route == Routes.HOME
        ) {
            navController.navigate(Routes.onlineLobby(quick = false, inviteCode = invite.inviteCode.orEmpty(), inviteHost = invite.uid))
        }
    }
    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.Factory(container.authRepository, container.statsRepository, context.applicationContext)
    )
    val authLoadingMessage by authViewModel.loadingMessage.collectAsStateWithLifecycle()
    val authIsBusy = authLoadingMessage != null
    val authStatusMessage by authViewModel.statusMessage.collectAsStateWithLifecycle()
    val notificationViewModel: NotificationInboxViewModel = viewModel(
        factory = NotificationInboxViewModel.Factory(container.notificationInbox)
    )
    val notifications by notificationViewModel.notifications.collectAsStateWithLifecycle()
    val isNetworkOnline by container.isNetworkOnline.collectAsStateWithLifecycle()
    val updateStatus by container.remoteConfigManager.updateStatus.collectAsStateWithLifecycle()
    val storeCatalog by container.storeCatalogRepository.state.collectAsStateWithLifecycle()
    val badgeCatalog by container.badgeCatalogRepository.state.collectAsStateWithLifecycle()
    val dailyQuestState by container.remoteConfigManager.dailyQuestState.collectAsStateWithLifecycle()
    val configVersionTick by container.remoteConfigManager.configVersionTick.collectAsStateWithLifecycle()
    val googleSignInEnabled = remember(configVersionTick) {
        container.remoteConfigManager.googleSignInEnabled
    }
    val playGamesSignInEnabled = remember(configVersionTick) {
        container.remoteConfigManager.playGamesSignInEnabled
    }
    val firstRoundSpotlightEnabled = remember(configVersionTick) {
        container.remoteConfigManager.firstRoundSpotlightEnabled
    }

    LaunchedEffect(Unit) {
        container.remoteConfigManager.initializeAndFetch()
    }

    LaunchedEffect(container.notificationInbox, pushSnackbarHostState) {
        container.notificationInbox.incomingPushes.collect { notification ->
            if (!NotificationHelper.isAppInForeground) return@collect
            val result = pushSnackbarHostState.showSnackbar(
                message = "${notification.title}: ${notification.body}",
                actionLabel = "VIEW",
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                navController.navigate(Routes.NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(container.statsRepository, pushSnackbarHostState) {
        container.statsRepository.notices.collect { notice ->
            pushSnackbarHostState.showSnackbar(
                message = notice,
                duration = SnackbarDuration.Long,
                withDismissAction = true
            )
        }
    }

    LaunchedEffect(currentUser?.uid) {
        NotificationHelper.syncCurrentFcmToken(context, currentUser?.uid)
        if (FirebaseAvailability.isConfigured(context)) {
            runCatching {
                FirebaseCrashlytics.getInstance().apply {
                    setUserId(currentUser?.uid.orEmpty())
                    setCustomKey("is_guest", currentUser?.isGuest ?: true)
                }
            }
        }
    }

    val gameViewModel: GameViewModel = viewModel(
        factory = GameViewModel.Factory(
            authRepository = container.authRepository,
            statsRepository = container.statsRepository,
            onlineMatchRepository = container.onlineMatchRepository,
            soundEffects = container.soundEffectsManager,
            localStorage = container.localStorage,
            remoteConfig = container.remoteConfigManager,
            isNetworkOnline = container.isNetworkOnline
        )
    )

    val signOut: () -> Unit = {
        authViewModel.signOut(
            resetSession = {
                withTimeoutOrNull(2_000) {
                    try {
                        GoogleSignInHelper.clearCredentialState(context)
                    } catch (error: ClearCredentialException) {
                        AppErrorHandler.reportUnexpected(context, "clear_sign_in_credentials", error)
                    }
                }
                gameViewModel.resetForSignOut()
                container.signOutAndReset()
            },
            onSuccess = {
                onInviteConsumed()
                pushSnackbarHostState.currentSnackbarData?.dismiss()
                container.localStorage.markFirstPlayFlowCompleted()
                navController.navigate(Routes.HOME) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            }
        )
    }

    val openPlay: () -> Unit = {
        if (navController.popBackStack(Routes.HOME, inclusive = false)) {
            navController.currentBackStackEntry?.savedStateHandle?.set(OPEN_PLAY_REQUEST, true)
        } else {
            navController.navigate(Routes.HOME) { launchSingleTop = true }
        }
    }

    val latestUid by rememberUpdatedState(currentUser?.uid ?: "local_guest")
    DisposableEffect(lifecycleOwner, gameViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    gameViewModel.onAppBackgrounded()
                    val pending = gameViewModel.pendingLocalMatch.value
                    val stats = container.localStorage.getPlayerStats(latestUid)
                    NotificationHelper.scheduleBackgroundReminderIfNeeded(
                        context = context,
                        remoteConfig = container.remoteConfigManager,
                        pendingMatchSummary = pending?.let { "Round ${it.currentRound}/${it.totalRounds}" },
                        dailyStreakDays = stats?.currentDailyStreak ?: 0
                    )
                }
                Lifecycle.Event.ON_START -> {
                    NotificationHelper.cancelActiveMatchNotifications(context)
                    NotificationHelper.cancelScheduledReminder(context)
                    gameViewModel.onAppForegrounded()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val startDestination = remember {
        if (pendingInviteRoomCode != null) Routes.HOME else Routes.SPLASH
    }

    LaunchedEffect(pendingInviteRoomCode) {
        val inviteCode = pendingInviteRoomCode ?: return@LaunchedEffect
        onInviteConsumed()
        gameViewModel.leaveCurrentOnlineGame()
        navController.navigate(Routes.onlineLobby(quick = false, inviteCode = inviteCode)) {
            popUpTo(Routes.HOME) { inclusive = false }
        }
    }

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { (it * 0.25f).toInt() },
                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(220))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { -(it * 0.14f).toInt() },
                    animationSpec = tween(240, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(180))
            },
            popEnterTransition = {
                slideInHorizontally(
                    initialOffsetX = { -(it * 0.14f).toInt() },
                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(220))
            },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { (it * 0.28f).toInt() },
                    animationSpec = tween(240, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(180))
            }
        ) {
        composable(
            route = Routes.SPLASH,
            enterTransition = { fadeIn(tween(150)) },
            exitTransition = { fadeOut(tween(300)) }
        ) {
            SplashScreen(
                onFinished = {
                    val isFirstPlay = !container.localStorage.hasCompletedFirstPlayFlow() && currentUser?.isGuest != false
                    if (currentUser?.isGuest == false) {
                        container.localStorage.markFirstPlayFlowCompleted()
                    }
                    navController.navigate(if (isFirstPlay) Routes.FIRST_PLAY else Routes.HOME) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.FIRST_PLAY) {
            val homeViewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.Factory(container.authRepository, container.statsRepository, container.onlineMatchRepository)
            )
            val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()
            FirstPlayScreen(
                completedLessons = homeUiState.playerStats.completedLessons.size,
                onLearnBasics = { navController.navigate(Routes.TRICK_SCHOOL) },
                onGuidedPractice = {
                    container.localStorage.markFirstPlayFlowCompleted()
                    gameViewModel.startSoloMatch(3, preferences.activePlayerHandle(currentUser), BotDifficulty.EASY, guidedPractice = true)
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.FIRST_PLAY) { inclusive = true }
                    }
                    navController.navigate(Routes.SOLO_GAME)
                },
                onSkipToHome = {
                    container.localStorage.markFirstPlayFlowCompleted()
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.FIRST_PLAY) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.WELCOME_AUTH) {
            AuthScreen(
                viewModel = authViewModel,
                isWelcomeMode = true,
                googleSignInEnabled = googleSignInEnabled,
                playGamesSignInEnabled = playGamesSignInEnabled,
                onSignOut = signOut,
                onSignedInContinue = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.WELCOME_AUTH) { inclusive = true }
                    }
                },
                onBack = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.WELCOME_AUTH) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.HOME) { homeEntry ->
            val openPlayRequested by homeEntry.savedStateHandle
                .getStateFlow(OPEN_PLAY_REQUEST, false).collectAsStateWithLifecycle()
            val homeViewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.Factory(container.authRepository, container.statsRepository, container.onlineMatchRepository)
            )
            val leaderboardViewModel: LeaderboardViewModel = viewModel(
                factory = LeaderboardViewModel.Factory(container.authRepository, container.statsRepository)
            )
            val profileViewModel: ProfileViewModel = viewModel(
                factory = ProfileViewModel.Factory(container.authRepository, container.statsRepository, context.applicationContext)
            )
            LaunchedEffect(profileViewModel) {
                profileViewModel.notices.collect { pushSnackbarHostState.showSnackbar(it) }
            }
            val trickSchoolViewModel: TrickSchoolViewModel = viewModel(
                factory = TrickSchoolViewModel.Factory(container.authRepository, container.statsRepository, container.notificationInbox, context.applicationContext)
            )
            val completedLessons by trickSchoolViewModel.completedLessons.collectAsStateWithLifecycle()
            val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()
            val profileUiState by profileViewModel.uiState.collectAsStateWithLifecycle()
            val pendingLocalMatch by gameViewModel.pendingLocalMatch.collectAsStateWithLifecycle()
            val pendingOnlineMatch by gameViewModel.pendingOnlineMatch.collectAsStateWithLifecycle()
            LaunchedEffect(isNetworkOnline) { gameViewModel.refreshPendingOnlineMatch() }

            HomeHubScreen(
                userProfile = currentUser,
                preferences = preferences,
                avatarCatalog = avatarCatalog,
                gamesPlayed = homeUiState.playerStats.gamesPlayed,
                homePlayerStats = homeUiState.playerStats,
                profileStats = profileUiState.stats,
                dailyQuestState = dailyQuestState,
                storeCatalog = storeCatalog,
                badgeCatalog = badgeCatalog,
                onRefreshBadgeCatalog = container::refreshBadgeCatalog,
                onRefreshStoreCatalog = container::refreshStoreCatalog,
                profileHistory = profileUiState.history,
                onlinePlayersCount = homeUiState.onlinePlayersCount,
                isNetworkOnline = isNetworkOnline,
                // A live online match is time-limited, so it comes before a saved computer match.
                pendingMatch = pendingOnlineMatch ?: pendingLocalMatch,
                notifications = notifications,
                notificationsEnabled = preferences.notificationsEnabled,
                leaderboardViewModel = leaderboardViewModel,
                isFirebaseConfigured = authViewModel.isFirebaseConfigured,
                isAccountBusy = authIsBusy,
                accountStatusMessage = authStatusMessage,
                onGoogleSignIn = authViewModel::signInWithGoogle,
                googleSignInEnabled = googleSignInEnabled,
                onResumeMatch = {
                    val roomCode = pendingOnlineMatch?.config?.onlineRoomCode
                    if (roomCode != null) {
                        navController.navigate(Routes.onlineGame(roomCode))
                    } else if (gameViewModel.resumeSavedLocalMatch()) {
                        navController.navigate(Routes.SOLO_GAME)
                    }
                },
                onDiscardMatch = {
                    if (pendingOnlineMatch != null) gameViewModel.leavePendingOnlineMatch()
                    else gameViewModel.discardSavedLocalMatch()
                },
                onUpdatePreferences = { container.updatePreferences(it) },
                onQuickMatch = { rounds, mode ->
                    FirebaseAnalyticsEvents.log(context, "game_mode_selected") { putString("game_mode", "quick_match"); putInt("round_count", rounds) }
                    navController.navigate(Routes.onlineLobby(quick = true, deals = rounds, mode = mode))
                },
                onPrivateRoom = { rounds ->
                    FirebaseAnalyticsEvents.log(context, "game_mode_selected") { putString("game_mode", "private_room"); putInt("round_count", rounds) }
                    navController.navigate(Routes.onlineLobby(quick = false, deals = rounds, create = true))
                },
                onSoloMatch = { rounds, difficulty, teams ->
                    val effectiveDifficulty = if (teams) BotDifficulty.HARD else difficulty
                    FirebaseAnalyticsEvents.log(context, "game_mode_selected") {
                        putString("game_mode", "single_player")
                        putInt("round_count", rounds)
                        putString("bot_difficulty", effectiveDifficulty.name.lowercase())
                        putString("play_mode", if (teams) "team" else "individual")
                    }
                    gameViewModel.startSoloMatch(rounds, preferences.activePlayerHandle(currentUser), difficulty, teamMode = teams)
                    navController.navigate(Routes.SOLO_GAME)
                },
                onInviteFriend = { uid ->
                    navController.navigate(Routes.onlineLobby(quick = false, create = true, inviteFriend = uid))
                },
                onJoinRoom = { code, host ->
                    navController.navigate(Routes.onlineLobby(quick = false, inviteCode = code, inviteHost = host))
                },
                friendUpdates = friendUpdates,
                onOpenRules = { navController.navigate(Routes.RULES) },
                openPlayRequested = openPlayRequested,
                onOpenPlayRequestConsumed = { homeEntry.savedStateHandle[OPEN_PLAY_REQUEST] = false },
                onPlayPracticeMatch = {
                    gameViewModel.startSoloMatch(
                        3,
                        preferences.activePlayerHandle(currentUser),
                        BotDifficulty.EASY,
                        guidedPractice = true
                    )
                    navController.navigate(Routes.SOLO_GAME)
                },
                onPracticeOffline = { rounds ->
                    gameViewModel.startSoloMatch(
                        rounds,
                        preferences.activePlayerHandle(currentUser),
                        BotDifficulty.EASY,
                        guidedPractice = true
                    )
                    navController.navigate(Routes.SOLO_GAME)
                },
                onToggleNotifications = { enabled -> container.updatePreferences { it.copy(notificationsEnabled = enabled) } },
                onMarkNotificationRead = notificationViewModel::markAsRead,
                onMarkAllNotificationsRead = notificationViewModel::markAllRead,
                onDismissNotification = notificationViewModel::dismiss,
                onClearNotifications = notificationViewModel::clearAll,
                onOpenInviteRoom = { roomCode, host -> navController.navigate(Routes.onlineLobby(quick = false, inviteCode = roomCode, inviteHost = host)) },
                onOpenAccount = {
                    if (!navController.popBackStack(Routes.AUTH, inclusive = false)) {
                        navController.navigate(Routes.AUTH)
                    }
                },
                hasDismissedFirstRoundSpotlight = container.localStorage.hasCompletedFirstPlayFlow(),
                firstRoundSpotlightEnabled = firstRoundSpotlightEnabled,
                onDismissFirstRoundSpotlight = container.localStorage::markFirstPlayFlowCompleted,
                onSignOut = signOut,
                completedLessons = completedLessons,
                onCompleteLesson = trickSchoolViewModel::completeLesson,
                soundEffectsManager = container.soundEffectsManager,
                onPurchaseCosmetic = { item ->
                    val uid = currentUser?.uid ?: "local_guest"
                    val displayName = preferences.activePlayerHandle(currentUser)
                    val purchased = container.statsRepository.purchaseCosmetic(uid, displayName, item)
                    if (purchased) FirebaseAnalyticsEvents.log(context, "cosmetic_purchased") { putString("item_id", item.id.take(100)) }
                    purchased
                }
            )
        }

        composable(
            route = Routes.FRIENDS,
            arguments = listOf(navArgument("recent") { type = NavType.BoolType })
        ) { entry ->
            FriendsScreen(
                user = currentUser,
                showRecent = entry.arguments?.getBoolean("recent") == true,
                preferences = preferences,
                signIn = FriendsSignIn(
                    googleAvailable = authViewModel.isFirebaseConfigured && googleSignInEnabled,
                    busy = authIsBusy,
                    statusMessage = authStatusMessage,
                    onGoogle = authViewModel::signInWithGoogle,
                    onOpenAccount = { navController.navigate(Routes.AUTH) }
                ),
                onCreateRoom = { rounds ->
                    navController.navigate(Routes.onlineLobby(quick = false, create = true, deals = rounds))
                },
                onInvite = { uid ->
                    navController.navigate(Routes.onlineLobby(quick = false, create = true, inviteFriend = uid))
                },
                onJoin = { code, host ->
                    navController.navigate(Routes.onlineLobby(quick = false, inviteCode = code, inviteHost = host))
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.ONLINE_LOBBY,
            arguments = listOf(
                navArgument("quickMode") { type = NavType.StringType; defaultValue = QuickMode.INDIVIDUAL.name },
                navArgument("quick") { type = NavType.BoolType },
                navArgument("inviteFriend") { type = NavType.StringType; defaultValue = "" },
                navArgument("inviteHost") { type = NavType.StringType; defaultValue = "" },
                navArgument("rematch") { type = NavType.BoolType; defaultValue = false },
                navArgument("inviteCode") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("deals") {
                    type = NavType.IntType
                    defaultValue = 3
                },
                navArgument("create") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            ),
            // The lobby zooms into the table when the match starts. Other exits use the default.
            exitTransition = {
                if (targetState.destination.route == Routes.ONLINE_GAME) {
                    scaleOut(targetScale = 1.12f, animationSpec = tween(300, easing = FastOutSlowInEasing)) + fadeOut(tween(260))
                } else {
                    null
                }
            }
        ) { backStackEntry ->
            val quick = backStackEntry.arguments?.getBoolean("quick") ?: false
            val inviteCode = backStackEntry.arguments?.getString("inviteCode").orEmpty()
            val rounds = backStackEntry.arguments?.getInt("deals") ?: 3
            val create = backStackEntry.arguments?.getBoolean("create") ?: false
            val lobbyViewModel: OnlineLobbyViewModel = viewModel(
                factory = OnlineLobbyViewModel.Factory(
                    authRepository = container.authRepository,
                    onlineMatchRepository = container.onlineMatchRepository,
                    appPreferences = container.appPreferences,
                    remoteConfig = container.remoteConfigManager,
                    appContext = context.applicationContext
                )
            )
            OnlineLobbyScreen(
                viewModel = lobbyViewModel,
                autoQuickMatch = quick,
                quickMode = QuickMode.valueOf(backStackEntry.arguments?.getString("quickMode") ?: QuickMode.INDIVIDUAL.name),
                autoCreateRoom = create,
                inviteFriend = backStackEntry.arguments?.getString("inviteFriend").orEmpty(),
                inviteHost = backStackEntry.arguments?.getString("inviteHost").orEmpty(),
                isRematch = backStackEntry.arguments?.getBoolean("rematch") == true,
                autoJoinCode = inviteCode,
                initialDeals = rounds,
                isNetworkOnline = isNetworkOnline,
                onBack = { navController.popBackStack() },
                onPracticeOffline = { rounds ->
                    gameViewModel.startSoloMatch(
                        rounds,
                        preferences.activePlayerHandle(currentUser),
                        BotDifficulty.EASY,
                        guidedPractice = true
                    )
                    navController.navigate(Routes.SOLO_GAME) {
                        popUpTo(Routes.HOME)
                    }
                },
                onEnterOnlineMatch = { roomCode ->
                    navController.navigate(Routes.onlineGame(roomCode)) {
                        popUpTo(Routes.HOME)
                    }
                }
            )
        }

        composable(
            route = Routes.SOLO_GAME,
            enterTransition = { scaleIn(initialScale = 0.94f, animationSpec = tween(280)) + fadeIn(tween(260)) },
            popExitTransition = { fadeOut(tween(220)) }
        ) {
            GameTableScreen(
                viewModel = gameViewModel,
                preferences = preferences,
                localPhotoUrl = currentUser?.photoUrl,
                isNetworkOnline = isNetworkOnline,
                onSaveProgress = { navController.navigate(Routes.AUTH) },
                onToggleAllAudio = {
                    val enableAudio = !preferences.soundEnabled && !preferences.musicEnabled
                    container.updatePreferences {
                        it.copy(soundEnabled = enableAudio, musicEnabled = enableAudio)
                    }
                },
                onToggleCommentary = {
                    container.updatePreferences {
                        it.copy(commentaryEnabled = !it.commentaryEnabled)
                    }
                },
                onCommentary = { text, bypassCooldown ->
                    container.commentaryManager.speak(text, bypassCooldown, excited = bypassCooldown)
                },
                onPlayAgain = gameViewModel::replaySoloMatch,
                onSaveAndExit = {
                    gameViewModel.saveLocalMatchAndExit()
                    navController.popBackStack(Routes.HOME, inclusive = false)
                },
                onExitToMenu = {
                    gameViewModel.clearLocalMatchOnExit()
                    navController.popBackStack(Routes.HOME, inclusive = false)
                }
            )
        }

        composable(
            route = Routes.ONLINE_GAME,
            arguments = listOf(navArgument("roomCode") { type = NavType.StringType }),
            enterTransition = { scaleIn(initialScale = 0.94f, animationSpec = tween(280)) + fadeIn(tween(260)) },
            popExitTransition = { fadeOut(tween(220)) }
        ) { backStackEntry ->
            val roomCode = backStackEntry.arguments?.getString("roomCode").orEmpty()
            LaunchedEffect(roomCode) {
                if (roomCode.isNotBlank()) {
                    gameViewModel.attachToOnlineRoom(roomCode)
                }
            }
            val onlineMatch by gameViewModel.matchState.collectAsStateWithLifecycle()
            val isPublicTable by gameViewModel.isPublicTable.collectAsStateWithLifecycle()
            val isOnlineHost by gameViewModel.isOnlineHost.collectAsStateWithLifecycle()
            val playAgain = {
                onlineMatch?.let { match ->
                    val rounds = match.totalRounds
                    val route = if (isPublicTable) {
                        Routes.onlineLobby(
                            quick = true,
                            deals = rounds,
                            mode = if (match.config.teamMode) QuickMode.TEAM else QuickMode.INDIVIDUAL
                        )
                    } else {
                        val others = match.players.filter {
                            it.id != currentUser?.uid && !it.isBot && !it.isKickedForInactivity
                        }
                        Routes.onlineLobby(
                            quick = false,
                            deals = rounds,
                            create = true,
                            inviteFriend = others.joinToString(",") { it.id },
                            rematch = true
                        )
                    }
                    gameViewModel.leaveCurrentOnlineGame()
                    navController.navigate(route) { popUpTo(Routes.HOME) }
                }
                Unit
            }
            GameTableScreen(
                viewModel = gameViewModel,
                preferences = preferences,
                localPhotoUrl = currentUser?.photoUrl,
                isNetworkOnline = isNetworkOnline,
                isOnlineTable = true,
                // With friends only the host reopens the table, so everyone lands in the same room.
                onPlayAgain = playAgain.takeIf { isPublicTable || isOnlineHost },
                onOpenRecentPlayers = {
                    gameViewModel.leaveCurrentOnlineGame()
                    navController.navigate("friends/true") { popUpTo(Routes.HOME) }
                },
                onSaveProgress = { navController.navigate(Routes.AUTH) },
                onToggleAllAudio = {
                    val enableAudio = !preferences.soundEnabled && !preferences.musicEnabled
                    container.updatePreferences {
                        it.copy(soundEnabled = enableAudio, musicEnabled = enableAudio)
                    }
                },
                onToggleCommentary = {
                    container.updatePreferences {
                        it.copy(commentaryEnabled = !it.commentaryEnabled)
                    }
                },
                onCommentary = { text, bypassCooldown ->
                    container.commentaryManager.speak(text, bypassCooldown, excited = bypassCooldown)
                },
                onExitToMenu = {
                    gameViewModel.leaveCurrentOnlineGame()
                    navController.popBackStack(Routes.HOME, inclusive = false)
                }
            )
        }

        composable(Routes.LEADERBOARD) {
            val leaderboardViewModel: LeaderboardViewModel = viewModel(
                factory = LeaderboardViewModel.Factory(
                    authRepository = container.authRepository,
                    statsRepository = container.statsRepository
                )
            )
            LeaderboardScreen(
                viewModel = leaderboardViewModel,
                isFirebaseConfigured = authViewModel.isFirebaseConfigured,
                currentCountryCode = preferences.countryCode.takeIf { preferences.showCountryInOnline }.orEmpty(),
                currentDisplayName = preferences.activePlayerHandle(currentUser),
                currentAvatarIcon = preferences.avatarIcon,
                currentPhotoUrl = currentUser?.photoUrl,
                currentUseCustomAvatar = preferences.useCustomAvatar,
                onSignIn = { navController.navigate(Routes.AUTH) }
                    .takeIf { currentUser?.let { it.isGuest || !it.isCloudBacked } ?: true },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.PROFILE) {
            val profileViewModel: ProfileViewModel = viewModel(
                factory = ProfileViewModel.Factory(container.authRepository, container.statsRepository, context.applicationContext)
            )
            LaunchedEffect(profileViewModel) {
                profileViewModel.notices.collect { pushSnackbarHostState.showSnackbar(it) }
            }
            val profileUiState by profileViewModel.uiState.collectAsStateWithLifecycle()

            ProfileScreen(
                userProfile = currentUser,
                stats = profileUiState.stats,
                preferences = preferences,
                avatarCatalog = avatarCatalog,
                onUpdatePreferences = { container.updatePreferences(it) },
                onGoogleSignIn = authViewModel::signInWithGoogle,
                isFirebaseConfigured = authViewModel.isFirebaseConfigured,
                isAccountBusy = authIsBusy,
                accountStatusMessage = authStatusMessage,
                onOpenAccount = {
                    if (!navController.popBackStack(Routes.AUTH, inclusive = false)) {
                        navController.navigate(Routes.AUTH)
                    }
                },
                onOpenPlay = openPlay,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.STATS) {
            val profileViewModel: ProfileViewModel = viewModel(
                factory = ProfileViewModel.Factory(container.authRepository, container.statsRepository, context.applicationContext)
            )
            val profileUiState by profileViewModel.uiState.collectAsStateWithLifecycle()

            StatsScreen(
                stats = profileUiState.stats,
                history = profileUiState.history,
                onBack = { navController.popBackStack() },
                onPlayFirstMatch = {
                    gameViewModel.startSoloMatch(
                        3,
                        preferences.activePlayerHandle(currentUser),
                        BotDifficulty.EASY,
                        guidedPractice = true
                    )
                    navController.navigate(Routes.SOLO_GAME)
                }
            )
        }

        composable(Routes.AUTH) {
            val uid = currentUser?.uid ?: "local_guest"
            val statsFlow = remember(container.statsRepository, uid) {
                container.statsRepository.observeLocalStats(uid)
            }
            val stats by statsFlow.collectAsStateWithLifecycle(initialValue = null)

            AuthScreen(
                viewModel = authViewModel,
                isWelcomeMode = false,
                googleSignInEnabled = googleSignInEnabled,
                playGamesSignInEnabled = playGamesSignInEnabled,
                onSignOut = signOut,
                preferences = preferences,
                avatarCatalog = avatarCatalog,
                unlockedAvatars = stats?.takeIf { it.uid == uid }?.unlockedAvatars.orEmpty(),
                experiencePoints = stats?.takeIf { it.uid == uid }?.experiencePoints ?: 0,
                onUpdatePreferences = container::updatePreferences,
                onAccountDeleted = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.HOME) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onOpenPlay = openPlay,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.RULES) {
            RulesScreen(
                onBack = { navController.popBackStack() },
                onPlayPracticeMatch = {
                    gameViewModel.startSoloMatch(
                        3,
                        preferences.activePlayerHandle(currentUser),
                        BotDifficulty.EASY,
                        guidedPractice = true
                    )
                    navController.navigate(Routes.SOLO_GAME) {
                        popUpTo(Routes.HOME)
                    }
                }
            )
        }
        composable(Routes.TRICK_SCHOOL) {
            val trickSchoolViewModel: TrickSchoolViewModel = viewModel(
                factory = TrickSchoolViewModel.Factory(container.authRepository, container.statsRepository, container.notificationInbox, context.applicationContext)
            )
            val completedLessons by trickSchoolViewModel.completedLessons.collectAsStateWithLifecycle()
            TrickSchoolScreen(
                completedLessons = completedLessons,
                onCompleteLesson = trickSchoolViewModel::completeLesson,
                onBack = { navController.popBackStack() },
                onGoToPlay = {
                    container.localStorage.markFirstPlayFlowCompleted()
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.FIRST_PLAY) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                vibrateEnabled = preferences.vibrateEnabled,
                soundEffectsManager = container.soundEffectsManager
            )
        }

        composable(Routes.NOTIFICATIONS) {
            NotificationsScreen(
                notifications = notifications,
                notificationsEnabled = preferences.notificationsEnabled,
                onToggleNotifications = { enabled ->
                    container.updatePreferences { it.copy(notificationsEnabled = enabled) }
                },
                friendInvitesEnabled = preferences.friendInvitesEnabled,
                onToggleFriendInvites = { enabled -> container.updatePreferences { it.copy(friendInvitesEnabled = enabled) } },
                onMarkRead = notificationViewModel::markAsRead,
                onMarkAllRead = notificationViewModel::markAllRead,
                onDismissNotification = notificationViewModel::dismiss,
                onClearAll = notificationViewModel::clearAll,
                onOpenInviteRoom = { roomCode, host ->
                    navController.navigate(Routes.onlineLobby(quick = false, inviteCode = roomCode, inviteHost = host))
                },
                onOpenRewards = { navController.navigate(Routes.PROFILE) },
                onCreateInviteRoom = {
                    navController.navigate(Routes.onlineLobby(quick = false, deals = 3, create = true))
                },
                onBack = { navController.popBackStack() }
            )
        }
        }

        SnackbarHost(
            hostState = pushSnackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }

    authLoadingMessage
        ?.takeUnless { it == R.string.auth_signing_in || it == R.string.auth_signing_out }
        ?.let { message ->
            BlockingLoadingDialog(message = stringResource(message))
        }

    AppUpdateDialog(
        status = updateStatus,
        onDismissOptional = { versionCode ->
            container.remoteConfigManager.dismissOptionalUpdate(versionCode)
        }
    )
}
