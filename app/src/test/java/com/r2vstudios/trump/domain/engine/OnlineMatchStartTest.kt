package com.r2vstudios.trump.domain.engine

import com.r2vstudios.trump.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class OnlineMatchStartTest {
    private val host = OnlineSeat(3, "host", "Alex", isHost = true)
    private val friend = OnlineSeat(0, "friend", "Sam", isReady = true)
    private val room = OnlineRoom("ABC123", host.playerId, seats = listOf(host, friend))

    @Test fun partnerMovesOppositeAndDealUsesCommittedSeatOrder() {
        val started = room.prepareStart("host", true, "friend")
        assertEquals(RoomStatus.IN_GAME, started.status)
        assertEquals(listOf(0, 1, 2, 3), started.seats.map { it.seatIndex })
        assertEquals("friend", started.seats[1].playerId)
        val match = started.deal(true)
        assertEquals(started.seats.map { it.playerId }, match.players.map { it.id })
        assertEquals(setOf("host", "friend"), match.sideOf("host").map { it.id }.toSet())
        assertEquals(52, match.hands.values.flatten().distinct().size)
        assertEquals(2, match.players.count { it.isBot })
        assertEquals(2, room.seats.size)
    }

    @Test fun awayHostIsReplacedOnceAndDoesNotTakeTheRoleBack() {
        val started = room.prepareStart("host", false, null)
        val moved = started.withReplacementHost("friend", "host", setOf("host"))
        assertEquals("friend", moved.hostId)
        assertEquals("friend", moved.seats.single { it.isHost }.playerId)
        assertEquals(started.seats.map { it.playerId }, moved.seats.map { it.playerId })
        // A second claim against the old host loses, and the returning host cannot retake a present host's role.
        assertThrows(IllegalStateException::class.java) { moved.withReplacementHost("third", "host", setOf("host")) }
        assertThrows(IllegalStateException::class.java) { moved.withReplacementHost("host", "friend", emptySet()) }
        // If the new host drops too, the returned player can take over.
        assertEquals("host", moved.withReplacementHost("host", "friend", setOf("friend")).hostId)
    }

    @Test fun hostStaysWhenPresentWaitingOrClaimedByABot() {
        val started = room.prepareStart("host", false, null)
        val bot = started.seats.first { it.isBot }.playerId
        assertThrows(IllegalStateException::class.java) { started.withReplacementHost("friend", "host", emptySet()) }
        assertThrows(IllegalStateException::class.java) { started.withReplacementHost(bot, "host", setOf("host")) }
        assertThrows(IllegalStateException::class.java) { started.withReplacementHost("stranger", "host", setOf("host")) }
        assertThrows(IllegalStateException::class.java) { room.withReplacementHost("friend", "host", setOf("host")) }
    }

    @Test fun waitingPlayersBlockPrivateStartOnly() {
        val waiting = room.copy(seats = listOf(host, friend.copy(isReady = false)))
        assertEquals(1, waiting.waitingForReady)
        assertThrows(IllegalStateException::class.java) { waiting.prepareStart("host", false, null) }
        val quick = waiting.copy(isPublicMatchmaking = true)
        assertEquals(4, quick.prepareStart("host", false, null).seats.size)
        assertThrows(IllegalStateException::class.java) { quick.prepareStart("host", true, null) }
    }

    @Test fun quickQueuesSeparateLengthsAndModesIncludingLegacyRooms() {
        val queues = listOf(3, 5).flatMap { rounds -> QuickMode.entries.map { QuickQueue(rounds, it) } }
        assertEquals(4, queues.map { it.key }.distinct().size)
        val legacy = room.copy(isPublicMatchmaking = true)
        assertEquals("3", legacy.queue.key)
        for (queue in queues) {
            val candidate = legacy.copy(totalRounds = queue.rounds, quickMode = queue.mode)
            assertEquals(listOf(queue), queues.filter { it.accepts(candidate) })
            assertFalse(queue.accepts(candidate.copy(isPublicMatchmaking = false)))
            assertFalse(queue.accepts(candidate.copy(status = RoomStatus.IN_GAME)))
        }
    }

    @Test fun randomTeamsUseTheCommittedSeatsForEveryHumanCount() {
        val players = listOf(host, friend, OnlineSeat(1, "third"), OnlineSeat(2, "fourth"))
        for (count in 1..4) {
            val table = room.copy(isPublicMatchmaking = true, quickMode = QuickMode.TEAM, seats = players.take(count))
            val started = table.prepareStart("host", true, null, kotlin.random.Random(42))
            val game = started.deal(true)
            assertEquals(4 - count, game.players.count { it.isBot })
            assertEquals(players.take(count).map { it.playerId }.toSet(),
                game.players.filterNot { it.isBot }.map { it.id }.toSet())
            assertEquals("host", started.seats.single { it.isHost }.playerId)
            started.seats.forEachIndexed { i, seat ->
                assertEquals(i, seat.seatIndex)
                assertEquals(seat.playerId, game.players[i].id)
                assertEquals(setOf(seat.playerId, started.seats[(i + 2) % 4].playerId),
                    game.sideOf(seat.playerId).map { it.id }.toSet())
            }
        }
    }

    @Test fun publicTeamsPitTwoHumansAgainstEachOtherWithBotPartnersAndRejectPartnerOverrides() {
        val table = room.copy(isPublicMatchmaking = true, quickMode = QuickMode.TEAM)
        assertThrows(IllegalStateException::class.java) { table.prepareStart("host", false, null) }
        assertThrows(IllegalStateException::class.java) { table.prepareStart("host", true, "friend") }
        val partners = (0..31).map { seed ->
            val started = table.prepareStart("host", true, null, kotlin.random.Random(seed))
            val game = started.deal(true)
            // The 2 humans must always be on opposing sides, never partnered against 2 bots.
            assertFalse("friend" in game.sideOf("host").map { it.id })
            started.seats[(started.seats.indexOfFirst { it.isHost } + 2) % 4].playerId
        }
        assertTrue(partners.all { it.startsWith("bot_seat_") })
    }

    @Test fun rejectsStaleStartRequests() {
        for (changed in listOf(
            room.copy(hostId = "friend"),
            room.copy(status = RoomStatus.IN_GAME),
            room.copy(seats = listOf(host)),
            room.copy(seats = listOf(host, friend.copy(seatIndex = 3)))
        )) {
            assertThrows(IllegalStateException::class.java) { changed.prepareStart("host", true, "friend") }
        }
    }

    @Test fun bothPartnersGetSameRankAndNeitherSideWinsDraw() {
        val match = room.prepareStart("host", true, "friend").deal(true)
        match.players.forEach { assertEquals(0, match.historyRank(it.id)) }
        val result = match.copy(scores = match.players.associate { it.id to (it.seatIndex % 2) })
        assertEquals(1, result.historyRank("friend"))
        assertEquals(1, result.historyRank("host"))
        assertEquals(2, result.historyRank(result.players.first().id))
    }

    @Test fun hostDepartureKeepsHandAndTransfersHostToRemainingHuman() {
        val started = room.prepareStart("host", true, "friend")
        val game = started.deal(true)
        assertTrue(game.hasOnlineSeat("abc123", "friend"))
        assertFalse(game.hasOnlineSeat("ABC123", "outsider"))
        assertFalse(game.hasOnlineSeat("WRONG", "friend"))
        val remaining = started.withoutMember("host")
        assertEquals("friend", remaining.hostId)
        assertEquals("friend", remaining.seats.single { it.isHost }.playerId)
        val changed = game.replaceDepartedPlayer("host")
        assertTrue(changed.playerById("host")!!.isBot)
        assertEquals(game.hands, changed.hands)
        assertEquals(changed, changed.replaceDepartedPlayer("host"))
        assertEquals(RoomStatus.FINISHED, remaining.withoutMember("friend").status)
        val done = game.copy(phase = GamePhase.MATCH_OVER)
        assertEquals(done, done.replaceDepartedPlayer("host"))
    }
}
