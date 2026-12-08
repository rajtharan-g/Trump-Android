package com.r2vstudios.trump.ui.screens.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.domain.model.BotDifficulty
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.ui.screens.auth.GoogleSignInResult
import com.r2vstudios.trump.ui.screens.leaderboard.LeaderboardScreen
import com.r2vstudios.trump.ui.screens.leaderboard.LeaderboardViewModel
import com.r2vstudios.trump.ui.screens.profile.ProfileScreen

private enum class HomeHubDestination {
    PLAY,
    RANKS,
    PROFILE
}

@Composable
fun HomeHubScreen(
    userProfile: UserProfile?,
    preferences: AppPreferences,
    gamesPlayed: Int,
    homePlayerStats: PlayerStats?,
    profileStats: PlayerStats,
    onlinePlayersCount: Int,
    isNetworkOnline: Boolean,
    pendingLocalMatch: MatchState?,
    unreadNotificationsCount: Int,
    mailCount: Int,
    leaderboardViewModel: LeaderboardViewModel,
    isFirebaseConfigured: Boolean,
    isAccountBusy: Boolean,
    accountStatusMessage: String?,
    onGoogleSignIn: (GoogleSignInResult) -> Unit,
    onResumeLocalMatch: () -> Unit,
    onDiscardLocalMatch: () -> Unit,
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onSaveDisplayName: (String) -> Unit,
    onQuickMatch: (Int) -> Unit,
    onPrivateRoom: (Int) -> Unit,
    onJoinRoomCode: (String) -> Unit,
    onSoloMatch: (Int, BotDifficulty) -> Unit,
    onOpenStats: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenTrickSchool: () -> Unit,
    onPlayPracticeMatch: () -> Unit,
    onPracticeOffline: (Int) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMail: () -> Unit,
    onOpenAccount: () -> Unit,
    hasDismissedFirstRoundSpotlight: Boolean,
    onDismissFirstRoundSpotlight: () -> Unit,
    onSignOut: () -> Unit
) {
    var destination by rememberSaveable { mutableStateOf(HomeHubDestination.PLAY) }

    BackHandler(enabled = destination != HomeHubDestination.PLAY) {
        destination = HomeHubDestination.PLAY
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(
            targetState = destination,
            animationSpec = tween(180),
            label = "homeHubDestination"
        ) { currentDestination ->
            when (currentDestination) {
                HomeHubDestination.PLAY -> HomeScreen(
                    userProfile = userProfile,
                    preferences = preferences,
                    gamesPlayed = gamesPlayed,
                    playerStats = homePlayerStats,
                    onlinePlayersCount = onlinePlayersCount,
                    isNetworkOnline = isNetworkOnline,
                    pendingLocalMatch = pendingLocalMatch,
                    onResumeLocalMatch = onResumeLocalMatch,
                    onDiscardLocalMatch = onDiscardLocalMatch,
                    onUpdatePreferences = onUpdatePreferences,
                    onQuickMatch = onQuickMatch,
                    onPrivateRoom = onPrivateRoom,
                    onJoinRoomCode = onJoinRoomCode,
                    onSoloMatch = onSoloMatch,
                    onOpenLeaderboard = { destination = HomeHubDestination.RANKS },
                    onOpenFullProfile = { destination = HomeHubDestination.PROFILE },
                    onOpenStats = onOpenStats,
                    onOpenRules = onOpenRules,
                    onOpenTrickSchool = onOpenTrickSchool,
                    onPlayPracticeMatch = onPlayPracticeMatch,
                    onPracticeOffline = onPracticeOffline,
                    unreadNotificationsCount = unreadNotificationsCount,
                    applyNavigationBarPadding = true,
                    hasDismissedFirstRoundSpotlight = hasDismissedFirstRoundSpotlight,
                    onDismissFirstRoundSpotlight = onDismissFirstRoundSpotlight,
                    onOpenNotifications = onOpenNotifications,
                    onOpenAccount = onOpenAccount,
                    isFirebaseConfigured = isFirebaseConfigured,
                    isAccountBusy = isAccountBusy,
                    accountStatusMessage = accountStatusMessage,
                    onGoogleSignIn = onGoogleSignIn,
                    onSignOut = onSignOut
                )

                HomeHubDestination.RANKS -> LeaderboardScreen(
                    viewModel = leaderboardViewModel,
                    isFirebaseConfigured = isFirebaseConfigured,
                    showBackButton = true,
                    applyNavigationBarPadding = true,
                    onBack = { destination = HomeHubDestination.PLAY }
                )

                HomeHubDestination.PROFILE -> ProfileScreen(
                    userProfile = userProfile,
                    stats = profileStats,
                    preferences = preferences,
                    onUpdatePreferences = onUpdatePreferences,
                    onSaveDisplayName = onSaveDisplayName,
                    onPlayPracticeMatch = onPlayPracticeMatch,
                    showBackButton = true,
                    applyNavigationBarPadding = true,
                    unreadNotificationsCount = unreadNotificationsCount,
                    mailCount = mailCount,
                    onOpenNotifications = onOpenNotifications,
                    onOpenMail = onOpenMail,
                    onBack = { destination = HomeHubDestination.PLAY }
                )
            }
        }
    }
}
