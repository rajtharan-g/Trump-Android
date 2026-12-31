package com.r2vstudios.trump.domain.engine

import com.r2vstudios.trump.domain.model.*
import kotlin.random.Random

internal fun OnlineRoom.prepareStart(
    uid: String, teamMode: Boolean, partnerId: String?, random: Random = Random.Default
): OnlineRoom {
    check(hostId == uid) { "The room host changed. Please try again." }
    check(status == RoomStatus.WAITING) { "This table has already started." }
    if (isPublicMatchmaking) {
        check(teamMode == quickMode.teams && partnerId == null) { "Quick match mode changed." }
    }
    check(waitingForReady == 0) { "Wait for everyone to be ready." }
    check(seats.all { it.seatIndex in 0..3 } && seats.distinctBy { it.seatIndex }.size == seats.size &&
        seats.distinctBy { it.playerId }.size == seats.size) { "Invalid table seats." }
    val host = seats.singleOrNull { it.playerId == uid && !it.isBot } ?: error("Host seat missing.")
    val names = listOf("Aria", "Vikram", "Nova", "Kai")
    val full = MutableList(4) { index ->
        seats.firstOrNull { it.seatIndex == index } ?: OnlineSeat(
            seatIndex = index, playerId = "bot_seat_$index", displayName = "${names[index]} (Bot)",
            isBot = true, isReady = true
        )
    }
    if (partnerId != null) {
        val partner = seats.singleOrNull { teamMode && it.playerId == partnerId && !it.isBot && it.playerId != uid }
            ?: error("Your selected partner has left the table.")
        val opposite = (host.seatIndex + 2) % 4
        full[partner.seatIndex] = full[opposite].copy(seatIndex = partner.seatIndex)
        full[opposite] = partner.copy(seatIndex = opposite)
    } else if (teamMode) {
        // Assign humans across opposing teams first (0 vs 1, then 2, 3) so 2 humans face each other with bot partners.
        val humans = full.filter { !it.isBot }.toMutableList()
        val bots = full.filter { it.isBot }.toMutableList()
        if (isPublicMatchmaking) {
            humans.shuffle(random)
            bots.shuffle(random)
        }
        val ordered = (humans + bots).mapIndexed { index, seat -> seat.copy(seatIndex = index) }
        full.clear()
        full.addAll(ordered)
    }
    check(full.distinctBy { it.playerId }.size == 4) { "Invalid player IDs." }
    return copy(status = RoomStatus.IN_GAME, seats = full)
}

internal fun OnlineRoom.deal(teamMode: Boolean): MatchState = RuleEngine.createNewMatch(
    config = MatchConfig(
        mode = GameMode.ONLINE_MULTIPLAYER, totalRounds = totalRounds,
        botDifficulty = BotDifficulty.HARD, onlineRoomCode = roomCode,
        localPlayerId = hostId, teamMode = teamMode
    ),
    players = seats.map { seat ->
        Player(
            id = seat.playerId, name = seat.displayName, seatIndex = seat.seatIndex,
            isBot = seat.isBot, botDifficulty = BotDifficulty.HARD,
            avatarIcon = seat.avatarIcon, countryCode = seat.countryCode
        )
    }
)

internal fun OnlineRoom.withoutMember(playerId: String): OnlineRoom {
    if (seats.none { it.playerId == playerId }) return this
    val remaining = seats.filterNot { it.playerId == playerId }
    val firstHuman = remaining.firstOrNull { !it.isBot }
        ?: return copy(status = RoomStatus.FINISHED, seats = emptyList())
    val host = if (hostId == playerId) firstHuman.playerId else hostId
    return copy(hostId = host, seats = remaining.map { it.copy(isHost = it.playerId == host) })
}

/** Moves the host role from a disconnected host. Run this in a transaction so only one claim can win. */
internal fun OnlineRoom.withReplacementHost(
    claimantId: String, expectedHostId: String, awayPlayerIds: Set<String>
): OnlineRoom {
    check(status == RoomStatus.IN_GAME) { "This table is not in a match." }
    check(claimantId != expectedHostId && hostId == expectedHostId) { "The room host changed. Please try again." }
    check(expectedHostId in awayPlayerIds) { "The room host is back." }
    check(seats.any { it.playerId == claimantId && !it.isBot }) { "You are not seated at this table." }
    return copy(hostId = claimantId, seats = seats.map { it.copy(isHost = it.playerId == claimantId) })
}

internal fun MatchState.replaceDepartedPlayer(playerId: String): MatchState {
    if (phase == GamePhase.MATCH_OVER) return this
    return copy(players = players.map { player ->
        if (player.id != playerId || player.isBot) player
        else player.copy(
            isBot = true, isLocalHuman = false, isAutoBot = false,
            name = player.name.removeSuffix(" (Bot)") + " (Bot)"
        )
    })
}
