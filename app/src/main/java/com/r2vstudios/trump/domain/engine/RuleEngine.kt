package com.r2vstudios.trump.domain.engine

import com.r2vstudios.trump.domain.model.BotDifficulty
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.Deck
import com.r2vstudios.trump.domain.model.GameMode
import com.r2vstudios.trump.domain.model.GamePhase
import com.r2vstudios.trump.domain.model.MatchConfig
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.PlayedCard
import com.r2vstudios.trump.domain.model.Player
import com.r2vstudios.trump.domain.model.PlayerRoundResult
import com.r2vstudios.trump.domain.model.RoundSummary
import com.r2vstudios.trump.domain.model.Suit
import java.util.UUID
import kotlin.random.Random

object RuleEngine {

    private val cardComparator = compareBy<Card>(
        { it.suit.sortOrder },
        { -it.rank.value }
    )

    fun buildPlayers(config: MatchConfig): List<Player> {
        val botNames = listOf("Aria", "Vikram", "Nova", "Kai")
        return when (config.mode) {
            GameMode.SINGLE_PLAYER -> {
                val humanName = config.humanPlayerNames.firstOrNull()?.takeIf { it.isNotBlank() } ?: "You"
                listOf(
                    Player(id = "p0", name = humanName, seatIndex = 0, isBot = false, isLocalHuman = true),
                    Player(id = "p1", name = botNames[0], seatIndex = 1, isBot = true, botDifficulty = config.botDifficulty),
                    Player(id = "p2", name = botNames[1], seatIndex = 2, isBot = true, botDifficulty = config.botDifficulty),
                    Player(id = "p3", name = botNames[2], seatIndex = 3, isBot = true, botDifficulty = config.botDifficulty)
                )
            }

            GameMode.PASS_AND_PLAY -> {
                val sanitizedHumans = config.humanPlayerNames
                    .mapIndexed { idx, name -> name.trim().ifEmpty { "Player ${idx + 1}" } }
                    .take(4)
                    .ifEmpty { listOf("Player 1", "Player 2") }

                buildList {
                    sanitizedHumans.forEachIndexed { idx, name ->
                        add(
                            Player(
                                id = "p$idx",
                                name = name,
                                seatIndex = idx,
                                isBot = false,
                                isLocalHuman = true
                            )
                        )
                    }
                    var botIdx = 0
                    for (seat in sanitizedHumans.size until 4) {
                        add(
                            Player(
                                id = "p$seat",
                                name = "${botNames[botIdx++]} (Bot)",
                                seatIndex = seat,
                                isBot = true,
                                botDifficulty = config.botDifficulty
                            )
                        )
                    }
                }
            }

            GameMode.ONLINE_MULTIPLAYER -> {
                // Online players are typically supplied explicitly by the room; fallback 4 seats.
                buildList {
                    for (seat in 0 until 4) {
                        add(
                            Player(
                                id = "p$seat",
                                name = "Seat ${seat + 1}",
                                seatIndex = seat,
                                isBot = seat != 0,
                                botDifficulty = config.botDifficulty,
                                isLocalHuman = seat == 0
                            )
                        )
                    }
                }
            }
        }
    }

    fun createNewMatch(
        config: MatchConfig,
        players: List<Player> = buildPlayers(config),
        matchId: String = UUID.randomUUID().toString(),
        random: Random = Random.Default
    ): MatchState {
        require(players.size == 4) { "Trump requires exactly 4 seats." }
        return startRound(
            matchId = matchId,
            config = config,
            players = if (config.teamMode || config.mode == GameMode.ONLINE_MULTIPLAYER)
                players.map { it.copy(botDifficulty = BotDifficulty.HARD) } else players,
            roundNumber = 1,
            scores = players.associate { it.id to 0 },
            roundHistory = emptyList(),
            random = random
        )
    }

    fun startRound(
        matchId: String,
        config: MatchConfig,
        players: List<Player>,
        roundNumber: Int,
        scores: Map<String, Int>,
        roundHistory: List<RoundSummary>,
        previousStarterId: String? = null,
        random: Random = Random.Default
    ): MatchState {
        val hands = dealHands(players.map { it.id }, random)
        val starterId = if (roundNumber == 1 || previousStarterId == null) {
            findFirstLeader(hands, players.first().id)
        } else {
            val prevIndex = players.indexOfFirst { it.id == previousStarterId }
            if (prevIndex == -1) findFirstLeader(hands, players.first().id)
            else players[(prevIndex + 1) % players.size].id
        }
        val cardsPerHand = hands.values.firstOrNull()?.size ?: 13
        val requiresPrivacyShield = requiresPassDeviceShield(config, players, starterId)

        return MatchState(
            matchId = matchId,
            config = config,
            players = players,
            currentRound = roundNumber,
            totalRounds = config.totalRounds.coerceAtLeast(1),
            phase = GamePhase.BIDDING,
            hands = hands,
            bids = emptyMap(),
            tricksWon = players.associate { it.id to 0 },
            scores = scores,
            currentTrick = emptyList(),
            lastCompletedTrick = emptyList(),
            lastTrickWinnerId = null,
            activePlayerId = starterId,
            roundStarterId = starterId,
            trickNumber = 1,
            cardsPerHand = cardsPerHand,
            roundHistory = roundHistory,
            passDeviceRequiredForPlayerId = if (requiresPrivacyShield) starterId else null
        )
    }

