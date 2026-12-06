package com.rajtharangopal.trump.domain.repository

import com.rajtharangopal.trump.domain.model.Card
import com.rajtharangopal.trump.domain.model.MatchState
import com.rajtharangopal.trump.domain.model.OnlineRoom
import com.rajtharangopal.trump.domain.model.TableEmote
import com.rajtharangopal.trump.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface OnlineMatchRepository {
    val isOnlineBackendAvailable: Boolean
    val hasRealtimeDatabaseConfigured: Boolean

    suspend fun findOrJoinQuickMatch(user: UserProfile, totalRounds: Int = 3): Result<OnlineRoom>
    suspend fun createRoom(host: UserProfile, totalRounds: Int = 3): Result<OnlineRoom>
    suspend fun joinRoom(roomCode: String, user: UserProfile): Result<OnlineRoom>
    suspend fun toggleReady(roomCode: String, playerId: String, ready: Boolean): Result<Unit>
    suspend fun fillEmptySeatsWithBotsAndStart(roomCode: String): Result<MatchState>
    suspend fun leaveRoom(roomCode: String, playerId: String)

    fun observeRoom(roomCode: String): Flow<OnlineRoom?>
    fun observeMatchState(roomCode: String): Flow<MatchState?>
    fun observeOnlinePlayersCount(uid: String?): Flow<Int>

    suspend fun submitOnlineBid(roomCode: String, playerId: String, bid: Int): Result<Unit>
    suspend fun playOnlineCard(roomCode: String, playerId: String, card: Card): Result<Unit>
    suspend fun advanceOnlineTrick(roomCode: String): Result<Unit>
    suspend fun startNextOnlineRound(roomCode: String): Result<Unit>
    suspend fun sendTableEmote(roomCode: String, emote: TableEmote): Result<Unit>
    fun observeTableEmote(roomCode: String): Flow<TableEmote?>
}
