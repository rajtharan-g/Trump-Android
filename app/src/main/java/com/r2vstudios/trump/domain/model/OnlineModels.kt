package com.r2vstudios.trump.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class RoomStatus {
    WAITING,
    IN_GAME,
    FINISHED
}

@Serializable
data class OnlineSeat(
    val seatIndex: Int = 0,
    val playerId: String = "",
    val displayName: String = "",
    val avatarIcon: String = "♠",
    val countryCode: String = "",
    val isBot: Boolean = false,
    val isReady: Boolean = false,
    val isHost: Boolean = false
)

@Serializable
data class TableEmote(
    val id: String = "",
    val playerId: String = "",
    val emoji: String = "",
    val label: String = "",
    val sentAtMs: Long = 0L
)

@Serializable
data class OnlineRoom(
    val roomCode: String = "",
    val hostId: String = "",
    val totalRounds: Int = 3,
    val isPublicMatchmaking: Boolean = false,
    val status: RoomStatus = RoomStatus.WAITING,
    val seats: List<OnlineSeat> = emptyList(),
    val createdAtMs: Long = 0L,
    val expiresAtMs: Long = 0L
)
