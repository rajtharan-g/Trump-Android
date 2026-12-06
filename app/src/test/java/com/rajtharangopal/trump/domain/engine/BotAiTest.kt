package com.rajtharangopal.trump.domain.engine

import com.rajtharangopal.trump.domain.model.BotDifficulty
import com.rajtharangopal.trump.domain.model.Card
import com.rajtharangopal.trump.domain.model.Rank
import com.rajtharangopal.trump.domain.model.Suit
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BotAiTest {

    @Test
    fun `strong hand with aces produces non-zero bid within hand size`() {
        val hand = listOf(
            Card(Suit.SPADES, Rank.ACE),
            Card(Suit.SPADES, Rank.KING),
            Card(Suit.SPADES, Rank.QUEEN),
            Card(Suit.HEARTS, Rank.ACE),
            Card(Suit.CLUBS, Rank.ACE),
            Card(Suit.DIAMONDS, Rank.TWO),
            Card(Suit.DIAMONDS, Rank.THREE),
            Card(Suit.DIAMONDS, Rank.FOUR),
            Card(Suit.CLUBS, Rank.FOUR),
            Card(Suit.CLUBS, Rank.FIVE),
            Card(Suit.HEARTS, Rank.SIX),
            Card(Suit.HEARTS, Rank.SEVEN),
            Card(Suit.HEARTS, Rank.EIGHT)
        )
        val bid = BotAi.chooseBid(hand, BotDifficulty.HARD, random = Random(7))
        assertTrue("Expected bid >= 3 but got $bid", bid in 3..13)
    }

    @Test
    fun `weak hand produces low bid`() {
        val hand = listOf(
            Card(Suit.SPADES, Rank.TWO),
            Card(Suit.SPADES, Rank.THREE),
            Card(Suit.SPADES, Rank.FOUR),
            Card(Suit.HEARTS, Rank.TWO),
            Card(Suit.HEARTS, Rank.FIVE),
            Card(Suit.HEARTS, Rank.SIX),
            Card(Suit.CLUBS, Rank.TWO),
            Card(Suit.CLUBS, Rank.FOUR),
            Card(Suit.CLUBS, Rank.SEVEN),
            Card(Suit.DIAMONDS, Rank.THREE),
            Card(Suit.DIAMONDS, Rank.FIVE),
            Card(Suit.DIAMONDS, Rank.EIGHT),
            Card(Suit.DIAMONDS, Rank.NINE)
        )
        val bid = BotAi.chooseBid(hand, BotDifficulty.MEDIUM, random = Random(7))
        assertTrue("Expected bid <= 1 but got $bid", bid in 0..1)
    }
}
