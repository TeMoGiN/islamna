package com.temoogin.nadi

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/**
 * The day a clock changes, a prayer's instant must still read back as the clock time
 * the app shows for it. The naive sum (midnight plus the hour) is an hour out on those
 * two days, which is why the offset correction exists.
 */
class DstInstantTest {

    private fun midnightOf(tz: TimeZone, year: Int, month: Int, day: Int): Long =
        Calendar.getInstance(tz).apply {
            clear()
            set(year, month, day, 0, 0, 0)
        }.timeInMillis

    private fun assertReadsBack(tzId: String, year: Int, month: Int, day: Int) {
        val tz = TimeZone.getTimeZone(tzId)
        val midnight = midnightOf(tz, year, month, day)
        // the offset the day runs on, which is what the times are computed with
        val dayOffset = tz.getOffset(midnight + 12L * 3_600_000L) / 3_600_000.0
        for (hours in listOf(5.25, 12.0, 13.2, 18.75, 20.5)) {
            val at = PrayerMath.instantOf(midnight, hours, tz)
            val back = Calendar.getInstance(tz).apply { timeInMillis = at }
            val local = back.get(Calendar.HOUR_OF_DAY) + back.get(Calendar.MINUTE) / 60.0
            assertEquals(
                "$tzId $year-$month-$day at $hours (day offset $dayOffset)",
                hours, local, 1.0 / 60.0
            )
        }
    }

    @Test
    fun springForwardDay() = assertReadsBack("Europe/London", 2026, Calendar.MARCH, 29)

    @Test
    fun autumnBackDay() = assertReadsBack("Europe/London", 2026, Calendar.OCTOBER, 25)

    @Test
    fun aNormalDayInCairo() = assertReadsBack("Africa/Cairo", 2026, Calendar.DECEMBER, 22)

    @Test
    fun aNormalDayInNewYork() = assertReadsBack("America/New_York", 2026, Calendar.JUNE, 15)
}
