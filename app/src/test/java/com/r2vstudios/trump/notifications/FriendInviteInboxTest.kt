package com.r2vstudios.trump.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendInviteInboxTest {

    private fun invite(from: String, code: String, sentAt: Long) = AppNotification(
        id = "$from-$code",
        title = "Game invitation",
        body = "$from invited you to play",
        category = NotificationCategory.TABLE_INVITE,
        roomCode = code,
        createdAtEpochMs = sentAt,
        inviteFrom = from,
        inviteUntilMs = sentAt + 600
    )

    @Test
    fun `a live invite can be joined and does not add an unread badge`() {
        val saved = emptyList<AppNotification>().withFriendInvite(invite("amy", "AAA111", 1_000), now = 1_100).single()
        assertTrue(saved.canJoin(1_100))
        assertTrue(saved.isRead)
        assertFalse(saved.canJoin(1_600))
    }

    @Test
    fun `an unanswered invite becomes missed and unread`() {
        val live = emptyList<AppNotification>().withFriendInvite(invite("amy", "AAA111", 1_000), now = 1_100)
        assertEquals(live, live.withMissedInvites(1_599))
        val missed = live.withMissedInvites(1_600).single()
        assertEquals(InviteStatus.MISSED, missed.inviteStatus)
        assertFalse(missed.isRead)
        // Reading it is not undone by the next check.
        val read = listOf(missed.copy(isRead = true))
        assertEquals(read, read.withMissedInvites(9_999))
    }

    @Test
    fun `a newer invite replaces only that friend's live one`() {
        val items = emptyList<AppNotification>()
            .withFriendInvite(invite("amy", "AAA111", 1_000), 1_000)
            .withFriendInvite(invite("ben", "BBB111", 1_100), 1_100)
            .withFriendInvite(invite("amy", "AAA222", 1_200), 1_200)
        assertEquals(listOf("AAA222", "BBB111"), items.map { it.roomCode })
        val later = items.withFriendInvite(invite("amy", "AAA333", 5_000), 5_000)
        assertEquals(listOf("AAA333", "AAA222", "BBB111"), later.map { it.roomCode })
    }

    @Test
    fun `an answer is kept after the invite expires`() {
        val items = emptyList<AppNotification>()
            .withFriendInvite(invite("amy", "AAA111", 1_000), 1_000)
            .withFriendInvite(invite("ben", "BBB111", 1_100), 1_100)
            .withInviteAnswer("AAA111", InviteStatus.JOINED)
            .withMissedInvites(9_999)
        assertEquals(listOf(InviteStatus.MISSED, InviteStatus.JOINED), items.map { it.friendInviteStatus(9_999) })
    }

    @Test
    fun `other notifications are untouched`() {
        val push = AppNotification(title = "Table", body = "Join", roomCode = "CCC111", category = NotificationCategory.TABLE_INVITE)
        assertTrue(push.canJoin(Long.MAX_VALUE))
        assertEquals(listOf(push), listOf(push).withMissedInvites(Long.MAX_VALUE).withInviteAnswer("CCC111", InviteStatus.DECLINED))
    }
}
