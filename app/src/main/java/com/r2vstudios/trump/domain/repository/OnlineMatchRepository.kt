package com.r2vstudios.trump.domain.repository

import com.r2vstudios.trump.domain.model.QuickMode
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.OnlineRoom
import com.r2vstudios.trump.domain.model.TableEmote
import com.r2vstudios.trump.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface OnlineMatchRepository {
    val isOnlineBackendAvailable: Boolean
    val hasRealtimeDatabaseConfigured: Boolean

    suspend fun findOrJoinQuickMatch(user: UserProfile, totalRounds: Int = 3, mode: QuickMode = QuickMode.INDIVIDUAL): Result<OnlineRoom>
    suspend fun createRoom(host: UserProfile, totalRounds: Int = 3): Result<OnlineRoom>
    suspend fun joinRoom(roomCode: String, user: UserProfile, inviteHost: String = ""): Result<OnlineRoom>
    suspend fun toggleReady(roomCode: String, playerId: String, ready: Boolean): Result<Unit>
    suspend fun fillEmptySeatsWithBotsAndStart(roomCode: String, teamMode: Boolean = false, partnerId: String? = null): Result<MatchState>
    suspend fun leaveRoom(roomCode: String, playerId: String)
    suspend fun closeRoom(roomCode: String, playerId: String)

    fun observeRoom(roomCode: String): Flow<OnlineRoom?>
    fun observeHostId(roomCode: String): Flow<String?>
    fun observeMatchState(roomCode: String): Flow<MatchState?>
    /** Shows [uid] as online until the caller is cancelled. */
    suspend fun keepPresence(uid: String?)
    fun observeOnlinePlayersCount(uid: String?): Flow<Int>
    suspend fun hasOtherOnlinePlayers(uid: String): Boolean?
    fun observeAwayPlayerIds(roomCode: String): Flow<Set<String>>

    suspend fun setPlayerAwayStatus(roomCode: String, playerId: String, isAway: Boolean)
    /** Takes over hosting only if [expectedHostId] still hosts the match and is still away. */
    suspend fun claimHostIfAway(roomCode: String, playerId: String, expectedHostId: String): Result<Unit>
    suspend fun reclaimOnlineSeat(roomCode: String, playerId: String): Result<Unit>
    suspend fun expireInactiveSeats(roomCode: String): Result<Unit>
    suspend fun submitOnlineBid(roomCode: String, playerId: String, bid: Int, isAutoBotTurn: Boolean = false): Result<Unit>
    suspend fun playOnlineCard(roomCode: String, playerId: String, card: Card, isAutoBotTurn: Boolean = false): Result<Unit>
    suspend fun advanceOnlineTrick(roomCode: String): Result<Unit>
    suspend fun startNextOnlineRound(roomCode: String): Result<Unit>
    suspend fun sendTableEmote(roomCode: String, emote: TableEmote): Result<Unit>
    fun observeTableEmote(roomCode: String): Flow<TableEmote?>
}
