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
    val isGuidedPractice: Boolean = false,
    val teamMode: Boolean = false
) {
    companion object {
        fun withBots(
            totalRounds: Int,
            playerName: String,
            difficulty: BotDifficulty,
            guidedPractice: Boolean = false,
            teamMode: Boolean = false
        ): MatchConfig {
            val teams = teamMode && !guidedPractice
            return MatchConfig(
                mode = GameMode.SINGLE_PLAYER,
                totalRounds = totalRounds,
                botDifficulty = if (teams) BotDifficulty.HARD else difficulty,
                humanPlayerNames = listOf(playerName.ifBlank { "You" }),
                isGuidedPractice = guidedPractice,
                teamMode = teams
            )
        }

        fun online(
            totalRounds: Int,
            roomCode: String,
            hostId: String,
            isPublic: Boolean,
            teamMode: Boolean
        ) = MatchConfig(
            mode = GameMode.ONLINE_MULTIPLAYER,
            totalRounds = totalRounds,
            botDifficulty = BotDifficulty.HARD,
            onlineRoomCode = roomCode,
            localPlayerId = hostId,
            teamMode = teamMode
        )
    }
}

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
    val passDeviceRequiredForPlayerId: String? = null,
    val completedPlays: List<PlayedCard> = emptyList()
) {
    val ledSuit: Suit? get() = currentTrick.firstOrNull()?.card?.suit

    fun playerById(id: String): Player? = players.firstOrNull { it.id == id }

    fun hasOnlineSeat(roomCode: String, uid: String): Boolean =
        config.mode == GameMode.ONLINE_MULTIPLAYER &&
            roomCode.equals(config.onlineRoomCode, ignoreCase = true) &&
            players.count { it.id == uid } == 1

    // Opposite seats form one side. Keep a score entry per player for existing stats consumers.
    fun sideOf(id: String): List<Player> {
        val player = requireNotNull(playerById(id))
        return if (config.teamMode) players.filter { it.seatIndex % 2 == player.seatIndex % 2 }
        else listOf(player)
    }

    fun difficultyFor(player: Player) =
        if (config.teamMode || config.mode == GameMode.ONLINE_MULTIPLAYER) BotDifficulty.HARD
        else player.botDifficulty

    fun sideBid(id: String) = sideOf(id).sumOf { bids[it.id] ?: 0 }
    fun sideWon(id: String, wins: Map<String, Int> = tricksWon) = sideOf(id).sumOf { wins[it.id] ?: 0 }

    val teamsTied: Boolean
        get() = config.teamMode && scores.values.distinct().size == 1

    // History stores positive ranks. Zero denotes a team draw without a winner.
    fun historyRank(playerId: String): Int {
        val index = standings(playerId).indexOfFirst { it.id == playerId }
        require(index >= 0)
        return if (teamsTied) 0 else index + 1
    }

    fun standings(viewerId: String): List<Player> {
        val entries = if (config.teamMode) {
            players.groupBy { it.seatIndex % 2 }.values.map { pair ->
                val representative = pair.firstOrNull { it.id == viewerId } ?: pair.first()
                representative.copy(
                    name = pair.joinToString(" + ") { it.name.removeSuffix(" (Bot)").substringBefore(' ') },
                    isBot = false
                )
            }
        } else players
        return entries.sortedByDescending { scores[it.id] ?: 0 }
    }

    fun nextPlayerIdAfter(playerId: String): String {
        val idx = players.indexOfFirst { it.id == playerId }
        if (idx == -1) return players.first().id
        return players[(idx + 1) % players.size].id
    }
}
