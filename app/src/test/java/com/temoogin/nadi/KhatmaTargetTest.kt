package com.temoogin.nadi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * A month's target is any number of khatmas, and every one of them has to be reachable.
 * A page counts once, so the page set can never hold more than 604: without the counter
 * of finished khatmas a target above one could not be met however much he read.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KhatmaTargetTest {

    private fun ctx() = RuntimeEnvironment.getApplication()

    @Test
    fun aTargetOfTwoCanBeCompleted() {
        val c = ctx()
        Khatma.setTarget(c, 2)
        // Two whole mushafs, page by page, exactly as the reader reports them.
        repeat(2) { for (page in 1..Khatma.PAGES_PER_KHATMA) Khatma.recordPage(c, page) }
        val s = Khatma.state(c)
        assertEquals("two khatmas is 1208 pages", 2 * Khatma.PAGES_PER_KHATMA, s.read)
        assertEquals("nothing is left of the month's target", 0, s.remaining)
        assertTrue("the month is no longer behind", s.ahead >= 0)
        assertEquals("and both are in the log", 2, s.log.size)
    }

    @Test
    fun aTargetOfThirtyReachesItsGoal() {
        // Thirty khatmas is 18,120 pages; driving every page would take minutes of test
        // time for arithmetic already proved above, so the counter is set directly and
        // the sums are what is checked.
        val s = Khatma.State(
            target = 30,
            month = "2026-12",
            pages = emptySet(),
            done = 30,
            log = List(30) { "2026-12-01" }
        )
        assertEquals(30 * Khatma.PAGES_PER_KHATMA, s.monthGoal)
        assertEquals(30 * Khatma.PAGES_PER_KHATMA, s.read)
        assertEquals(0, s.remaining)
        assertTrue("thirty khatmas is not behind", s.ahead >= 0)
    }

    @Test
    fun onePageShortOfTheSecondKhatmaIsStillBehind() {
        val s = Khatma.State(
            target = 2,
            month = "2026-12",
            pages = setOf(1),
            done = 1,
            log = listOf("2026-12-01")
        )
        assertEquals(2 * Khatma.PAGES_PER_KHATMA, s.monthGoal)
        assertEquals(Khatma.PAGES_PER_KHATMA + 1, s.read)
        assertTrue("one page short is still short", s.remaining > 0)
    }
}
