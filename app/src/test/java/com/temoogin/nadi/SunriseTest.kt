package com.temoogin.nadi

import android.app.AlarmManager
import android.content.Context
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
 * Sunrise is a time in the list and nothing else: no alarm, no adhan, no switch.
 * Checked in the alarm path itself, not in how the row looks.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SunriseTest {

    private fun sunriseHour(ctx: Context): Double {
        val city = Prefs(ctx).city()
        val tz = TimeZone.getTimeZone(city.timeZone)
        val cal = Calendar.getInstance(tz)
        val offset = tz.getOffset(cal.timeInMillis) / 3_600_000.0
        val method = Prefs(ctx).method()
        val t = PrayerMath.forDate(
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH),
            city.latitude, city.longitude, offset,
            PrayerMath.Settings(
                fajrAngle = method.fajrAngle,
                ishaAngle = if (method.ishaAngle <= 0.0) 17.5 else method.ishaAngle,
                asrFactor = if (Prefs(ctx).hanafi()) 2.0 else 1.0
            )
        )
        return t.sunrise
    }

    @Test
    fun noAlarmIsBookedForSunrise() {
        val ctx = RuntimeEnvironment.getApplication()
        PrayerAlarm.cancelAll(ctx)
        PrayerAlarm.scheduleAll(ctx)

        val shadow = shadowOf(ctx.getSystemService(AlarmManager::class.java))
        val alarms = shadow.scheduledAlarms
        println("ALARMS booked=${alarms.size}")

        val allowed = setOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        var keys = 0
        for (a in alarms) {
            val intent = shadowOf(a.operation).savedIntent
            val key = intent.getStringExtra("key")
            val remind = intent.getIntExtra("remind", 0)
            if (remind > 0) continue          // the ten-minute reminders
            keys++
            assertTrue("an alarm was booked for something that is not a prayer: $key", key in allowed)
        }
        println("PRAYER ALARMS booked=$keys keys are all prayers")

        // and the exact minute of sunrise is not among the trigger times
        val city = Prefs(ctx).city()
        val tz = TimeZone.getTimeZone(city.timeZone)
        val cal = Calendar.getInstance(tz)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        val sunriseAt = cal.timeInMillis + Math.round(sunriseHour(ctx) * 3_600_000.0)
        val atSunrise = alarms.count { kotlin.math.abs(it.triggerAtTime - sunriseAt) < 60_000 }
        assertEquals("no alarm may fire at sunrise", 0, atSunrise)
        println("SUNRISE at=${sunriseAt} alarmsWithinAMinute=$atSunrise")
    }
}
