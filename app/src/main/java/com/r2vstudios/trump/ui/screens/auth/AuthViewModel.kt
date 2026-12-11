package com.r2vstudios.trump.ui.screens.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.r2vstudios.trump.data.firebase.AppErrorHandler
import com.r2vstudios.trump.data.local.LocalStorage
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.domain.repository.ProviderReauthentication
import com.r2vstudios.trump.domain.repository.StatsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val statsRepository: StatsRepository? = null,
    private val appContext: Context? = null
) : ViewModel() {

    val isFirebaseConfigured: Boolean
        get() = authRepository.isFirebaseConfigured

    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.currentUser.collectLatest { _currentUser.value = it }
        }
    }

    fun updateGuestOrDisplayName(name: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            val result = if (_currentUser.value == null) {
                authRepository.signInAsGuest(name)
            } else {
                authRepository.updateDisplayName(name)
            }
            result
                .onSuccess {
                    statsRepository?.syncDisplayName(it.uid, it.displayName)
                    _statusMessage.value = "Saved player name: ${it.displayName}"
                }
                .onFailure { _statusMessage.value = errorText("guest_sign_in", it) }
            _isBusy.value = false
        }
    }

    fun signInWithGoogle(result: GoogleSignInResult) {
        viewModelScope.launch {
            val previousUser = _currentUser.value
            _isBusy.value = true
            _statusMessage.value = null
            authRepository.signInWithGoogleIdToken(
                idToken = result.idToken,
                preferredName = result.displayName,
                preferredPhotoUrl = result.photoUrl
            )
                .onSuccess {
                    _currentUser.value = it
                    updateSuggestedPlayerHandle(it, result.displayName, preferPlayGames = false)
                    val earnedClubStar = syncSignedInProgress(previousUser, it, grantGoogleReward = true)
                    if (_statusMessage.value == null) {
                        _statusMessage.value = if (earnedClubStar) {
                            "Progress saved! You unlocked the ✨ Club Star avatar."
                        } else if (previousUser?.let { previous -> previous.uid == it.uid && !previous.isGuest } == true) {
                            "Google connected to your account."
                        } else {
                            "Signed in with Google as ${it.displayName}"
                        }
                    }
                }
                .onFailure { _statusMessage.value = errorText("google_sign_in", it) }
            _isBusy.value = false
        }
    }

    fun signInWithPlayGames(result: PlayGamesSignInResult) {
        viewModelScope.launch {
            val previousUser = _currentUser.value
            _isBusy.value = true
            _statusMessage.value = null
            authRepository.signInWithPlayGamesAuthCode(
                serverAuthCode = result.serverAuthCode,
                preferredName = result.displayName,
                preferredPhotoUrl = result.photoUrl
            )
                .onSuccess {
                    _currentUser.value = it
                    updateSuggestedPlayerHandle(it, result.displayName, preferPlayGames = true)
                    syncSignedInProgress(previousUser, it)
                    if (_statusMessage.value == null) {
                        _statusMessage.value = if (previousUser?.let { previous -> previous.uid == it.uid && !previous.isGuest } == true) {
                            "Play Games connected to your account."
                        } else {
                            "Signed in with Play Games as ${it.displayName}"
                        }
                    }
                }
                .onFailure { _statusMessage.value = errorText("play_games_sign_in", it) }
            _isBusy.value = false
        }
    }

    fun unlinkProvider(providerId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            authRepository.unlinkAuthProvider(providerId)
                .onSuccess {
                    _currentUser.value = it
                    _statusMessage.value = when (providerId) {
                        "google.com" -> "Google disconnected."
                        "playgames.google.com" -> "Play Games disconnected."
                        else -> "Sign-in method disconnected."
                    }
                }
                .onFailure { _statusMessage.value = errorText("unlink_provider", it) }
            _isBusy.value = false
        }
    }

    private suspend fun syncSignedInProgress(
        previousUser: UserProfile?,
        signedInUser: UserProfile,
        grantGoogleReward: Boolean = false
    ): Boolean {
        val stats = statsRepository ?: return false
        return runCatching {
            if (previousUser?.isGuest != false && !signedInUser.isGuest) {
                val localGuestUid = "local_guest"
                val guestUid = previousUser?.uid ?: localGuestUid
                val localGuestProgress = appContext?.let { LocalStorage(it).getPlayerStats(localGuestUid) }
                if (localGuestProgress != null && localGuestUid != guestUid) {
                    stats.mergeGuestProgress(localGuestUid, signedInUser.uid, signedInUser.displayName)
                }
                if (guestUid != signedInUser.uid && (previousUser != null || localGuestProgress != null)) {
                    stats.mergeGuestProgress(guestUid, signedInUser.uid, signedInUser.displayName)
                }
            }
            stats.syncDisplayName(signedInUser.uid, signedInUser.displayName)
            val earnedClubStar = grantGoogleReward &&
                !signedInUser.isGuest &&
                stats.grantAccountLinkReward(signedInUser.uid, signedInUser.displayName, "✨")
            stats.syncAccountProgress(signedInUser.uid)
            earnedClubStar
        }.onFailure { error ->
            appContext?.let { AppErrorHandler.reportUnexpected(it, "link_account_progress", error) }
            _statusMessage.value = "Signed in. Your progress is saved on this device and will sync when available."
        }.getOrDefault(false)
    }

    private suspend fun updateSuggestedPlayerHandle(
        user: UserProfile,
        signInDisplayName: String?,
        preferPlayGames: Boolean
    ) {
        val context = appContext ?: return
        val storage = LocalStorage(context)
        val preferences = storage.getAppPreferences()
        if (preferences.playerHandleCustom) return

        val playGamesName = user.authProviderLabels["playgames.google.com"]
            ?.takeIf { it.isNotBlank() }
            ?: signInDisplayName?.takeIf { preferPlayGames && it.isNotBlank() }
        val googleName = signInDisplayName?.takeIf { !preferPlayGames && it.isNotBlank() }
            ?: user.displayName.takeIf {
                "google.com" in user.authProviderIds && it.isNotBlank() && !it.equals("Player", ignoreCase = true)
            }
        val suggestedName = (playGamesName ?: googleName)
            ?.replace(Regex("[^a-zA-Z0-9_]"), "")
            ?.take(16)
            ?.takeIf { it.length >= 3 }
            ?: "Player"

        storage.saveAppPreferences(preferences.copy(playerHandle = suggestedName, playerHandleCustom = false))
    }

    fun showStatusMessage(message: String) {
        _statusMessage.value = message
    }

    fun showStatusError(operation: String, error: Throwable) {
        _statusMessage.value = errorText(operation, error)
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _statusMessage.value = "Signed out."
        }
    }

    fun deleteAccount(
        reauthenticate: suspend (Set<String>) -> ProviderReauthentication,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            val current = _currentUser.value
            val uid = current?.uid ?: "local_guest"
            var dataRemoved = false
            var deletionCompleted = false
            runCatching {
                if (statsRepository != null) {
                    statsRepository.deleteUserData(uid)
                    dataRemoved = true
                }
                if (current != null) authRepository.deleteAccount(reauthenticate).getOrThrow()
                appContext?.let { context ->
                    if (authRepository.isFirebaseConfigured) {
                        LocalStorage(context).saveCurrentProfile(null)
                    }
                    context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                }
            }.onSuccess {
                deletionCompleted = true
                _statusMessage.value = if (current == null || current.isGuest) {
                    "Guest data cleared."
                } else {
                    "Account and data deleted."
                }
            }.onFailure { error ->
                _statusMessage.value = if (dataRemoved) {
                    appContext?.let { AppErrorHandler.reportUnexpected(it, "delete_account_auth", error) }
                    "Your saved data was removed, but the account still exists. Sign in again and retry deletion."
                } else errorText("delete_account", error)
            }
            if (deletionCompleted) onSuccess()
            _isBusy.value = false
        }
    }

    private fun errorText(operation: String, error: Throwable): String {
        error.message
            ?.takeIf { it.contains("already connected to a different Trump account", ignoreCase = true) }
            ?.let { return it }
        return appContext?.let { AppErrorHandler.message(it, operation, error) }
            ?: "Something went wrong. Please try again."
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val statsRepository: StatsRepository? = null,
        private val appContext: Context? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository, statsRepository, appContext) as T
        }
    }
}
