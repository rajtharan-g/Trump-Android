package com.r2vstudios.trump.domain.engine

import com.r2vstudios.trump.domain.model.BotDifficulty
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.Deck
import com.r2vstudios.trump.domain.model.GameMode
import com.r2vstudios.trump.domain.model.GamePhase
import com.r2vstudios.trump.domain.model.MatchConfig
import com.r2vstudios.trump.domain.model.PlayedCard
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RuleEngineTest {

    @Test
    fun `last bidder cannot make total bids equal 13`() {
        val base = RuleEngine.createNewMatch(MatchConfig(mode = GameMode.SINGLE_PLAYER), random = Random(7))
        val p0 = base.activePlayerId
        val p1 = base.nextPlayerIdAfter(p0)
        val p2 = base.nextPlayerIdAfter(p1)
        val p3 = base.nextPlayerIdAfter(p2)

        var state = RuleEngine.submitBid(base, p0, 4)
        state = RuleEngine.submitBid(state, p1, 3)
        state = RuleEngine.submitBid(state, p2, 3)

        assertEquals(3, RuleEngine.forbiddenBid(state))
        var threw = false
        try {
            RuleEngine.submitBid(state, p3, 3)
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)

        val valid = RuleEngine.submitBid(state, p3, 4)
        assertEquals(GamePhase.PLAYING, valid.phase)
        assertEquals(14, valid.bids.values.sum())
    }

    @Test
    fun `last bidder has no blocked bid when earlier bids exceed 13`() {
        val base = RuleEngine.createNewMatch(MatchConfig(mode = GameMode.SINGLE_PLAYER), random = Random(8))
        val p0 = base.activePlayerId
        val p1 = base.nextPlayerIdAfter(p0)
        val p2 = base.nextPlayerIdAfter(p1)
        val p3 = base.nextPlayerIdAfter(p2)

        var state = RuleEngine.submitBid(base, p0, 5)
        state = RuleEngine.submitBid(state, p1, 5)
        state = RuleEngine.submitBid(state, p2, 4)

        assertEquals(null, RuleEngine.forbiddenBid(state))
        val valid = RuleEngine.submitBid(state, p3, 0)
        assertEquals(GamePhase.PLAYING, valid.phase)
    }

    @Test
    fun `standard deck has 52 unique cards and deals 13 per player`() {
        val deck = Deck.standard52()
        assertEquals(52, deck.size)
        assertEquals(52, deck.toSet().size)

        val hands = RuleEngine.dealHands(listOf("p0", "p1", "p2", "p3"), Random(42))
        assertEquals(4, hands.size)
        hands.values.forEach { hand ->
            assertEquals(13, hand.size)
        }
        assertEquals(52, hands.values.flatten().toSet().size)
    }

    @Test
    fun `ace of spades holder leads first`() {
        val config = MatchConfig(mode = GameMode.SINGLE_PLAYER, totalRounds = 3)
        val match = RuleEngine.createNewMatch(config, random = Random(99))
        val starterHand = match.hands[match.roundStarterId].orEmpty()
        assertTrue(starterHand.contains(Card.ACE_OF_SPADES))
        assertEquals(match.roundStarterId, match.activePlayerId)
    }

    @Test
    fun `must follow led suit when holding it, otherwise any card is legal`() {
        val hand = listOf(
            Card(Suit.HEARTS, Rank.KING),
            Card(Suit.HEARTS, Rank.FOUR),
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.CLUBS, Rank.TEN)
        )

        val legalOnHearts = RuleEngine.getLegalPlays(hand, Suit.HEARTS)
        assertEquals(2, legalOnHearts.size)
        assertTrue(legalOnHearts.all { it.suit == Suit.HEARTS })

        val legalOnDiamonds = RuleEngine.getLegalPlays(hand, Suit.DIAMONDS)
        assertEquals(4, legalOnDiamonds.size)
    }

    @Test
    fun `spade trump beats led suit and highest spade wins`() {
        val trickWithTrump = listOf(
            PlayedCard("p0", Card(Suit.HEARTS, Rank.ACE)),
            PlayedCard("p1", Card(Suit.SPADES, Rank.TWO)), // Lowest Spade trumps Ace of Hearts!
            PlayedCard("p2", Card(Suit.HEARTS, Rank.QUEEN)),
            PlayedCard("p3", Card(Suit.CLUBS, Rank.KING))
        )
        val trumpWinner = RuleEngine.determineTrickWinner(trickWithTrump)
        assertEquals("p1", trumpWinner.playerId)
        assertEquals(Card(Suit.SPADES, Rank.TWO), trumpWinner.card)

        val trickWithoutTrump = listOf(
            PlayedCard("p0", Card(Suit.HEARTS, Rank.FIVE)),
            PlayedCard("p1", Card(Suit.DIAMONDS, Rank.ACE)), // Non-trump off-suit discard cannot win
            PlayedCard("p2", Card(Suit.HEARTS, Rank.QUEEN)),
            PlayedCard("p3", Card(Suit.CLUBS, Rank.KING))
        )
        val ledSuitWinner = RuleEngine.determineTrickWinner(trickWithoutTrump)
        assertEquals("p2", ledSuitWinner.playerId)
        assertEquals(Card(Suit.HEARTS, Rank.QUEEN), ledSuitWinner.card)
    }

    @Test
    fun `scoring rules match 2x exact, -1x missed variation, and 0-bid rules`() {
        assertEquals(8, RuleEngine.calculateRoundScore(bid = 4, tricksWon = 4))
        assertEquals(-1, RuleEngine.calculateRoundScore(bid = 4, tricksWon = 5))
        assertEquals(-1, RuleEngine.calculateRoundScore(bid = 4, tricksWon = 3))
        assertEquals(-2, RuleEngine.calculateRoundScore(bid = 4, tricksWon = 6))

        assertEquals(2, RuleEngine.calculateRoundScore(bid = 0, tricksWon = 0))
        assertEquals(-2, RuleEngine.calculateRoundScore(bid = 0, tricksWon = 1))
        assertEquals(-6, RuleEngine.calculateRoundScore(bid = 0, tricksWon = 3))
    }

    @Test
    fun `full 13-trick bot round completes cleanly and totals 13 tricks`() {
        val config = MatchConfig(
            mode = GameMode.SINGLE_PLAYER,
            totalRounds = 1,
            botDifficulty = BotDifficulty.MEDIUM
        )
        var state = RuleEngine.createNewMatch(config, random = Random(1234))

        // All 4 seats place bids via BotAi
        repeat(4) {
            val active = state.activePlayerId
            val bid = BotAi.chooseBid(state.hands[active].orEmpty(), BotDifficulty.MEDIUM, state.bids.values)
            state = RuleEngine.submitBid(state, active, bid)
        }
        assertEquals(GamePhase.PLAYING, state.phase)

        // Play all 13 tricks
        repeat(13) { trickIndex ->
            repeat(4) {
                val active = state.activePlayerId
                val card = BotAi.chooseCard(state, active, BotDifficulty.MEDIUM)
                state = RuleEngine.playCard(state, active, card)
            }
            assertEquals(GamePhase.TRICK_COMPLETE, state.phase)
            // Tricks won only updates once advanceAfterTrick completes (after card sweep animation)
            assertEquals(trickIndex, state.tricksWon.values.sum())
            state = RuleEngine.advanceAfterTrick(state)
            assertEquals(trickIndex + 1, state.tricksWon.values.sum())
        }

        assertEquals(GamePhase.MATCH_OVER, state.phase)
        assertEquals(13, state.tricksWon.values.sum())
        assertEquals(1, state.roundHistory.size)
    }

    @Test
    fun `first starter rotates clockwise on subsequent rounds`() {
        val config = MatchConfig(mode = GameMode.SINGLE_PLAYER, totalRounds = 3)
        var state = RuleEngine.createNewMatch(config, random = Random(1234))
        val round1Starter = state.roundStarterId

        repeat(4) {
            state = RuleEngine.submitBid(state, state.activePlayerId, 3)
        }
        repeat(13) {
            repeat(4) {
                val active = state.activePlayerId
                val card = BotAi.chooseCard(state, active, BotDifficulty.MEDIUM)
                state = RuleEngine.playCard(state, active, card)
            }
            state = RuleEngine.advanceAfterTrick(state)
        }
        assertEquals(GamePhase.ROUND_SUMMARY, state.phase)
        val round2State = RuleEngine.startNextRound(state, random = Random(5678))
        assertEquals(state.nextPlayerIdAfter(round1Starter), round2State.roundStarterId)
    }
}
