package com.r2vstudios.trump.ui.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.r2vstudios.trump.data.firebase.FirebaseAvailability
import com.r2vstudios.trump.domain.model.BotDifficulty
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.notifications.NotificationCategory
import com.r2vstudios.trump.notifications.NotificationHelper
import com.r2vstudios.trump.ui.AppContainer
import com.r2vstudios.trump.ui.components.AppUpdateDialog
import com.r2vstudios.trump.ui.screens.auth.AuthScreen
import com.r2vstudios.trump.ui.screens.auth.AuthViewModel
import com.r2vstudios.trump.ui.screens.game.GameTableScreen
import com.r2vstudios.trump.ui.screens.game.GameViewModel
import com.r2vstudios.trump.ui.screens.home.HomeScreen
import com.r2vstudios.trump.ui.screens.leaderboard.LeaderboardScreen
import com.r2vstudios.trump.ui.screens.leaderboard.LeaderboardViewModel
import com.r2vstudios.trump.ui.screens.lobby.OnlineLobbyScreen
import com.r2vstudios.trump.ui.screens.lobby.OnlineLobbyViewModel
import com.r2vstudios.trump.ui.screens.notifications.NotificationsScreen
import com.r2vstudios.trump.ui.screens.onboarding.FirstPlayScreen
import com.r2vstudios.trump.ui.screens.profile.ProfileScreen
import com.r2vstudios.trump.ui.screens.rules.RulesScreen
import com.r2vstudios.trump.ui.screens.rules.TrickSchoolScreen
import com.r2vstudios.trump.ui.screens.splash.SplashScreen
import kotlinx.coroutines.launch

private object Routes {
    const val SPLASH = "splash"
    const val WELCOME_AUTH = "welcome_auth"
    const val FIRST_PLAY = "first_play"
    const val HOME = "home"
    const val ONLINE_LOBBY = "online_lobby/{quick}?inviteCode={inviteCode}&deals={deals}&create={create}"
    const val ONLINE_GAME = "online_game/{roomCode}"
    const val SOLO_GAME = "solo_game"
    const val LEADERBOARD = "leaderboard"
    const val PROFILE = "profile"
    const val NOTIFICATIONS = "notifications"
    const val AUTH = "auth"
    const val RULES = "rules"
    const val TRICK_SCHOOL = "trick_school"

    fun onlineLobby(
        quick: Boolean,
        inviteCode: String = "",
        deals: Int = 3,
        create: Boolean = false
    ) = "online_lobby/$quick?inviteCode=$inviteCode&deals=$deals&create=$create"

    fun onlineGame(roomCode: String) = "online_game/$roomCode"
}

