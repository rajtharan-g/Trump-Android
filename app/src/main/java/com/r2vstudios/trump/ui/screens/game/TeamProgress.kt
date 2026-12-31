package com.r2vstudios.trump.ui.screens.game

import com.r2vstudios.trump.domain.model.GamePhase
import com.r2vstudios.trump.domain.model.MatchState

internal data class TeamProgress(
    val target: Int?,
    val won: Int,
    val partnerWon: Boolean
)

internal fun MatchState.teamProgress(viewerId: String): TeamProgress {
    val pair = sideOf(viewerId)
    // The engine credits a completed trick when the next trick starts.
    val pending = lastTrickWinnerId?.takeIf { phase == GamePhase.TRICK_COMPLETE }
    val ours = pair.any { it.id == pending }
    return TeamProgress(
        target = sideBid(viewerId).takeIf { pair.all { it.id in bids } },
        won = sideWon(viewerId) + if (ours) 1 else 0,
        partnerWon = ours && pending != viewerId
    )
}
