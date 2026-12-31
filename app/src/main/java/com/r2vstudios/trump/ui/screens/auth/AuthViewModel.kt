package com.r2vstudios.trump.ui.screens.auth

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.r2vstudios.trump.R
import com.r2vstudios.trump.data.firebase.AppErrorHandler
import com.r2vstudios.trump.data.local.LocalStorage
import com.r2vstudios.trump.data.local.activePlayerHandle
import com.r2vstudios.trump.data.local.formatPlayerDisplayName
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.domain.repository.ProviderReauthentication
import com.r2vstudios.trump.domain.repository.StatsRepository
import kotlinx.coroutines.CancellationException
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

    private val _loadingMessage = MutableStateFlow<Int?>(null)
    val loadingMessage: StateFlow<Int?> = _loadingMessage.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.currentUser.collectLatest { _currentUser.value = it }
        }
    }

    fun updateGuestOrDisplayName(name: String) {
        runAccountAction(R.string.auth_saving_player_name, "guest_sign_in") {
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
        }
    }

    fun signInWithGoogle(result: GoogleSignInResult) {
        runAccountAction(R.string.auth_signing_in, "google_sign_in") {
            val previousUser = _currentUser.value
            val playerName = resolveSharedPlayerName(previousUser, result.displayName)
            authRepository.signInWithGoogleIdToken(
                idToken = result.idToken,
                preferredName = playerName,
                preferredPhotoUrl = result.photoUrl
            )
                .onSuccess {
                    _currentUser.value = it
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
        }
    }

    fun signInWithPlayGames(result: PlayGamesSignInResult) {
        runAccountAction(R.string.auth_signing_in, "play_games_sign_in") {
            val previousUser = _currentUser.value
            val playerName = resolveSharedPlayerName(previousUser, result.displayName)
            authRepository.signInWithPlayGamesAuthCode(
                serverAuthCode = result.serverAuthCode,
                preferredName = playerName,
                preferredPhotoUrl = result.photoUrl
            )
                .onSuccess {
                    _currentUser.value = it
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
        }
    }

    fun unlinkProvider(providerId: String) {
        runAccountAction(R.string.auth_disconnecting_provider, "unlink_provider") {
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

    private suspend fun resolveSharedPlayerName(user: UserProfile?, providerName: String?): String? {
        val providerDisplayName = providerName?.trim()?.takeIf { it.isNotBlank() }?.let(::formatPlayerDisplayName)
        val nonGuestAccountName = user?.takeIf { !it.isGuest }?.displayName
            ?.trim()
            ?.takeIf { it.isNotBlank() && !it.equals("Player", ignoreCase = true) }
            ?.let(::formatPlayerDisplayName)
        val context = appContext ?: return providerDisplayName ?: nonGuestAccountName
        val storage = LocalStorage(context)
        val preferences = storage.getAppPreferences()
        val customHandle = preferences.playerHandle
            .takeIf { preferences.playerHandleCustom && it.isNotBlank() && !it.equals("Player", ignoreCase = true) }
            ?.let(::formatPlayerDisplayName)
        if (customHandle != null) {
            return customHandle
        }
        val resolved = providerDisplayName ?: nonGuestAccountName
        if (resolved != null) {
            storage.saveAppPreferences(
                preferences.copy(playerHandle = resolved, playerHandleCustom = false)
            )
        }
        return resolved
    }

    fun showStatusMessage(message: String) {
        _statusMessage.value = message
    }

    fun showStatusError(operation: String, error: Throwable) {
        _statusMessage.value = errorText(operation, error)
    }

    fun signOut(resetSession: suspend () -> Unit, onSuccess: () -> Unit) {
        runAccountAction(R.string.auth_signing_out, "sign_out") {
            resetSession()
            onSuccess()
        }
    }

    fun deleteAccount(
        reauthenticate: suspend (Set<String>) -> ProviderReauthentication,
        onSuccess: () -> Unit
    ) {
        runAccountAction(R.string.auth_deleting_data, "delete_account") {
            val current = _currentUser.value
            val uid = current?.uid ?: "local_guest"
            var dataRemoved = false
            var deletionCompleted = false
            runCatching {
                val removeData: suspend () -> Unit = {
                    if (statsRepository != null) {
                        statsRepository.deleteUserData(uid)
                        dataRemoved = true
                    }
                }
                if (current == null) removeData()
                else authRepository.deleteAccount(uid, reauthenticate, removeData).getOrThrow()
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
                if (error is CancellationException) throw error
                _statusMessage.value = if (dataRemoved) {
                    appContext?.let { AppErrorHandler.reportUnexpected(it, "delete_account_auth", error) }
                    "Your saved data was removed, but the account still exists. Sign in again and retry deletion."
                } else errorText("delete_account", error)
            }
            if (deletionCompleted) onSuccess()
        }
    }

    private fun runAccountAction(
        @StringRes message: Int,
        operation: String,
        action: suspend () -> Unit
    ) {
        if (_loadingMessage.value != null) return
        _loadingMessage.value = message
        _statusMessage.value = null
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _statusMessage.value = errorText(operation, error)
            } finally {
                _loadingMessage.value = null
            }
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