@Composable
fun TrumpNavGraph(
    container: AppContainer,
    pendingInviteRoomCode: String? = null,
    onInviteConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val currentUser by container.authRepository.currentUser.collectAsState(initial = null)
    val preferences by container.appPreferences.collectAsState()
    val notifications by container.notificationInbox.notifications.collectAsState()
    val isNetworkOnline by container.isNetworkOnline.collectAsState()
    val updateStatus by container.remoteConfigManager.updateStatus.collectAsState()

    LaunchedEffect(Unit) {
        container.remoteConfigManager.initializeAndFetch()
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
            localStorage = container.localStorage
        )
    )

    LaunchedEffect(isNetworkOnline) {
        if (isNetworkOnline) {
            gameViewModel.onNetworkRestored()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val latestUid by rememberUpdatedState(currentUser?.uid ?: "local_guest")
    DisposableEffect(lifecycleOwner, gameViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    NotificationHelper.isAppInForeground = false
                    gameViewModel.onAppBackgrounded()
                    val pending = gameViewModel.pendingLocalMatch.value
                    val stats = container.localStorage.getPlayerStats(latestUid)
                    NotificationHelper.scheduleBackgroundReminderIfNeeded(
                        context = context,
                        pendingMatchSummary = pending?.let { "Round ${it.currentRound}/${it.totalRounds}" },
                        dailyStreakDays = stats?.currentDailyStreak ?: 0
                    )
                }
                Lifecycle.Event.ON_START -> {
                    NotificationHelper.isAppInForeground = true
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
            val firstPlayStats by container.statsRepository.observeLocalStats(currentUser?.uid ?: "local_guest")
                .collectAsStateWithLifecycle(initialValue = PlayerStats(uid = currentUser?.uid ?: "local_guest", displayName = currentUser?.displayName ?: "Player"))
            FirstPlayScreen(
                completedLessons = firstPlayStats.completedLessons.size,
                onLearnBasics = { navController.navigate(Routes.TRICK_SCHOOL) },
                onGuidedPractice = {
                    container.localStorage.markFirstPlayFlowCompleted()
                    gameViewModel.startSoloMatch(3, currentUser?.displayName ?: "You", BotDifficulty.EASY, guidedPractice = true)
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
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.Factory(container.authRepository, container.statsRepository)
            )
            AuthScreen(
                viewModel = authViewModel,
                isWelcomeMode = true,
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

        composable(Routes.HOME) {
            val onlinePlayersCount by container.onlineMatchRepository
                .observeOnlinePlayersCount(currentUser?.uid)
                .collectAsStateWithLifecycle(initialValue = 0)
            val pendingLocalMatch by gameViewModel.pendingLocalMatch.collectAsState()
            val homeStats by container.statsRepository
                .observeLocalStats(currentUser?.uid ?: "local_guest")
                .collectAsStateWithLifecycle(
                    initialValue = PlayerStats(
                        uid = currentUser?.uid ?: "local_guest",
                        displayName = currentUser?.displayName ?: "Player"
                    )
                )

            HomeScreen(
                userProfile = currentUser,
                preferences = preferences,
                gamesPlayed = homeStats.gamesPlayed,
                playerStats = homeStats,
                onlinePlayersCount = onlinePlayersCount,
                isNetworkOnline = isNetworkOnline,
                pendingLocalMatch = pendingLocalMatch,
                onResumeLocalMatch = {
                    if (gameViewModel.resumeSavedLocalMatch()) {
                        navController.navigate(Routes.SOLO_GAME)
                    }
                },
                onDiscardLocalMatch = { gameViewModel.discardSavedLocalMatch() },
                onUpdatePreferences = { container.updatePreferences(it) },
                onQuickMatch = { rounds -> navController.navigate(Routes.onlineLobby(quick = true, deals = rounds)) },
                onPrivateRoom = { rounds -> navController.navigate(Routes.onlineLobby(quick = false, deals = rounds, create = true)) },
                onJoinRoomCode = { code -> navController.navigate(Routes.onlineLobby(quick = false, inviteCode = code)) },
                onSoloMatch = { rounds, difficulty ->
                    gameViewModel.startSoloMatch(rounds, currentUser?.displayName ?: "You", difficulty)
                    navController.navigate(Routes.SOLO_GAME)
                },
                onOpenLeaderboard = { navController.navigate(Routes.LEADERBOARD) },
                onOpenFullProfile = { navController.navigate(Routes.PROFILE) },
                onOpenRules = { navController.navigate(Routes.RULES) },
                onOpenTrickSchool = { navController.navigate(Routes.TRICK_SCHOOL) },
                onPlayPracticeMatch = {
                    gameViewModel.startSoloMatch(
                        3,
                        currentUser?.displayName ?: "You",
                        BotDifficulty.EASY,
                        guidedPractice = true
                    )
                    navController.navigate(Routes.SOLO_GAME)
                },
                onPracticeOffline = { rounds ->
                    gameViewModel.startSoloMatch(
                        rounds,
                        currentUser?.displayName ?: "You",
                        BotDifficulty.EASY,
                        guidedPractice = true
                    )
                    navController.navigate(Routes.SOLO_GAME)
                },
                unreadNotificationsCount = notifications.count { !it.isRead },
                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onOpenAccount = { navController.navigate(Routes.AUTH) },
                onSignOut = {
                    scope.launch {
                        container.authRepository.signOut()
                    }
                }
            )
        }

        composable(
            route = Routes.ONLINE_LOBBY,
            arguments = listOf(
                navArgument("quick") { type = NavType.BoolType },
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
            )
        ) { backStackEntry ->
            val quick = backStackEntry.arguments?.getBoolean("quick") ?: false
            val inviteCode = backStackEntry.arguments?.getString("inviteCode").orEmpty()
            val rounds = backStackEntry.arguments?.getInt("deals") ?: 3
            val create = backStackEntry.arguments?.getBoolean("create") ?: false
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
                onResult = {}
            )
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    preferences.notificationsEnabled &&
                    !NotificationHelper.hasNotificationPermission(context) &&
                    !container.localStorage.hasPromptedNotificationPermission()
                ) {
                    container.localStorage.markPromptedNotificationPermission()
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            val lobbyViewModel: OnlineLobbyViewModel = viewModel(
                factory = OnlineLobbyViewModel.Factory(
                    authRepository = container.authRepository,
                    onlineMatchRepository = container.onlineMatchRepository,
                    appPreferences = container.appPreferences,
                    appContext = context.applicationContext
                )
            )
            OnlineLobbyScreen(
                viewModel = lobbyViewModel,
                autoQuickMatch = quick,
                autoCreateRoom = create,
                autoJoinCode = inviteCode,
                initialDeals = rounds,
                isNetworkOnline = isNetworkOnline,
                onBack = { navController.popBackStack() },
                onPracticeOffline = { rounds ->
                    gameViewModel.startSoloMatch(
                        rounds,
                        currentUser?.displayName ?: "You",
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
                onExitToMenu = {
                    gameViewModel.leaveCurrentOnlineGame()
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
            GameTableScreen(
                viewModel = gameViewModel,
                preferences = preferences,
                localPhotoUrl = currentUser?.photoUrl,
                isNetworkOnline = isNetworkOnline,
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
                isFirebaseConfigured = container.authRepository.isFirebaseConfigured,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.PROFILE) {
            val uid = currentUser?.uid ?: "local_guest"
            val stats by container.statsRepository
                .observeLocalStats(uid)
                .collectAsState(initial = PlayerStats(uid = uid, displayName = currentUser?.displayName ?: "Player 1"))
            val history by container.statsRepository
                .observeMatchHistory()
                .collectAsState(initial = emptyList())

            ProfileScreen(
                userProfile = currentUser,
                stats = stats,
                history = history,
                preferences = preferences,
                onUpdatePreferences = { container.updatePreferences(it) },
                onSaveDisplayName = { newName ->
                    scope.launch {
                        container.authRepository.updateDisplayName(newName)
                            .onSuccess { updated ->
                                container.statsRepository.syncDisplayName(updated.uid, updated.displayName)
                            }
                            .onFailure {
                                container.statsRepository.syncDisplayName(uid, newName)
                            }
                    }
                },
                onBack = { navController.popBackStack() },
                onEditAccount = { navController.navigate(Routes.AUTH) },
                onPlayFirstMatch = {
                    gameViewModel.startSoloMatch(
                        3,
                        currentUser?.displayName ?: "You",
                        BotDifficulty.EASY,
                        guidedPractice = true
                    )
                    navController.navigate(Routes.SOLO_GAME)
                }
            )
        }

        composable(Routes.AUTH) {
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.Factory(container.authRepository, container.statsRepository)
            )
            AuthScreen(
                viewModel = authViewModel,
                isWelcomeMode = false,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.RULES) {
            RulesScreen(
                onBack = { navController.popBackStack() },
                onPlayPracticeMatch = {
                    gameViewModel.startSoloMatch(
                        3,
                        currentUser?.displayName ?: "You",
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
            val schoolStats by container.statsRepository.observeLocalStats(currentUser?.uid ?: "local_guest")
                .collectAsStateWithLifecycle(initialValue = PlayerStats(uid = currentUser?.uid ?: "local_guest", displayName = currentUser?.displayName ?: "Player"))
            TrickSchoolScreen(
                completedLessons = schoolStats.completedLessons,
                onCompleteLesson = { lesson ->
                    scope.launch {
                        val unlockedNew = container.statsRepository.completeTrickSchoolLesson(
                            currentUser?.uid ?: "local_guest", currentUser?.displayName ?: "Player", lesson
                        )
                        if (unlockedNew) {
                            val updatedSet = schoolStats.completedLessons + lesson
                            if (updatedSet == setOf("follow_suit", "use_trump", "make_bid")) {
                                container.notificationInbox.recordInAppEvent(
                                    title = "Trick School Graduate",
                                    body = "All 3 lessons complete — Cobra character & Onyx card back unlocked in your Collection.",
                                    category = NotificationCategory.REWARD
                                )
                            }
                        }
                    }
                    true
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.NOTIFICATIONS) {
            NotificationsScreen(
                notifications = notifications,
                notificationsEnabled = preferences.notificationsEnabled,
                onToggleNotifications = { enabled ->
                    container.updatePreferences { it.copy(notificationsEnabled = enabled) }
                },
                onMarkRead = { id -> container.notificationInbox.markAsRead(id) },
                onMarkAllRead = { container.notificationInbox.markAllRead() },
                onDismissNotification = { id -> container.notificationInbox.dismiss(id) },
                onClearAll = { container.notificationInbox.clearAll() },
                onOpenInviteRoom = { roomCode ->
                    navController.navigate(Routes.onlineLobby(quick = false, inviteCode = roomCode))
                },
                onBack = { navController.popBackStack() }
            )
        }
    }

    AppUpdateDialog(
        status = updateStatus,
        onDismissOptional = { versionCode ->
            container.remoteConfigManager.dismissOptionalUpdate(versionCode)
        }
    )
}
