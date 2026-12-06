package com.rajtharangopal.trump.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class Suit(
    val symbol: String,
    val displayName: String,
    val isRed: Boolean,
    val sortOrder: Int
) {
    SPADES(symbol = "♠", displayName = "Spades", isRed = false, sortOrder = 0),
    HEARTS(symbol = "♥", displayName = "Hearts", isRed = true, sortOrder = 1),
    CLUBS(symbol = "♣", displayName = "Clubs", isRed = false, sortOrder = 2),
    DIAMONDS(symbol = "♦", displayName = "Diamonds", isRed = true, sortOrder = 3)
}

@Serializable
enum class Rank(
    val value: Int,
    val shortLabel: String
) {
    TWO(2, "2"),
    THREE(3, "3"),
    FOUR(4, "4"),
    FIVE(5, "5"),
    SIX(6, "6"),
    SEVEN(7, "7"),
    EIGHT(8, "8"),
    NINE(9, "9"),
    TEN(10, "10"),
    JACK(11, "J"),
    QUEEN(12, "Q"),
    KING(13, "K"),
    ACE(14, "A")
}

@Serializable
data class Card(
    val suit: Suit,
    val rank: Rank
) {
    val id: String get() = "${suit.name}_${rank.value}"
    val shortText: String get() = "${suit.symbol}${rank.shortLabel}"

    companion object {
        val ACE_OF_SPADES = Card(Suit.SPADES, Rank.ACE)

        fun fromId(id: String): Card? {
            val parts = id.split("_")
            if (parts.size != 2) return null
            val suit = Suit.entries.firstOrNull { it.name == parts[0] } ?: return null
            val rankValue = parts[1].toIntOrNull() ?: return null
            val rank = Rank.entries.firstOrNull { it.value == rankValue } ?: return null
            return Card(suit, rank)
        }
    }
}

object Deck {
    fun standard52(): List<Card> = buildList(52) {
        for (suit in Suit.entries) {
            for (rank in Rank.entries) {
                add(Card(suit, rank))
            }
        }
    }
}
