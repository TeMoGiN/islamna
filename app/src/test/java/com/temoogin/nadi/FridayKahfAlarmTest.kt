package com.temoogin.nadi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

/** The Friday reminder lands an hour after Jumu'ah, on the day he is living in. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FridayKahfAlarmTest {

    private fun fridayNoonMillis(tz: TimeZone): Long {
        val c = Calendar.getInstance(tz)
        // a Wednesday, so the next Friday is two days out
        while (c.get(Calendar.DAY_OF_WEEK) != Calendar.WEDNESDAY) c.add(Calendar.DAY_OF_MONTH, 1)
        c.set(Calendar.HOUR_OF_DAY, 12); c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    @Test
    fun theAlarmIsAnHourAfterJumuahOnAFriday() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        val tz = TimeZone.getTimeZone(Prefs(app).city().timeZone)
        val now = fridayNoonMillis(tz)
        val at = FridayKahfAlarm.nextFireAt(app, now)!!
        val c = Calendar.getInstance(tz)
        c.timeInMillis = at
        assertEquals("not a Friday", Calendar.FRIDAY, c.get(Calendar.DAY_OF_WEEK))
        assertTrue("the reminder is not in the afternoon", c.get(Calendar.HOUR_OF_DAY) in 12..18)

        // an hour after that day's dhuhr, to the minute
        val city = Prefs(app).city()
        val day = Calendar.getInstance(tz).apply {
            timeInMillis = at
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val times = PrayerMath.forDate(
            day.get(Calendar.YEAR), day.get(Calendar.MONTH) + 1, day.get(Calendar.DAY_OF_MONTH),
            city.latitude, city.longitude, tz.getOffset(day.timeInMillis) / 3_600_000.0,
            PrayerMath.Settings()
        )
        val expected = day.timeInMillis + Math.round((times.dhuhr + 1.0) * 3_600_000.0)
        assertEquals("not Jumu'ah plus an hour", expected, at)
    }

    @Test
    fun readingKahfTakesTheReminderAway() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        Prefs(app).setKahfReadDay("")
        assertTrue("it thinks he already read it", !FridayKahfAlarm.readToday(app))
        FridayKahfAlarm.markRead(app)
        assertTrue("reading الكهف did not mark the day", FridayKahfAlarm.readToday(app))
    }
}
