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
            _isBusy.value = true
            _statusMessage.value = null
            authRepository.signInWithEmail(email, password)
                .onSuccess { _statusMessage.value = "Signed in as ${it.displayName}" }
                .onFailure { _statusMessage.value = it.message }
            _isBusy.value = false
        }
    }

    fun registerWithEmail(displayName: String, email: String, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            authRepository.registerWithEmail(displayName, email, password)
                .onSuccess {
                    statsRepository?.syncDisplayName(it.uid, it.displayName)
                    _statusMessage.value = "Account saved for ${it.displayName}"
                }
                .onFailure { _statusMessage.value = it.message }
            _isBusy.value = false
        }
    }

    fun signInWithGoogle(result: GoogleSignInResult) {
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            authRepository.signInWithGoogleIdToken(
                idToken = result.idToken,
                preferredName = result.displayName,
                preferredPhotoUrl = result.photoUrl
            )
                .onSuccess {
                    statsRepository?.syncDisplayName(it.uid, it.displayName)
                    _statusMessage.value = "Signed in with Google as ${it.displayName}"
                }
                .onFailure { _statusMessage.value = it.message }
            _isBusy.value = false
        }
    }

    fun signInWithPlayGames(result: PlayGamesSignInResult) {
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            authRepository.signInWithPlayGamesAuthCode(
                serverAuthCode = result.serverAuthCode,
                preferredName = result.displayName,
                preferredPhotoUrl = result.photoUrl
            )
                .onSuccess {
                    statsRepository?.syncDisplayName(it.uid, it.displayName)
                    _statusMessage.value = "Signed in with Play Games as ${it.displayName}"
                }
                .onFailure { _statusMessage.value = it.message }
            _isBusy.value = false
        }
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
            statsRepository?.deleteUserData(uid)
            if (current != null) {
                authRepository.deleteAccount()
                    .onSuccess {
                        _statusMessage.value = if (current.isGuest) {
                            "Guest data cleared."
                        } else {
                            "Account and data deleted."
                        }
                    }
                    .onFailure { _statusMessage.value = it.message ?: "Unable to delete account." }
            } else {
                _statusMessage.value = "Guest data cleared."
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
