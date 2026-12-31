package com.r2vstudios.trump.domain.engine

import com.r2vstudios.trump.domain.model.*
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class PlayModeTest {
    @Test fun friendsIndividual() = friends(false)
    @Test fun friendsTeam() = friends(true)
    @Test fun botsIndividual() = bots(false)
    @Test fun botsTeam() = bots(true)

    private fun friends(teams: Boolean) {
        for (rounds in listOf(3, 5)) {
            val config = MatchConfig.online(rounds, "ROOM42", "host", isPublic = false, teamMode = teams)
            assertEquals(GameMode.ONLINE_MULTIPLAYER, config.mode)
            assertEquals("ROOM42", config.onlineRoomCode)
            assertEquals("host", config.localPlayerId)
            val seats = listOf("host", "left", "friend", "right").mapIndexed { index, id ->
                Player(id, id, index, isBot = rounds == 3 && index % 2 == 1)
            }
            checkMatch(config, seats, teams, rounds, BotDifficulty.HARD)
        }
    }

    private fun bots(teams: Boolean) {
        for (rounds in listOf(3, 5)) for (difficulty in BotDifficulty.entries) {
            val config = MatchConfig.withBots(rounds, "Alex", difficulty, teamMode = teams)
            assertEquals(GameMode.SINGLE_PLAYER, config.mode)
            val seats = RuleEngine.buildPlayers(config)
            assertEquals("Alex", seats.single { !it.isBot }.name)
            assertEquals(3, seats.count { it.isBot })
            checkMatch(config, seats, teams, rounds, if (teams) BotDifficulty.HARD else difficulty)
        }
    }

    @Test fun practiceStaysIndividualAndPublicTeamsAreSupported() {
        assertFalse(Json.decodeFromString(MatchConfig.serializer(), "{}").teamMode)
        assertFalse(MatchConfig.withBots(3, "Alex", BotDifficulty.MEDIUM).teamMode)
        val practice = MatchConfig.withBots(3, "", BotDifficulty.EASY, guidedPractice = true)
        assertTrue(practice.isGuidedPractice)
        assertFalse(practice.teamMode)
        assertEquals(BotDifficulty.EASY, practice.botDifficulty)
        assertTrue(MatchConfig.online(5, "PUBLIC", "uid", isPublic = true, teamMode = true).teamMode)
    }

    private fun checkMatch(config: MatchConfig, seats: List<Player>, teams: Boolean, rounds: Int, level: BotDifficulty) {
        val rng = Random(77)
        var state = RuleEngine.createNewMatch(config, seats, random = rng)
        assertEquals(level, config.botDifficulty)
        assertEquals(rounds, state.totalRounds)
        repeat(rounds) { round ->
            assertEquals(teams, state.config.teamMode)
            assertEquals(GamePhase.BIDDING, state.phase)
            assertEquals(round + 1, state.currentRound)
            val previous = state.scores
            for (player in state.players) {
                if (player.isBot) assertEquals(level, state.difficultyFor(player))
                val expected = if (teams) setOf(player.id, seats[(player.seatIndex + 2) % 4].id) else setOf(player.id)
                assertEquals(expected, state.sideOf(player.id).map { it.id }.toSet())
            }
            repeat(4) {
                val id = state.activePlayerId
                state = RuleEngine.submitBid(state, id, BotAi.chooseBid(state, id, level))
            }
            repeat(13) { trick ->
                repeat(4) {
                    val id = state.activePlayerId
                    val card = BotAi.chooseCard(state, id, level, rng)
                    assertTrue(card in RuleEngine.getLegalPlays(state.hands.getValue(id), state.ledSuit))
                    state = RuleEngine.playCard(state, id, card)
                }
                state = RuleEngine.advanceAfterTrick(state)
                if (trick == 5) {
                    val saved = Json.encodeToString(MatchState.serializer(), state)
                    val restored = Json.decodeFromString(MatchState.serializer(), saved)
                    assertEquals(state, restored)
                    state = restored
                }
            }
            assertEquals(13, state.tricksWon.values.sum())
            for (seat in seats) {
                val ids = if (teams) listOf(seat.id, seats[(seat.seatIndex + 2) % 4].id) else listOf(seat.id)
                val bid = ids.sumOf { state.bids.getValue(it) }
                val won = ids.sumOf { state.tricksWon.getValue(it) }
                val delta = when {
                    !teams -> RuleEngine.calculateRoundScore(bid, won)
                    bid == won -> 2 * bid
                    else -> -2 * abs(bid - won)
                }
                assertEquals(previous.getValue(seat.id) + delta, state.scores[seat.id])
                assertEquals(if (teams) 2 else 4, state.standings(seat.id).size)
                assertEquals(delta, state.roundHistory.last().results.single { it.playerId == seat.id }.roundDelta)
            }
            if (round + 1 < rounds) state = RuleEngine.startNextRound(state, rng)
        }
        assertEquals(GamePhase.MATCH_OVER, state.phase)
    }
}
