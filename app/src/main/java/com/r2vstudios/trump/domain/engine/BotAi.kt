package com.r2vstudios.trump.domain.engine

import com.r2vstudios.trump.domain.model.BotDifficulty
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.GameMode
import com.r2vstudios.trump.domain.model.PlayedCard
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import kotlin.math.roundToInt
import kotlin.random.Random

object BotAi {

    fun chooseBid(state: MatchState, playerId: String, difficulty: BotDifficulty): Int {
        val player = requireNotNull(state.playerById(playerId))
        val level = if (player.isBot || state.config.teamMode || state.config.mode == GameMode.ONLINE_MULTIPLAYER)
            state.difficultyFor(player) else difficulty
        val estimate = chooseBid(state.hands[playerId].orEmpty(), level, state.bids.values)
        val maxLegal = if (state.config.teamMode) {
            val partnerBid = state.sideOf(playerId).filter { it.id != playerId }.sumOf { state.bids[it.id] ?: 0 }
            (state.cardsPerHand - partnerBid).coerceAtLeast(0)
        } else {
            state.cardsPerHand
        }
        val bounded = estimate.coerceIn(0, maxLegal)
        val blocked = RuleEngine.forbiddenBid(state)
        if (bounded != blocked) return bounded
        val up = (bounded + 1).takeIf { it <= state.cardsPerHand && it <= maxLegal }
        val down = (bounded - 1).takeIf { it >= 0 }
        return down ?: up ?: (bounded + 1).takeIf { it <= state.cardsPerHand } ?: (bounded - 1)
    }

    fun chooseBid(
        hand: List<Card>,
        difficulty: BotDifficulty,
        existingBids: Collection<Int> = emptyList(),
        random: Random = Random.Default
    ): Int {
        if (hand.isEmpty()) return 0

        val bySuit = hand.groupBy { it.suit }
        var expectedWins = 0.0

        for (suit in Suit.entries) {
            val cards = bySuit[suit].orEmpty().sortedByDescending { it.rank.value }
            if (cards.isEmpty()) continue

            val isTrump = suit == RuleEngine.TRUMP_SUIT
            val hasAce = cards.any { it.rank == Rank.ACE }
            val hasKing = cards.any { it.rank == Rank.KING }
            val hasQueen = cards.any { it.rank == Rank.QUEEN }
            val hasJack = cards.any { it.rank == Rank.JACK }

            if (isTrump) {
                if (hasAce) expectedWins += 1.0
                if (hasKing) expectedWins += if (cards.size >= 2) 0.90 else 0.55
                if (hasQueen) expectedWins += if (cards.size >= 3) 0.70 else 0.35
                if (hasJack && cards.size >= 3) expectedWins += 0.40
                if (cards.size >= 4) expectedWins += (cards.size - 3) * 0.65
            } else {
                if (hasAce) expectedWins += 0.92
                if (hasKing) {
                    expectedWins += when {
                        cards.size >= 3 || (hasAce && cards.size >= 2) -> 0.72
                        cards.size == 2 -> 0.45
                        else -> 0.12
                    }
                }
                if (hasQueen) {
                    expectedWins += when {
                        cards.size >= 4 || (hasAce && hasKing && cards.size >= 3) -> 0.45
                        cards.size == 3 -> 0.22
                        else -> 0.05
                    }
                }
                if (hasJack && cards.size >= 4) {
                    expectedWins += 0.20
                }
            }
        }

        // Voids / singletons in side suits help cut with Spades if holding trumps
        val spadeCount = bySuit[RuleEngine.TRUMP_SUIT]?.size ?: 0
        if (spadeCount >= 2) {
            val voidOrSingletonCount = Suit.entries
                .filter { it != RuleEngine.TRUMP_SUIT }
                .count { (bySuit[it]?.size ?: 0) <= 1 }
            expectedWins += minOf(voidOrSingletonCount, spadeCount - 1) * 0.55
        }

        val rawEstimate = when (difficulty) {
            BotDifficulty.EASY -> {
                val jitter = random.nextInt(-1, 2)
                (expectedWins.roundToInt() + jitter)
            }
            BotDifficulty.MEDIUM -> expectedWins.roundToInt()
            BotDifficulty.HARD -> {
                val totalSoFar = existingBids.sum()
                val adjustment = if (totalSoFar >= 10) -0.25 else 0.0
                (expectedWins + adjustment).roundToInt()
            }
        }

        return rawEstimate.coerceIn(0, hand.size)
    }

