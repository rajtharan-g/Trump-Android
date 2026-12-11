package com.r2vstudios.trump.ui.screens.leaderboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.r2vstudios.trump.domain.model.LeaderboardEntry
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.domain.repository.StatsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class LeaderboardViewModel(
    private val authRepository: AuthRepository,
    private val statsRepository: StatsRepository
) : ViewModel() {

    private val _entries = MutableStateFlow<List<LeaderboardEntry>?>(null)
    val entries: StateFlow<List<LeaderboardEntry>?> = _entries.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.currentUser.collectLatest { user ->
                _isLoading.value = true
                statsRepository.observeLeaderboard(user?.uid).collect { rankings ->
                    _entries.value = rankings
                    _isLoading.value = false
                }
            }
        }
    }

    fun refresh(): Boolean {
        if (_isLoading.value || !_isRefreshing.compareAndSet(false, true)) return false
        viewModelScope.launch {
            try {
                loadRankings(forceRefresh = true)
            } finally {
                _isRefreshing.value = false
            }
        }
        return true
    }

    private suspend fun loadRankings(forceRefresh: Boolean) {
        val currentUid = authRepository.currentUser.firstOrNull()?.uid
        _entries.value = statsRepository.getLeaderboard(currentUid, forceRefresh)
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val statsRepository: StatsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LeaderboardViewModel(authRepository, statsRepository) as T
        }
    }
}
