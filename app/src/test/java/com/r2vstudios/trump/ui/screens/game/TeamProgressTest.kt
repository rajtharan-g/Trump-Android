package com.r2vstudios.trump.ui.screens.game

import com.r2vstudios.trump.domain.engine.RuleEngine
import com.r2vstudios.trump.domain.model.GameMode
import com.r2vstudios.trump.domain.model.GamePhase
import com.r2vstudios.trump.domain.model.MatchConfig
import com.r2vstudios.trump.ui.components.TeamBidPreview
import com.r2vstudios.trump.ui.components.SeatTeam
import com.r2vstudios.trump.ui.components.teamScorecard
import org.junit.Assert.*
import org.junit.Test

class TeamProgressTest {
    private val game = RuleEngine.createNewMatch(
        MatchConfig(mode = GameMode.ONLINE_MULTIPLAYER, teamMode = true, totalRounds = 3)
    )
    private val me = game.players[1].id
    private val partner = game.players[3].id

    @Test fun previewAddsMySelectionOnceAndKeepsTheOtherTeamsBidsSeparate() {
        val preview = TeamBidPreview(tableTotal = 10, partnerBid = 3, selected = 4)
        assertEquals(14, preview.projectedTotal)
        assertEquals(7, preview.target)
        assertEquals(14, preview.exactPoints)
        assertNull(preview.copy(partnerBid = null).exactPoints)
        assertEquals(0, preview.copy(partnerBid = 0, selected = 0).exactPoints)
    }

    @Test fun liveScorecardCountsPendingBidsAndKeepsPairsTogether() {
        val live = game.copy(bids = mapOf(me to 3, game.players[0].id to 2))
        val card = live.teamScorecard(me)
        assertEquals(5, card.totalBids)
        assertTrue(card.rows.all { it.bid == null })
        assertEquals(listOf(me, partner), card.rows.single { it.team == SeatTeam.OURS }.members.map { it.id })
    }

    @Test fun summaryCountsEachBidOnceAndColorsFollowViewerEvenWhenBehind() {
        val ids = game.players.map { it.id }
        val done = RuleEngine.advanceAfterTrick(game.copy(
            phase = GamePhase.TRICK_COMPLETE, hands = emptyMap(), lastTrickWinnerId = ids[0],
            bids = ids.zip(listOf(3, 4, 4, 3)).toMap(),
            tricksWon = ids.zip(listOf(3, 3, 3, 3)).toMap()
        ))
        val card = done.teamScorecard(partner, done.roundHistory.last())
        assertEquals(14, card.totalBids)
        assertEquals(listOf(SeatTeam.THEIRS, SeatTeam.OURS), card.rows.map { it.team })
        assertEquals(listOf(partner, me), card.rows.last().members.map { it.id })
        assertEquals(listOf(14, -2), card.rows.map { it.delta })
        assertEquals(listOf(7, 6), card.rows.map { it.won })
    }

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
