package com.r2vstudios.trump.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.domain.repository.OnlineMatchRepository
import com.r2vstudios.trump.domain.repository.StatsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val playerStats: PlayerStats = PlayerStats(uid = "local_guest", displayName = "Player"),
    val onlinePlayersCount: Int = 0
)

class HomeViewModel(
    authRepository: AuthRepository,
    statsRepository: StatsRepository,
    onlineMatchRepository: OnlineMatchRepository
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HomeUiState> = authRepository.currentUser
        .flatMapLatest { user ->
            val uid = user?.uid ?: "local_guest"
            combine(
                statsRepository.observeLocalStats(uid),
                onlineMatchRepository.observeOnlinePlayersCount(user?.uid)
            ) { stats, onlineCount -> HomeUiState(stats, onlineCount) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState()
        )

    class Factory(
        private val authRepository: AuthRepository,
        private val statsRepository: StatsRepository,
        private val onlineMatchRepository: OnlineMatchRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(authRepository, statsRepository, onlineMatchRepository) as T
    }
}