    fun chooseCard(
        state: MatchState,
        playerId: String,
        difficulty: BotDifficulty,
        random: Random = Random.Default
    ): Card {
        val hand = state.hands[playerId].orEmpty()
        require(hand.isNotEmpty()) { "Bot $playerId has no cards to play." }

        val legal = RuleEngine.getLegalPlays(hand, state.ledSuit)
        if (legal.size == 1) return legal.first()

        if (state.config.teamMode || state.config.mode == GameMode.ONLINE_MULTIPLAYER ||
            difficulty == BotDifficulty.HARD) {
            return chooseHard(state, playerId, hand, legal)
        }

        if (difficulty == BotDifficulty.EASY && random.nextFloat() < 0.35f) {
            return legal[random.nextInt(legal.size)]
        }

        val bid = state.bids[playerId] ?: 0
        val won = state.tricksWon[playerId] ?: 0
        val needsMoreTricks = won < bid

        val ledSuit = state.ledSuit
        if (ledSuit == null) {
            return chooseLeadCard(
                legal = legal,
                needsMoreTricks = needsMoreTricks,
                difficulty = difficulty
            )
        }

        val canFollowSuit = legal.any { it.suit == ledSuit }
        if (!canFollowSuit) {
            return chooseOffSuitPlay(
                state = state,
                legal = legal,
                needsMoreTricks = needsMoreTricks,
                difficulty = difficulty
            )
        }

        val trumpAlreadyPlayed = ledSuit != RuleEngine.TRUMP_SUIT &&
            state.currentTrick.any { it.card.suit == RuleEngine.TRUMP_SUIT }

        if (trumpAlreadyPlayed) {
            // Cannot win with a non-trump card once a Spade has cut the trick
            return if (needsMoreTricks) {
                legal.minBy { it.rank.value }
            } else {
                legal.maxBy { it.rank.value }
            }
        }

        val currentBestRank = state.currentTrick
            .filter { it.card.suit == ledSuit }
            .maxOf { it.card.rank.value }

        val winningOptions = legal.filter { it.rank.value > currentBestRank }
            .sortedBy { it.rank.value }
        val losingOptions = legal.filter { it.rank.value < currentBestRank }
            .sortedByDescending { it.rank.value }

        return if (needsMoreTricks) {
            if (winningOptions.isNotEmpty()) {
                val isLastSeat = state.currentTrick.size == state.players.size - 1
                if (isLastSeat) winningOptions.first()
                else if (difficulty == BotDifficulty.HARD) winningOptions.last()
                else winningOptions.first()
            } else {
                legal.minBy { it.rank.value }
            }
        } else {
            if (losingOptions.isNotEmpty()) {
                losingOptions.first()
            } else {
                winningOptions.first()
            }
        }
    }

