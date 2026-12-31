package com.r2vstudios.trump.data.firebase

import com.r2vstudios.trump.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendPlayerTest {

    @Test
    fun `hasInvite is true only for confirmed friends with active non-expired code`() {
        val now = 1_000_000L
        val active = FriendPlayer(
            uid = "alice",
            name = "@alice",
            state = FriendState.FRIEND,
            inviteCode = "ABC123",
            inviteUntilMs = now + 60_000L
        )
        assertTrue(active.hasInvite(now))
        assertFalse(active.hasInvite(now + 60_000L))
        assertFalse(active.copy(inviteCode = null).hasInvite(now))
        assertFalse(active.copy(state = FriendState.INCOMING).hasInvite(now))
        assertFalse(active.copy(state = FriendState.BLOCKED).hasInvite(now))
    }

    @Test
    fun `friendError maps FriendException and unknown errors`() {
        assertEquals(R.string.friends_taken, FriendException(R.string.friends_taken).friendError())
        assertEquals(R.string.friends_failed, IllegalStateException("boom").friendError())
    }
}