    fun dealHands(
        playerIds: List<String>,
        random: Random = Random.Default
    ): Map<String, List<Card>> {
        require(playerIds.isNotEmpty()) { "At least one player is required." }
        val deck = Deck.standard52().shuffled(random)
        val handSize = deck.size / playerIds.size
        return playerIds.mapIndexed { index, id ->
            val start = index * handSize
            val end = start + handSize
            id to deck.subList(start, end).sortedWith(cardComparator)
        }.toMap()
    }

    val TRUMP_SUIT: Suit = Suit.SPADES

    fun findFirstLeader(
        hands: Map<String, List<Card>>,
        fallbackPlayerId: String
    ): String {
        return hands.entries
            .firstOrNull { (_, cards) -> cards.contains(Card.ACE_OF_SPADES) }
            ?.key
            ?: fallbackPlayerId
    }

    fun getLegalPlays(hand: List<Card>, ledSuit: Suit?): List<Card> {
        if (ledSuit == null) return hand
        val matchingSuit = hand.filter { it.suit == ledSuit }
        return matchingSuit.ifEmpty { hand }
    }

    fun determineTrickWinner(playedCards: List<PlayedCard>): PlayedCard {
        require(playedCards.isNotEmpty()) { "Cannot determine winner of an empty trick." }
        val trumpsPlayed = playedCards.filter { it.card.suit == TRUMP_SUIT }
        if (trumpsPlayed.isNotEmpty()) {
            return trumpsPlayed.maxBy { it.card.rank.value }
        }
        val ledSuit = playedCards.first().card.suit
        return playedCards
            .filter { it.card.suit == ledSuit }
            .maxBy { it.card.rank.value }
    }

    /**
     * Exact user-specified scoring rules:
     * - Bid == 0: exact 0 -> +2 points; miss -> -2 * tricksWon (2x missed variation).
     * - Bid >= 1: exact match -> +2 * bid; miss -> -1 * |bid - tricksWon| (1x missed variation).
     */
    fun calculateRoundScore(bid: Int, tricksWon: Int): Int {
        return if (bid == 0) {
            if (tricksWon == 0) 2 else -2 * tricksWon
        } else {
            if (tricksWon == bid) 2 * bid else -kotlin.math.abs(bid - tricksWon)
        }
    }

    fun calculateTeamScore(bid: Int, won: Int): Int = when {
        bid == 0 -> if (won == 0) 4 else -2 * won
        bid == won -> 2 * bid
        else -> -kotlin.math.abs(bid - won)
    }

    fun forbiddenBid(state: MatchState): Int? {
        if (state.phase != GamePhase.BIDDING || state.bids.size != state.players.size - 1) return null
        val hook = state.cardsPerHand - state.bids.values.sum()
        return hook.takeIf { it in 0..state.cardsPerHand }
    }

    fun submitBid(state: MatchState, playerId: String, bid: Int): MatchState {
        require(state.phase == GamePhase.BIDDING) { "Not currently in bidding phase." }
        require(state.activePlayerId == playerId) { "It is not $playerId's turn to bid." }
        require(bid in 0..state.cardsPerHand) { "Bid must be between 0 and ${state.cardsPerHand}." }
        val blocked = forbiddenBid(state)
        require(bid != blocked) { "Last bidder cannot bid $bid (total bids cannot equal ${state.cardsPerHand})." }

        val updatedBids = state.bids + (playerId to bid)
        return if (updatedBids.size == state.players.size) {
            val starterId = state.roundStarterId
            val shieldPlayer = if (requiresPassDeviceShield(state.config, state.players, starterId)) {
                starterId
            } else {
                null
            }
            state.copy(
                bids = updatedBids,
                phase = GamePhase.PLAYING,
                activePlayerId = starterId,
                passDeviceRequiredForPlayerId = shieldPlayer
            )
        } else {
            val nextId = state.nextPlayerIdAfter(playerId)
            val shieldPlayer = if (requiresPassDeviceShield(state.config, state.players, nextId)) {
                nextId
            } else {
                null
            }
            state.copy(
                bids = updatedBids,
                activePlayerId = nextId,
                passDeviceRequiredForPlayerId = shieldPlayer
            )
        }
    }

