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

/**
 * The widget and the home screen must show the same time for the same prayer, for every
 * calculation the app offers. They are one rule written twice, and the widget once
 * drifted from it: it used a twilight angle for isha where the app adds 90 minutes after
 * maghrib for Umm al-Qura and Qatar.
 *
 * The expected times here are worked out from PrayerMath and the documented rule inside
 * the test itself, so it is a real second opinion rather than the same call twice.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetMatchesAppTest {

    @Test
    fun theWidgetAgreesWithTheAppForEveryMethod() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        val city = Cities.default(app)
        val tz = TimeZone.getTimeZone(city.timeZone)
        val day = Calendar.getInstance(tz).apply {
            clear()
            set(2026, Calendar.DECEMBER, 22, 0, 0, 0)
        }

        for (method in CalcMethod.values()) {
            prefs.setMethod(method)
            val widget = WidgetData.timesOf(prefs, city, day, tz)
            assertTrue("the widget produced no times for ${method.id}", widget != null && widget.valid)

            // The app's own rule, written out here: the method's angles, hanafi off, no
            // minute adjustments, and the offset read at noon.
            val offset = tz.getOffset(day.timeInMillis + 12L * 3_600_000L) / 3_600_000.0
            val expected = PrayerMath.forDate(
                day.get(Calendar.YEAR), day.get(Calendar.MONTH) + 1, day.get(Calendar.DAY_OF_MONTH),
                city.latitude, city.longitude, offset,
                PrayerMath.Settings(
                    fajrAngle = method.fajrAngle,
                    ishaAngle = if (method.ishaAngle <= 0.0) 17.5 else method.ishaAngle,
                    asrFactor = 1.0,
                    adjustFajr = 0,
                    adjustDhuhr = 0,
                    adjustAsr = 0,
                    adjustMaghrib = 0,
                    adjustIsha = 0
                )
            )
            val expectedIsha =
                if (method.ishaAngle <= 0.0) PrayerMath.fixHour(expected.maghrib + 1.5) else expected.isha

            assertEquals("fajr for ${method.id}", expected.fajr, widget!!.fajr, 1e-9)
            assertEquals("dhuhr for ${method.id}", expected.dhuhr, widget.dhuhr, 1e-9)
            assertEquals("asr for ${method.id}", expected.asr, widget.asr, 1e-9)
            assertEquals("maghrib for ${method.id}", expected.maghrib, widget.maghrib, 1e-9)
            assertEquals("isha for ${method.id}", expectedIsha, widget.isha, 1e-9)
        }
    }

    @Test
    fun theTwoIntervalMethodsUseNinetyMinutesAfterMaghrib() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        val city = Cities.default(app)
        val tz = TimeZone.getTimeZone(city.timeZone)
        val day = Calendar.getInstance(tz).apply {
            clear()
            set(2026, Calendar.DECEMBER, 22, 0, 0, 0)
        }
        for (method in listOf(CalcMethod.UMM_AL_QURA, CalcMethod.QATAR)) {
            prefs.setMethod(method)
            val times = WidgetData.timesOf(prefs, city, day, tz)!!
            assertEquals(
                "isha for ${method.id} is maghrib plus ninety minutes",
                PrayerMath.fixHour(times.maghrib + 1.5), times.isha, 1e-9
            )
        }
    }
}
