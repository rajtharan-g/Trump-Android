package com.r2vstudios.trump.ui.screens.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.r2vstudios.trump.data.firebase.AppErrorHandler
import com.r2vstudios.trump.domain.model.MatchHistoryEntry
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.domain.repository.StatsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val stats: PlayerStats = PlayerStats(uid = "local_guest", displayName = "Player"),
    val history: List<MatchHistoryEntry> = emptyList()
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val statsRepository: StatsRepository,
    private val appContext: Context
) : ViewModel() {

    private val _notices = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val notices: Flow<String> = _notices.asSharedFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ProfileUiState> = authRepository.currentUser
        .flatMapLatest { user ->
            combine(
                statsRepository.observeLocalStats(user?.uid ?: "local_guest"),
                statsRepository.observeMatchHistory()
            ) { stats, history -> ProfileUiState(stats, history) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProfileUiState()
        )

    fun saveDisplayName(displayName: String) {
        val cleanName = displayName.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val user = authRepository.currentUser.firstOrNull()
            val uid = user?.uid ?: "local_guest"
            authRepository.updateDisplayName(cleanName)
                .onSuccess {
                    runCatching { statsRepository.syncDisplayName(it.uid, it.displayName) }
                        .onFailure { error ->
                            _notices.tryEmit(AppErrorHandler.message(appContext, "save_display_name", error))
                        }
                }
                .onFailure { error ->
                    val message = AppErrorHandler.message(appContext, "update_display_name", error)
                    runCatching { statsRepository.syncDisplayName(uid, cleanName) }
                        .onSuccess { _notices.tryEmit("Name saved on this device. Account name could not update. $message") }
                        .onFailure { localError ->
                            _notices.tryEmit(AppErrorHandler.message(appContext, "save_display_name", localError))
                        }
                }
        }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val statsRepository: StatsRepository,
        private val appContext: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ProfileViewModel(authRepository, statsRepository, appContext) as T
    }
}
