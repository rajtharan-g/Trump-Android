package com.r2vstudios.trump.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrickSchoolLessonTest {
    @Test
    fun resolvesPersistedLessonIds() {
        assertEquals(TrickSchoolLesson.FOLLOW_SUIT, TrickSchoolLesson.fromId("follow_suit"))
        assertEquals(TrickSchoolLesson.USE_TRUMP, TrickSchoolLesson.fromId("use_trump"))
        assertEquals(TrickSchoolLesson.MAKE_BID, TrickSchoolLesson.fromId("make_bid"))
        assertEquals(TrickSchoolLesson.TEAM_PLAY, TrickSchoolLesson.fromId("team_play"))
        assertNull(TrickSchoolLesson.fromId("old_lesson"))
    }

    @Test
    fun additionalSavedLessonIdsDoNotBlockGraduation() {
        val savedIds = setOf("follow_suit", "use_trump", "make_bid", "old_lesson")

        assertFalse(TrickSchoolLesson.areAllCompleted(savedIds))
        assertTrue(TrickSchoolLesson.areAllCompleted(savedIds + "team_play"))
    }
}
