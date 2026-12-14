package com.temoogin.nadi

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

/**
 * What the app computes against an independent source, so "the adhan is at the wrong
 * time" can be answered with a number instead of a guess.
 *
 * Reference, aladhan.com method 5 (Egyptian General Authority), Cairo 30.0444/31.2357,
 * Africa/Cairo, 14 December 2026: Fajr 05:10, Sunrise 06:43, Dhuhr 11:50, Asr 14:38,
 * Maghrib 16:57, Isha 18:20.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class CairoTimesTest {

    @Test
    fun whatTheAppComputesForCairo() {
        val app = RuntimeEnvironment.getApplication()
        val city = Cities.all(app).first { it.latin == "Cairo" }
        println("CITY ${city.name} lat=${city.latitude} lon=${city.longitude} tz=${city.timeZone}")
        val tz = TimeZone.getTimeZone(city.timeZone)
        val day = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 14, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offset = tz.getOffset(day.timeInMillis) / 3_600_000.0
        val t = PrayerMath.forDate(
            2026, 12, 14, city.latitude, city.longitude, offset, PrayerMath.Settings()
        )
        fun clock(h: Double): String {
            val total = Math.round(h * 60.0).toInt()
            val hh = (total / 60) % 24
            val mm = total % 60
            return "%02d:%02d".format(hh, mm)
        }
        println("OFFSET hours=$offset valid=${t.valid} nightRule=${t.usedNightRule}")
        println("FAJR    ${clock(t.fajr)}  ref 05:10")
        println("SUNRISE ${clock(t.sunrise)}  ref 06:43")
        println("DHUHR   ${clock(t.dhuhr)}  ref 11:50")
        println("ASR     ${clock(t.asr)}  ref 14:38")
        println("MAGHRIB ${clock(t.maghrib)}  ref 16:57")
        println("ISHA    ${clock(t.isha)}  ref 18:20")

        // the alarm books midnight + round(hours*3.6e6); print the epoch it books too
        val midnight = day.timeInMillis
        for ((name, h) in listOf(
            "fajr" to t.fajr, "dhuhr" to t.dhuhr, "asr" to t.asr,
            "maghrib" to t.maghrib, "isha" to t.isha
        )) {
            val at = midnight + Math.round(h * 3_600_000.0)
            val c = Calendar.getInstance(tz).apply { timeInMillis = at }
            println(
                "BOOKED $name at=%d local=%02d:%02d device=%s".format(
                    at, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE),
                    java.text.SimpleDateFormat("HH:mm", java.util.Locale.US)
                        .format(java.util.Date(at))
                )
            )
        }
    }
}