    // Only the acting hand and public plays are used, including when the host runs every bot.
    private fun chooseHard(state: MatchState, id: String, hand: List<Card>, legal: List<Card>): Card {
        val trump = RuleEngine.TRUMP_SUIT
        val side = state.sideOf(id).map { it.id }.toSet()
        val need = state.sideBid(id) - state.sideWon(id)
        val urgent = need >= hand.size
        val trick = state.currentTrick
        val seen = (state.completedPlays + trick).map { it.card }.toSet() + hand
        val voids = mutableSetOf<Pair<String, Suit>>()
        for (plays in state.completedPlays.chunked(state.players.size) + listOf(trick)) {
            val lead = plays.firstOrNull()?.card?.suit ?: continue
            for (play in plays) if (play.card.suit != lead) voids.add(play.playerId to lead)
        }
        val opponents = state.players.filter { p -> p.id !in side && trick.none { it.playerId == p.id } }
        fun safe(card: Card): Boolean {
            val higher = Rank.entries.any { it.value > card.rank.value && Card(card.suit, it) !in seen }
            val trumpsOut = Rank.entries.any { Card(trump, it) !in seen }
            return opponents.none { p ->
                val void = (p.id to card.suit) in voids
                (!void && higher) || (void && card.suit != trump && trumpsOut && (p.id to trump) !in voids)
            }
        }
        val strength = compareBy<Card>({ it.suit == trump }, { it.rank.value })
        if (trick.isEmpty()) {
            if (need <= 0) return legal.minWith(strength)
            val certain = legal.filter { safe(it) }
            if (certain.isNotEmpty()) return certain.minWith(strength)
            val challengers = opponents.filter { state.sideWon(it.id) < state.sideBid(it.id) }
            return legal.maxBy { card ->
                val cutRisk = challengers.count { (it.id to card.suit) in voids && (it.id to trump) !in voids }
                card.rank.value - if (card.suit == trump) (if (urgent) 0 else 2) else 5 * cutRisk
            }
        }

        val leader = RuleEngine.determineTrickWinner(trick)
        val (winners, losers) = legal.partition { card ->
            RuleEngine.determineTrickWinner(trick + PlayedCard(id, card)).playerId == id
        }
        if (need <= 0) {
            // Shed the highest risky card that cannot put us ahead, including an undertrump.
            return losers.maxWithOrNull(strength) ?: winners.minWith(strength)
        }
        if (leader.playerId in side) {
            if (losers.isEmpty()) return winners.minWith(strength)
            // Only spend a winner over our partner when it protects an essential trick.
            if (urgent && !safe(leader.card)) winners.filter { safe(it) }.minWithOrNull(strength)?.let { return it }
            return losers.minWith(strength)
        }
        if (winners.isEmpty()) return losers.minWith(strength)
        if (opponents.isEmpty()) return winners.minWith(strength)
        winners.filter { safe(it) }.minWithOrNull(strength)?.let { return it }
        return if (urgent || winners.first().suit != trump) winners.maxWith(strength)
            else winners.minWith(strength)
    }

    private fun chooseLeadCard(
        legal: List<Card>,
        needsMoreTricks: Boolean,
        difficulty: BotDifficulty
    ): Card {
        val bySuit = legal.groupBy { it.suit }
        if (needsMoreTricks) {
            val aces = legal.filter { it.rank == Rank.ACE }
            if (aces.isNotEmpty()) {
                return aces.minBy { card -> bySuit[card.suit]?.size ?: 13 }
            }
            val nonTrumpHigh = legal.filter { it.suit != RuleEngine.TRUMP_SUIT }
            if (nonTrumpHigh.isNotEmpty() && difficulty == BotDifficulty.HARD) {
                return nonTrumpHigh.maxBy { it.rank.value }
            }
            return legal.maxBy { it.rank.value }
        } else {
            val safeNonTrumps = legal.filter { it.suit != RuleEngine.TRUMP_SUIT && it.rank != Rank.ACE }
            return (safeNonTrumps.ifEmpty { legal }).minBy { it.rank.value }
        }
    }

    private fun chooseOffSuitPlay(
        state: MatchState,
        legal: List<Card>,
        needsMoreTricks: Boolean,
        difficulty: BotDifficulty
    ): Card {
        val highestTrumpOnTable = state.currentTrick
            .filter { it.card.suit == RuleEngine.TRUMP_SUIT }
            .maxOfOrNull { it.card.rank.value } ?: 0

        val winningTrumps = legal
            .filter { it.suit == RuleEngine.TRUMP_SUIT && it.rank.value > highestTrumpOnTable }
            .sortedBy { it.rank.value }

        val nonTrumps = legal.filter { it.suit != RuleEngine.TRUMP_SUIT }

        if (needsMoreTricks) {
            if (winningTrumps.isNotEmpty()) {
                // Cut with the lowest Spade that beats any Spade already on the table
                return winningTrumps.first()
            }
            val candidates = nonTrumps.ifEmpty { legal }
            val bySuit = candidates.groupBy { it.suit }
            val nonAces = candidates.filter { it.rank != Rank.ACE }
            return (nonAces.ifEmpty { candidates }).minBy { card ->
                card.rank.value + (bySuit[card.suit]?.size ?: 0)
            }
        } else {
            // Avoid winning: discard high non-trump honors instead of cutting with Spades
            val candidates = nonTrumps.ifEmpty { legal }
            val bySuit = candidates.groupBy { it.suit }
            return if (difficulty == BotDifficulty.HARD) {
                candidates.maxBy { card ->
                    val suitLen = bySuit[card.suit]?.size ?: 1
                    card.rank.value * 2 - suitLen
                }
            } else {
                candidates.maxBy { it.rank.value }
            }
        }
    }
}
