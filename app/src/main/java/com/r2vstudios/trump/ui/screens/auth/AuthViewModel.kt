package com.r2vstudios.trump.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.domain.repository.StatsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val statsRepository: StatsRepository? = null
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
                .onFailure { _statusMessage.value = it.message }
            _isBusy.value = false
        }
    }

    fun signInWithEmail(email: String, password: String) {
        viewModelScope.launch {
            val previousUser = _currentUser.value
            _isBusy.value = true
            _statusMessage.value = null
            authRepository.signInWithEmail(email, password)
                .onSuccess {
                    syncSignedInProgress(previousUser, it)
                    _statusMessage.value = "Signed in as ${it.displayName}"
                }
                .onFailure { _statusMessage.value = it.message }
            _isBusy.value = false
        }
    }

    fun registerWithEmail(displayName: String, email: String, password: String) {
        viewModelScope.launch {
            val previousUser = _currentUser.value
            _isBusy.value = true
            _statusMessage.value = null
            authRepository.registerWithEmail(displayName, email, password)
                .onSuccess {
                    syncSignedInProgress(previousUser, it)
                    _statusMessage.value = "Account saved for ${it.displayName}"
                }
                .onFailure { _statusMessage.value = it.message }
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
                    val earnedClubStar = syncSignedInProgress(previousUser, it, grantGoogleReward = true)
                    _statusMessage.value = if (earnedClubStar) {
                        "Progress saved! You unlocked the ✨ Club Star avatar."
                    } else {
                        "Signed in with Google as ${it.displayName}"
                    }
                }
                .onFailure { _statusMessage.value = it.message }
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
                    syncSignedInProgress(previousUser, it)
                    _statusMessage.value = "Signed in with Play Games as ${it.displayName}"
                }
                .onFailure { _statusMessage.value = it.message }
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
            if (previousUser?.isGuest == true && previousUser.uid != signedInUser.uid) {
                stats.mergeGuestProgress(previousUser.uid, signedInUser.uid, signedInUser.displayName)
            }
            stats.syncDisplayName(signedInUser.uid, signedInUser.displayName)
            val earnedClubStar = grantGoogleReward &&
                previousUser?.isGuest == true &&
                !signedInUser.isGuest &&
                stats.grantAccountLinkReward(signedInUser.uid, signedInUser.displayName, "✨")
            stats.syncAccountProgress(signedInUser.uid)
            earnedClubStar
        }.onFailure {
            _statusMessage.value = "Signed in. Your progress is saved on this device and will sync when available."
        }.getOrDefault(false)
    }

    fun showStatusMessage(message: String) {
        _statusMessage.value = message
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _statusMessage.value = "Signed out."
        }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            val current = _currentUser.value
            val uid = current?.uid ?: "local_guest"
            runCatching {
                statsRepository?.deleteUserData(uid)
                if (current != null) authRepository.deleteAccount().getOrThrow()
            }.onSuccess {
                _statusMessage.value = if (current == null || current.isGuest) {
                    "Guest data cleared."
                } else {
                    "Account and data deleted."
                }
            }.onFailure { error ->
                _statusMessage.value = error.message ?: "Unable to delete account and data. Please try again."
            }
            _isBusy.value = false
        }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val statsRepository: StatsRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository, statsRepository) as T
        }
    }
}
