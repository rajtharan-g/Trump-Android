package com.rajtharangopal.trump.domain.repository

import com.rajtharangopal.trump.domain.model.LeaderboardEntry
import com.rajtharangopal.trump.domain.model.MatchHistoryEntry
import com.rajtharangopal.trump.domain.model.MatchState
import com.rajtharangopal.trump.domain.model.PlayerStats
import kotlinx.coroutines.flow.Flow

interface StatsRepository {
    fun observeLocalStats(uid: String): Flow<PlayerStats>
    fun observeMatchHistory(): Flow<List<MatchHistoryEntry>>
    suspend fun recordCompletedMatch(
        uid: String,
        displayName: String,
        finalState: MatchState,
        localPlayerId: String
    )
    suspend fun syncDisplayName(uid: String, displayName: String)
    suspend fun getLeaderboard(currentUid: String?): List<LeaderboardEntry>
}