    fun playCard(state: MatchState, playerId: String, card: Card): MatchState {
        require(state.phase == GamePhase.PLAYING) { "Not currently in playing phase." }
        require(state.activePlayerId == playerId) { "It is not $playerId's turn to play." }

        val hand = state.hands[playerId].orEmpty()
        require(card in hand) { "Player $playerId does not hold $card." }

        val legal = getLegalPlays(hand, state.ledSuit)
        require(card in legal) { "Illegal play $card when led suit is ${state.ledSuit}." }

        val updatedHands = state.hands.toMutableMap().apply {
            put(playerId, hand - card)
        }
        val updatedTrick = state.currentTrick + PlayedCard(playerId, card)

        return if (updatedTrick.size == state.players.size) {
            val winner = determineTrickWinner(updatedTrick)
            state.copy(
                hands = updatedHands,
                currentTrick = emptyList(),
                lastCompletedTrick = updatedTrick,
                completedPlays = state.completedPlays + updatedTrick,
                lastTrickWinnerId = winner.playerId,
                phase = GamePhase.TRICK_COMPLETE,
                passDeviceRequiredForPlayerId = null
            )
        } else {
            val nextId = state.nextPlayerIdAfter(playerId)
            val shieldPlayer = if (requiresPassDeviceShield(state.config, state.players, nextId)) {
                nextId
            } else {
                null
            }
            state.copy(
                hands = updatedHands,
                currentTrick = updatedTrick,
                activePlayerId = nextId,
                passDeviceRequiredForPlayerId = shieldPlayer
            )
        }
    }

    fun advanceAfterTrick(state: MatchState): MatchState {
        require(state.phase == GamePhase.TRICK_COMPLETE) { "No completed trick to advance from." }

        val winnerId = state.lastTrickWinnerId
            ?: determineTrickWinner(state.lastCompletedTrick).playerId
        val updatedTricks = state.tricksWon.toMutableMap().apply {
            put(winnerId, (get(winnerId) ?: 0) + 1)
        }

        val allHandsEmpty = state.hands.values.all { it.isEmpty() }
        if (allHandsEmpty) {
            val roundResults = state.players.map { player ->
                val bid = state.sideBid(player.id)
                val won = state.sideWon(player.id, updatedTricks)
                val delta = if (state.config.teamMode) calculateTeamScore(bid, won)
                    else calculateRoundScore(bid, won)
                val newTotal = (state.scores[player.id] ?: 0) + delta
                PlayerRoundResult(
                    playerId = player.id,
                    playerName = player.name,
                    bid = bid,
                    tricksWon = won,
                    roundDelta = delta,
                    totalScoreAfter = newTotal
                )
            }
            val updatedScores = roundResults.associate { it.playerId to it.totalScoreAfter }
            val updatedHistory = state.roundHistory + RoundSummary(
                roundNumber = state.currentRound,
                results = roundResults
            )
            val nextPhase = if (state.currentRound >= state.totalRounds) {
                GamePhase.MATCH_OVER
            } else {
                GamePhase.ROUND_SUMMARY
            }
            return state.copy(
                tricksWon = updatedTricks,
                scores = updatedScores,
                roundHistory = updatedHistory,
                phase = nextPhase,
                passDeviceRequiredForPlayerId = null
            )
        }

        val shieldPlayer = if (requiresPassDeviceShield(state.config, state.players, winnerId)) {
            winnerId
        } else {
            null
        }
        return state.copy(
            tricksWon = updatedTricks,
            phase = GamePhase.PLAYING,
            trickNumber = state.trickNumber + 1,
            activePlayerId = winnerId,
            passDeviceRequiredForPlayerId = shieldPlayer
        )
    }

    fun startNextRound(state: MatchState, random: Random = Random.Default): MatchState {
        require(state.phase == GamePhase.ROUND_SUMMARY) { "Can only start next round from round summary." }
        require(state.currentRound < state.totalRounds) { "Match already completed all rounds." }
        return startRound(
            matchId = state.matchId,
            config = state.config,
            players = state.players,
            roundNumber = state.currentRound + 1,
            scores = state.scores,
            roundHistory = state.roundHistory,
            previousStarterId = state.roundStarterId,
            random = random
        )
    }

    fun acknowledgePassDevice(state: MatchState): MatchState {
        return state.copy(passDeviceRequiredForPlayerId = null)
    }

    private fun requiresPassDeviceShield(
        config: MatchConfig,
        players: List<Player>,
        nextPlayerId: String
    ): Boolean {
        if (config.mode != GameMode.PASS_AND_PLAY) return false
        val humanCount = players.count { it.isLocalHuman }
        if (humanCount <= 1) return false
        return players.firstOrNull { it.id == nextPlayerId }?.isLocalHuman == true
    }
}
