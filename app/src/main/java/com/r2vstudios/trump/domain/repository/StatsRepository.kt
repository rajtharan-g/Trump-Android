package com.r2vstudios.trump.domain.repository

import com.r2vstudios.trump.domain.model.LeaderboardEntry
import com.r2vstudios.trump.domain.model.MatchHistoryEntry
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.MatchXpBreakdown
import com.r2vstudios.trump.domain.model.PlayerStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

interface StatsRepository {
    val notices: Flow<String> get() = emptyFlow()
    fun observeLocalStats(uid: String): Flow<PlayerStats>
    fun observeMatchHistory(): Flow<List<MatchHistoryEntry>>
    suspend fun recordCompletedMatch(
        uid: String,
        displayName: String,
        finalState: MatchState,
        localPlayerId: String
    ): MatchXpBreakdown
    suspend fun completeTrickSchoolLesson(uid: String, displayName: String, lessonId: String): Boolean
    suspend fun purchaseCosmetic(uid: String, displayName: String, cosmeticId: String): Boolean = false
    suspend fun syncDisplayName(uid: String, displayName: String)
    suspend fun mergeGuestProgress(guestUid: String, accountUid: String, displayName: String) {}
    suspend fun syncAccountProgress(uid: String) {}
    suspend fun grantAccountLinkReward(uid: String, displayName: String, avatar: String): Boolean = false
    suspend fun deleteUserData(uid: String)
    suspend fun getLeaderboard(currentUid: String?): List<LeaderboardEntry>
}
