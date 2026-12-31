package com.r2vstudios.trump.ui.screens.game

import com.r2vstudios.trump.domain.engine.RuleEngine
import com.r2vstudios.trump.domain.model.GameMode
import com.r2vstudios.trump.domain.model.GamePhase
import com.r2vstudios.trump.domain.model.MatchConfig
import org.junit.Assert.*
import org.junit.Test

class TeamProgressTest {
    private val game = RuleEngine.createNewMatch(
        MatchConfig(mode = GameMode.ONLINE_MULTIPLAYER, teamMode = true, totalRounds = 3)
    )
    private val me = game.players[1].id
    private val partner = game.players[3].id

    @Test fun partialBidIsDistinctFromZero() {
        val partial = game.copy(bids = mapOf(me to 0))
        assertNull(partial.teamProgress(me).target)
        assertEquals(0, partial.copy(bids = mapOf(me to 0, partner to 0)).teamProgress(me).target)
    }

    @Test fun partnerWinIsVisibleImmediatelyAndCountedOnce() {
        val won = game.copy(
            phase = GamePhase.TRICK_COMPLETE, lastTrickWinnerId = partner,
            bids = mapOf(me to 1, partner to 2), tricksWon = mapOf(me to 2)
        )
        assertEquals(TeamProgress(3, 3, true), won.teamProgress(me))
        assertEquals(TeamProgress(3, 3, false), won.teamProgress(partner))
        assertEquals(TeamProgress(null, 0, false), won.teamProgress(game.players[0].id))
        assertEquals(TeamProgress(3, 3, false), RuleEngine.advanceAfterTrick(won).teamProgress(me))
    }
}
