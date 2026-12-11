package com.r2vstudios.trump.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class GameMode {
    SINGLE_PLAYER,
    PASS_AND_PLAY,
    ONLINE_MULTIPLAYER
}

@Serializable
enum class BotDifficulty(val label: String, val description: String) {
    EASY("Casual", "Relaxed bidding & occasional suboptimal plays"),
    MEDIUM("Balanced", "Solid hand estimation & follow-suit strategy"),
    HARD("Master", "Counts cards, targets exact bids & dumps risky honors")
}

@Serializable
enum class GamePhase {
    BIDDING,
    PLAYING,
    TRICK_COMPLETE,
    ROUND_SUMMARY,
    MATCH_OVER
}

@Serializable
data class Player(
    val id: String,
    val name: String,
    val seatIndex: Int,
    val isBot: Boolean = false,
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    val isLocalHuman: Boolean = !isBot,
    val avatarIcon: String = "♠",
    val countryCode: String = "",
    val isAutoBot: Boolean = false,
    val consecutiveAutoTurns: Int = 0,
    val isKickedForInactivity: Boolean = false,
    val autoBotSinceMs: Long = 0L
)

@Serializable
data class PlayedCard(
    val playerId: String,
    val card: Card
)

@Serializable
data class PlayerRoundResult(
    val playerId: String,
    val playerName: String,
    val bid: Int,
    val tricksWon: Int,
    val roundDelta: Int,
    val totalScoreAfter: Int
) {
    val isExactHit: Boolean get() = bid == tricksWon
}

@Serializable
data class RoundSummary(
    val roundNumber: Int,
    val results: List<PlayerRoundResult>
)

@Serializable
data class MatchConfig(
    val mode: GameMode = GameMode.SINGLE_PLAYER,
    val totalRounds: Int = 3,
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    val humanPlayerNames: List<String> = listOf("You"),
    val onlineRoomCode: String? = null,
    val localPlayerId: String = "p0",
    val isGuidedPractice: Boolean = false
)

@Serializable
data class MatchState(
    val matchId: String,
    val config: MatchConfig,
    val players: List<Player>,
    val currentRound: Int = 1,
    val totalRounds: Int = 3,
    val phase: GamePhase = GamePhase.BIDDING,
    val hands: Map<String, List<Card>> = emptyMap(),
    val bids: Map<String, Int> = emptyMap(),
    val tricksWon: Map<String, Int> = emptyMap(),
    val scores: Map<String, Int> = emptyMap(),
    val currentTrick: List<PlayedCard> = emptyList(),
    val lastCompletedTrick: List<PlayedCard> = emptyList(),
    val lastTrickWinnerId: String? = null,
    val activePlayerId: String,
    val roundStarterId: String,
    val trickNumber: Int = 1,
    val cardsPerHand: Int = 13,
    val roundHistory: List<RoundSummary> = emptyList(),
    val passDeviceRequiredForPlayerId: String? = null
) {
    val ledSuit: Suit? get() = currentTrick.firstOrNull()?.card?.suit

    fun playerById(id: String): Player? = players.firstOrNull { it.id == id }

    fun nextPlayerIdAfter(playerId: String): String {
        val idx = players.indexOfFirst { it.id == playerId }
        if (idx == -1) return players.first().id
        return players[(idx + 1) % players.size].id
    }
}
