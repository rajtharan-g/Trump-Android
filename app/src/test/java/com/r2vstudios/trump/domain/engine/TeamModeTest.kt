package com.r2vstudios.trump.domain.engine

import com.r2vstudios.trump.domain.model.*
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class TeamModeTest {
    private fun game(seed: Int = 1) = RuleEngine.createNewMatch(
        MatchConfig(mode = GameMode.ONLINE_MULTIPLAYER, teamMode = true, totalRounds = 2),
        random = Random(seed)
    )

    @Test fun exactAndMisses() {
        assertEquals(14, RuleEngine.calculateTeamScore(7, 7))
        assertEquals(4, RuleEngine.calculateTeamScore(0, 0))
        assertEquals(-4, RuleEngine.calculateTeamScore(0, 2))
        for (miss in 1..6) {
            assertEquals(-miss, RuleEngine.calculateTeamScore(7, 7 - miss))
            assertEquals(-miss, RuleEngine.calculateTeamScore(7, 7 + miss))
        }
    }

    @Test fun partnerCompensationAndSharedStandings() {
        val end = game().copy(
            phase = GamePhase.TRICK_COMPLETE, hands = emptyMap(),
            bids = mapOf("p0" to 4, "p2" to 3, "p1" to 2, "p3" to 3),
            tricksWon = mapOf("p0" to 2, "p2" to 4, "p1" to 3, "p3" to 3),
            lastTrickWinnerId = "p2"
        )
        val done = RuleEngine.advanceAfterTrick(end)
        assertEquals(mapOf("p0" to 14, "p2" to 14, "p1" to -1, "p3" to -1), done.scores)
        assertEquals("p2", done.standings("p2").first().id)
        assertEquals(2, done.standings("p1").size)
        assertEquals(5, done.tricksWon["p2"])
        assertTrue(done.roundHistory.single().results.single { it.playerId == "p2" }.isExactHit)
    }

    @Test fun protectsPartnerAndTargetsCombinedBid() {
        val ace = Card(Suit.HEARTS, Rank.ACE)
        val low = Card(Suit.HEARTS, Rank.TWO)
        val king = Card(Suit.HEARTS, Rank.KING)
        val state = game().copy(
            hands = mapOf("p0" to listOf(low, ace)),
            tricksWon = mapOf("p0" to 1), bids = mapOf("p0" to 1, "p2" to 1)
        )
        fun play(leader: String, s: MatchState) = BotAi.chooseCard(
            s.copy(currentTrick = listOf(PlayedCard(leader, king))), "p0", BotDifficulty.EASY
        )
        assertEquals(low, play("p2", state))
        assertEquals(ace, play("p1", state))
        assertEquals(low, play("p1", state.copy(tricksWon = mapOf("p0" to 2))))
    }

    @Test fun onlineHardAndPracticeDifficulty() {
        for (mode in GameMode.entries) {
            val state = RuleEngine.createNewMatch(MatchConfig(mode = mode, botDifficulty = BotDifficulty.EASY))
            val bot = state.players.first { it.isBot }
            assertEquals(if (mode == GameMode.ONLINE_MULTIPLAYER) BotDifficulty.HARD else BotDifficulty.EASY,
                state.difficultyFor(bot))
        }
    }

    @Test fun avoidsUnreachableTeamBids() {
        val state = game().copy(bids = mapOf("p0" to 13))
        assertEquals(0, BotAi.chooseBid(state, "p2", BotDifficulty.HARD))
    }

    @Test fun entireMatchesWithSerializationAndRoundReset() {
        repeat(50) { seed ->
            var state = game(seed)
            repeat(2) { round ->
                assertTrue(state.completedPlays.isEmpty())
                repeat(4) {
                    val id = state.activePlayerId
                    state = RuleEngine.submitBid(state, id,
                        BotAi.chooseBid(state, id, BotDifficulty.HARD))
                }
                repeat(13) {
                    repeat(4) {
                        val id = state.activePlayerId
                        val card = BotAi.chooseCard(state, id, BotDifficulty.HARD)
                        assertTrue(card in RuleEngine.getLegalPlays(state.hands.getValue(id), state.ledSuit))
                        state = RuleEngine.playCard(state, id, card)
                    }
                    state = RuleEngine.advanceAfterTrick(state)
                }
                state = Json.decodeFromString(MatchState.serializer(), Json.encodeToString(MatchState.serializer(), state))
                assertTrue(state.config.teamMode)
                assertEquals(52, state.completedPlays.size)
                assertEquals(13, state.tricksWon.values.sum())
                assertEquals(state.scores["p0"], state.scores["p2"])
                assertEquals(state.scores["p1"], state.scores["p3"])
                if (round == 0) state = RuleEngine.startNextRound(state, Random(seed + 100))
            }
            assertEquals(GamePhase.MATCH_OVER, state.phase)
        }
    }
}
