package com.rajtharangopal.trump.domain.engine

import com.rajtharangopal.trump.domain.model.BotDifficulty
import com.rajtharangopal.trump.domain.model.Card
import com.rajtharangopal.trump.domain.model.MatchState
import com.rajtharangopal.trump.domain.model.Rank
import com.rajtharangopal.trump.domain.model.Suit
import kotlin.math.roundToInt
import kotlin.random.Random

object BotAi {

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
