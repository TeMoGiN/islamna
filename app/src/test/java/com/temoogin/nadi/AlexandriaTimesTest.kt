package com.temoogin.nadi

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

/**
 * Alexandria, 14 December 2026, against the Egyptian authority's own values:
 * Fajr 05:17, Sunrise 06:51, Dhuhr 11:55, Asr 14:41 (Shafi'i) / 15:22 (Hanafi),
 * Maghrib 16:59, Isha 18:23.
 *
 * Prints the app's own six times for both Asr settings, the difference in minutes, and
 * the defaults the app applies out of the box.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class AlexandriaTimesTest {

    private val reference = mapOf(
        "fajr" to 5 * 60 + 17,
        "sunrise" to 6 * 60 + 51,
        "dhuhr" to 11 * 60 + 55,
        "asr" to 14 * 60 + 41,
        "maghrib" to 16 * 60 + 59,
        "isha" to 18 * 60 + 23
    )
    private val referenceHanafiAsr = 15 * 60 + 22

    private fun mins(h: Double) = Math.round(h * 60.0).toInt()

    private fun clock(m: Int) = "%02d:%02d".format(m / 60, m % 60)

    @Test
    fun alexandriaAgainstTheAuthority() {
        val app = RuntimeEnvironment.getApplication()
        val city = Cities.all(app).first { it.latin == "Alexandria" }
        val tz = TimeZone.getTimeZone(city.timeZone)
        val day = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 14, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offset = tz.getOffset(day.timeInMillis) / 3_600_000.0
        println("CITY ${city.latin} ${city.latitude},${city.longitude} tz=${city.timeZone} offsetHours=$offset dst=${tz.inDaylightTime(day.time)}")

        val prefs = Prefs(app)
        println("DEFAULTS method=${prefs.method().label(app)} hanafi=${prefs.hanafi()} " +
            "adj fajr=${prefs.adjust("fajr")} dhuhr=${prefs.adjust("dhuhr")} asr=${prefs.adjust("asr")} " +
            "maghrib=${prefs.adjust("maghrib")} isha=${prefs.adjust("isha")} reminderLead=${prefs.reminderMinutes()}")

        for (hanafi in listOf(false, true)) {
            val t = PrayerMath.forDate(
                2026, 12, 14, city.latitude, city.longitude, offset,
                PrayerMath.Settings(asrFactor = if (hanafi) 2.0 else 1.0)
            )
            val got = mapOf(
                "fajr" to mins(t.fajr), "sunrise" to mins(t.sunrise), "dhuhr" to mins(t.dhuhr),
                "asr" to mins(t.asr), "maghrib" to mins(t.maghrib), "isha" to mins(t.isha)
            )
            val label = if (hanafi) "HANAFI" else "SHAFI"
            for (k in listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")) {
                val ref = if (k == "asr" && hanafi) referenceHanafiAsr else reference.getValue(k)
                println(
                    "%s %-8s app=%s ref=%s diff=%+d min".format(
                        label, k, clock(got.getValue(k)), clock(ref), got.getValue(k) - ref
                    )
                )
            }
            // the same instant the alarm would book, read back through the city's zone
            val at = day.timeInMillis + Math.round(t.asr * 3_600_000.0)
            val back = Calendar.getInstance(tz).apply { timeInMillis = at }
            println(
                "%s BOOKED asr=%d cityClock=%02d:%02d deviceClock=%s".format(
                    label, at, back.get(Calendar.HOUR_OF_DAY), back.get(Calendar.MINUTE),
                    java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date(at))
                )
            )
        }
    }
}
