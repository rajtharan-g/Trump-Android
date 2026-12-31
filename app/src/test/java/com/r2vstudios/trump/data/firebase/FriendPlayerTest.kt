package com.r2vstudios.trump.data.firebase

import com.r2vstudios.trump.R
import com.r2vstudios.trump.ui.screens.friends.FriendsUiState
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

    @Test
    fun `online friends come first and other relationships are left out`() {
        val list = listOf(
            FriendPlayer("a", "@amy", FriendState.FRIEND),
            FriendPlayer("z", "@zed", FriendState.FRIEND),
            FriendPlayer("b", "@Ben", FriendState.FRIEND),
            FriendPlayer("c", "@cat", FriendState.INCOMING),
            FriendPlayer("d", "@dan", FriendState.BLOCKED)
        )
        assertEquals(listOf("z", "a", "b"), list.friendsOnlineFirst(setOf("z", "c")).map { it.uid })
    }

    @Test
    fun `friends show their player name and fall back to the username`() {
        val friend = FriendPlayer("a", "@amy_01", FriendState.FRIEND)
        assertEquals("@amy_01", friend.displayName)
        assertEquals("Amy Lee", friend.copy(profile = friendProfile(" Amy  Lee ", "IN")).displayName)
        for (name in listOf(null, "", "Player", "amy@example.com")) {
            assertEquals("@amy_01", friend.copy(profile = friendProfile(name, null)).displayName)
        }
        assertEquals("", friendProfile("Amy", null).countryCode)
    }

    @Test
    fun `names are only shown for confirmed friends`() {
        val profiles = mapOf("a" to friendProfile("Amy Lee", "IN"), "b" to friendProfile("Ben Roy", "US"))
        val state = FriendsUiState(
            list = FriendList("me", listOf(
                FriendPlayer("a", "@amy", FriendState.FRIEND),
                FriendPlayer("b", "@ben", FriendState.INCOMING)
            )),
            profiles = profiles
        )
        assertEquals(listOf("Amy Lee", "@ben"), state.players.map { it.displayName })
    }

    @Test
    fun `default usernames are always valid and never use an email`() {
        assertEquals("rajtharan_gopal", defaultUsername("Rajtharan Gopal"))
        assertEquals("jose_01", defaultUsername("José 01"))
        assertEquals("player", defaultUsername("someone@gmail.com"))
        for (name in listOf("", "ab", "ராஜ்", "♠♠♠", "A very long player name indeed", "x".repeat(40), "abcdefghijklmn opqrst uvw")) {
            for (digits in listOf(null, 1234)) {
                val username = defaultUsername(name, digits)
                assertTrue(username, username.matches(Regex("[a-z0-9_]{3,20}")))
            }
        }
    }
}
