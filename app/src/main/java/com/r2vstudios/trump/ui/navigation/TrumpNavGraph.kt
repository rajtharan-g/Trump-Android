package com.r2vstudios.trump.ui.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.r2vstudios.trump.data.firebase.FirebaseAvailability
import com.r2vstudios.trump.domain.model.PlayerStats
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
import com.r2vstudios.trump.ui.screens.profile.ProfileScreen
import com.r2vstudios.trump.ui.screens.rules.RulesScreen
import kotlinx.coroutines.launch

private object Routes {
    const val WELCOME_AUTH = "welcome_auth"
    const val HOME = "home"
    const val ONLINE_LOBBY = "online_lobby/{quick}?inviteCode={inviteCode}&deals={deals}&create={create}"
    const val ONLINE_GAME = "online_game/{roomCode}"
    const val SOLO_GAME = "solo_game"
    const val LEADERBOARD = "leaderboard"
    const val PROFILE = "profile"
    const val AUTH = "auth"
    const val RULES = "rules"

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
            soundEffects = container.soundEffectsManager
        )
    )

    var hasCompletedWelcome by remember {
        mutableStateOf(container.authRepository.hasSignedInUser())
    }
    val startDestination = remember {
        if (hasCompletedWelcome) Routes.HOME else Routes.WELCOME_AUTH
    }

    LaunchedEffect(pendingInviteRoomCode, hasCompletedWelcome) {
        if (!hasCompletedWelcome) return@LaunchedEffect
        val inviteCode = pendingInviteRoomCode ?: return@LaunchedEffect
        onInviteConsumed()
        gameViewModel.leaveCurrentOnlineGame()
        navController.navigate(Routes.onlineLobby(quick = false, inviteCode = inviteCode)) {
            popUpTo(Routes.HOME) { inclusive = false }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.WELCOME_AUTH) {
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.Factory(container.authRepository, container.statsRepository)
            )
            AuthScreen(
                viewModel = authViewModel,
                isWelcomeMode = true,
                onSignedInContinue = {
                    hasCompletedWelcome = true
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.WELCOME_AUTH) { inclusive = true }
                    }
                },
                onBack = {}
            )
        }

        composable(Routes.HOME) {
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
                onResult = {}
            )
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !NotificationHelper.hasNotificationPermission(context)
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            val onlinePlayersCount by container.onlineMatchRepository
                .observeOnlinePlayersCount(currentUser?.uid)
                .collectAsState(initial = 0)

            HomeScreen(
                userProfile = currentUser,
                preferences = preferences,
                onlinePlayersCount = onlinePlayersCount,
                onUpdatePreferences = { container.updatePreferences(it) },
                onSaveDisplayName = { newName ->
                    scope.launch {
                        container.authRepository.updateDisplayName(newName).onSuccess { updated ->
                            container.statsRepository.syncDisplayName(updated.uid, updated.displayName)
                        }
                    }
                },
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
                onOpenAccount = { navController.navigate(Routes.AUTH) },
                onSignOut = {
                    scope.launch {
                        container.authRepository.signOut()
                        hasCompletedWelcome = false
                        navController.navigate(Routes.WELCOME_AUTH) {
                            popUpTo(0) { inclusive = true }
                        }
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
            val lobbyViewModel: OnlineLobbyViewModel = viewModel(
                factory = OnlineLobbyViewModel.Factory(
                    authRepository = container.authRepository,
                    onlineMatchRepository = container.onlineMatchRepository
                )
            )
            OnlineLobbyScreen(
                viewModel = lobbyViewModel,
                autoQuickMatch = quick,
                autoCreateRoom = create,
                autoJoinCode = inviteCode,
                initialDeals = rounds,
                onBack = { navController.popBackStack() },
                onEnterOnlineMatch = { roomCode ->
                    navController.navigate(Routes.onlineGame(roomCode)) {
                        popUpTo(Routes.HOME)
                    }
                }
            )
        }

        composable(Routes.SOLO_GAME) {
            GameTableScreen(
                viewModel = gameViewModel,
                preferences = preferences,
                localPhotoUrl = currentUser?.photoUrl,
                onExitToMenu = {
                    gameViewModel.leaveCurrentOnlineGame()
                    navController.popBackStack(Routes.HOME, inclusive = false)
                }
            )
        }

        composable(
            route = Routes.ONLINE_GAME,
            arguments = listOf(navArgument("roomCode") { type = NavType.StringType })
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
                onBack = { navController.popBackStack() },
                onEditAccount = { navController.navigate(Routes.AUTH) }
            )
        }

        composable(Routes.AUTH) {
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.Factory(container.authRepository, container.statsRepository)
            )
            LaunchedEffect(currentUser) {
                if (currentUser == null && container.authRepository.isFirebaseConfigured) {
                    hasCompletedWelcome = false
                    navController.navigate(Routes.WELCOME_AUTH) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            AuthScreen(
                viewModel = authViewModel,
                isWelcomeMode = false,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.RULES) {
            RulesScreen(onBack = { navController.popBackStack() })
        }
    }

    AppUpdateDialog(
        status = updateStatus,
        onDismissOptional = { versionCode ->
            container.remoteConfigManager.dismissOptionalUpdate(versionCode)
        }
    )
}
