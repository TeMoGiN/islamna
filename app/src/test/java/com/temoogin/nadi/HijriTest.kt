package com.temoogin.nadi

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

/** The Hijri line, printed for dates whose Hijri equivalent is known. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HijriTest {

    private fun at(year: Int, month: Int, day: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo"))
        cal.set(year, month - 1, day, 12, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    @Test
    fun printsKnownDates() {
        val ctx = RuntimeEnvironment.getApplication()
        val dates = listOf(
            Triple(2025, 6, 25), Triple(2025, 6, 26), Triple(2026, 12, 11),
            Triple(2024, 3, 11), Triple(2025, 3, 1)
        )
        for ((y, m, d) in dates) {
            println("HIJRI $y-$m-$d -> ${Hijri.format(ctx, at(y, m, d), true)} | latin: ${Hijri.format(ctx, at(y, m, d), false)}")
        }
    }
}
