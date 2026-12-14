package com.temoogin.nadi

import android.app.AlarmManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

/**
 * The adhan alarm must ring at the minute the screen shows, and no alarm booked for a
 * place or a setting that has since changed may survive to ring at the old minute.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AlarmRescheduleTest {

    private val app get() = RuntimeEnvironment.getApplication()

    private fun prayerAlarms(): List<Long> {
        val am = app.getSystemService(AlarmManager::class.java)
        return shadowOf(am).scheduledAlarms.mapNotNull { alarm ->
            val intent = shadowOf(alarm.operation).savedIntent ?: return@mapNotNull null
            if (intent.component?.className != PrayerReceiver::class.java.name) return@mapNotNull null
            // the reminder cards live on the same receiver; only the adhan alarms count
            if (intent.getIntExtra("remind", 0) > 0) return@mapNotNull null
            alarm.triggerAtTime
        }
    }

    private fun timesFor(city: City, dayShift: Int): List<Long> {
        val tz = TimeZone.getTimeZone(city.timeZone)
        val day = Calendar.getInstance(tz).apply {
            timeInMillis = System.currentTimeMillis()
            add(Calendar.DAY_OF_MONTH, dayShift)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offset = tz.getOffset(day.timeInMillis) / 3_600_000.0
        val t = PrayerMath.forDate(
            day.get(Calendar.YEAR), day.get(Calendar.MONTH) + 1, day.get(Calendar.DAY_OF_MONTH),
            city.latitude, city.longitude, offset, PrayerMath.Settings()
        )
        return listOf(t.fajr, t.dhuhr, t.asr, t.maghrib, t.isha)
            .map { day.timeInMillis + Math.round(it * 3_600_000.0) }
    }

    @Test
    fun noAlarmFromTheOldPlaceSurvivesAReschedule() {
        val prefs = Prefs(app)
        val cities = Cities.all(app).filter { it.code == "EG" }
        val cairo = cities.first { it.latin == "Cairo" }
        // the Egyptian place furthest west in longitude: its times are minutes apart
        val far = cities.minByOrNull { it.longitude }!!

        prefs.setCity(cairo)
        PrayerAlarm.scheduleAll(app)
        val afterCairo = prayerAlarms()
        assertTrue("no adhan alarm was booked at all: $afterCairo", afterCairo.size >= 5)

        prefs.setCity(far)
        PrayerAlarm.scheduleAll(app)
        val afterFar = prayerAlarms()

        val allowed = (timesFor(far, 0) + timesFor(far, 1)).toSet()
        val stale = afterFar.filter { at -> allowed.none { Math.abs(it - at) <= 1000L } }
        println("CITIES cairo=${cairo.longitude} far=${far.latin}/${far.longitude}")
        println("BOOKED afterCairo=${afterCairo.size} afterFar=${afterFar.size} stale=$stale")
        assertEquals(
            "an alarm booked for the old place is still armed: $stale",
            0, stale.size
        )
        assertTrue("the new place's prayers were not booked: $afterFar", afterFar.size >= 5)
    }

    @Test
    fun everyPrayerOfTheDayAheadIsArmedNotJustFajr() {
        PrayerAlarm.scheduleAll(app)
        val booked = prayerAlarms()
        println("BOOKED today+tomorrow=${booked.size}")
        // five prayers today (the ones still ahead) and five tomorrow
        assertTrue(
            "only ${booked.size} adhan alarms are armed; a missed one would break the chain",
            booked.size >= 5
        )
        val tomorrow = timesFor(Prefs(app).city(), 1)
        val tomorrowBooked = booked.count { at -> tomorrow.any { Math.abs(it - at) <= 1000L } }
        assertEquals("tomorrow is not armed with all five prayers", 5, tomorrowBooked)
    }
}
