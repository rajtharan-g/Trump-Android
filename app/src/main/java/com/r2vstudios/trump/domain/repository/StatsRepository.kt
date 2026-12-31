package com.r2vstudios.trump.domain.repository

import com.r2vstudios.trump.domain.model.LeaderboardEntry
import com.r2vstudios.trump.domain.model.MatchHistoryEntry
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.MatchXpBreakdown
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.CoinShopItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow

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
    suspend fun recordRoundPoints(
        uid: String,
        displayName: String,
        matchId: String,
        roundNumber: Int,
        points: Int
    ) {}
    suspend fun completeTrickSchoolLesson(uid: String, displayName: String, lessonId: String): Boolean
    suspend fun purchaseCosmetic(uid: String, displayName: String, item: CoinShopItem): Boolean = false
    suspend fun syncDisplayName(uid: String, displayName: String)
    /** Publishes or clears the shared country as soon as the player changes that setting. */
    suspend fun syncCountry(uid: String) {}
    suspend fun mergeGuestProgress(guestUid: String, accountUid: String, displayName: String) {}
    suspend fun syncAccountProgress(uid: String) {}
    suspend fun grantAccountLinkReward(uid: String, displayName: String, avatar: String): Boolean = false
    suspend fun deleteUserData(uid: String)
    /** Returns null when no global rankings are available. An empty list is a successful empty query. */
    suspend fun getLeaderboard(currentUid: String?, forceRefresh: Boolean = false): List<LeaderboardEntry>?
    /** Emits leaderboard snapshots as they change; implementations may fall back to a one-shot read. */
    fun observeLeaderboard(currentUid: String?): Flow<List<LeaderboardEntry>?> = flow {
        emit(getLeaderboard(currentUid, forceRefresh = false))
    }
}
