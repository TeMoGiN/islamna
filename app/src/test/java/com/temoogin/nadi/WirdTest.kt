package com.temoogin.nadi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The daily wird: one count per page per day, and a streak that survives a miss. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WirdTest {

    private fun ctx() = RuntimeEnvironment.getApplication()

    @Test
    fun aPageCountsOnceADay() {
        val c = ctx()
        Wird.setTarget(c, 3)
        Wird.record(c, 5, "2026-12-12")
        Wird.record(c, 5, "2026-12-12")
        Wird.record(c, 6, "2026-12-12")
        assertEquals(2, Wird.readToday(c, "2026-12-12"))
        assertFalse(Wird.status(c, "2026-12-12").doneToday)
        Wird.record(c, 7, "2026-12-12")
        assertTrue(Wird.status(c, "2026-12-12").doneToday)
        assertEquals(1, Wird.streak(c))
    }

    @Test
    fun theDayRollsOverByItself() {
        val c = ctx()
        Wird.setTarget(c, 2)
        Wird.record(c, 5, "2026-12-12")
        Wird.record(c, 6, "2026-12-12")
        assertEquals(0, Wird.readToday(c, "2026-12-13"))
        assertFalse(Wird.status(c, "2026-12-13").doneToday)
    }

    @Test
    fun finishingTwoDaysInARowGrowsTheStreak() {
        val c = ctx()
        Wird.setTarget(c, 1)
        Wird.record(c, 5, "2026-12-11")
        Wird.record(c, 6, "2026-12-12")
        assertEquals(2, Wird.streak(c))
        // and a missed day starts it again at one
        Wird.record(c, 9, "2026-12-15")
        assertEquals(1, Wird.streak(c))
    }

    @Test
    fun aJuzIsTwentyPages() {
        assertEquals(20, Wird.PAGES_PER_JUZ)
        val c = ctx()
        Wird.setTarget(c, Wird.PAGES_PER_JUZ)
        for (p in 1..20) Wird.record(c, p, "2026-12-12")
        assertTrue(Wird.status(c, "2026-12-12").doneToday)
        assertEquals(20, Wird.readToday(c, "2026-12-12"))
    }

    @Test
    fun theCompletionIsAnnouncedOnceOnThatDay() {
        val c = ctx()
        Wird.setTarget(c, 2)
        assertTrue(Wird.announceOnce(c, "2026-12-12"))
        assertFalse(Wird.announceOnce(c, "2026-12-12"))
        // a new day says it again
        assertTrue(Wird.announceOnce(c, "2026-12-13"))
    }

    @Test
    fun anyNumberOfPagesCanBeTheTarget() {
        val c = ctx()
        Wird.setTarget(c, 7)
        assertEquals(7, Wird.target(c))
        for (p in 1..6) Wird.record(c, p, "2026-12-12")
        assertFalse(Wird.status(c, "2026-12-12").doneToday)
        Wird.record(c, 7, "2026-12-12")
        assertTrue(Wird.status(c, "2026-12-12").doneToday)
    }

    @Test
    fun turningTheTargetOffStopsTheCounterShowingADoneWird() {
        val c = ctx()
        Wird.setTarget(c, 1)
        Wird.record(c, 5, "2026-12-12")
        assertTrue(Wird.status(c, "2026-12-12").doneToday)
        Wird.setTarget(c, Wird.TARGET_OFF)
        assertFalse(Wird.status(c, "2026-12-12").doneToday)
    }
}
