package com.r2vstudios.trump.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.r2vstudios.trump.domain.model.MatchHistoryEntry
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.domain.repository.StatsRepository
import kotlinx.coroutines.flow.SharingStarted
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
    private val statsRepository: StatsRepository
) : ViewModel() {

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
                .onSuccess { statsRepository.syncDisplayName(it.uid, it.displayName) }
                .onFailure { statsRepository.syncDisplayName(uid, cleanName) }
        }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val statsRepository: StatsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ProfileViewModel(authRepository, statsRepository) as T
    }
}
