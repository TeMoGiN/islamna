package com.temoogin.nadi

import android.content.Context
import java.util.Calendar
import java.util.TimeZone

/**
 * The prayer that has most recently passed, by the app's own times.
 *
 * The adhkar said after the prayer are not all the same: two of them belong to a
 * particular prayer, so the section has to know which prayer has just passed. It is
 * read from the same arithmetic the widget and the alarm use, for the city and the
 * calculation he chose, and it is never asked of him.
 */
object LastPrayer {

    private val KEYS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")

    fun key(context: Context, now: Long = System.currentTimeMillis()): String {
        val prefs = Prefs(context)
        val city = prefs.city()
        val method = prefs.method()
        val hanafi = prefs.hanafi()
        val tz = TimeZone.getTimeZone(city.timeZone)

        // Today first: the latest prayer of today that has already begun. Before fajr
        // nothing of today has passed, so yesterday's isha is the one that just did.
        for (shift in intArrayOf(0, -1)) {
            val day = Calendar.getInstance(tz).apply {
                timeInMillis = now
                add(Calendar.DAY_OF_MONTH, shift)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val midnight = day.timeInMillis
            val offset = tz.getOffset(midnight) / 3_600_000.0
            val times = try {
                PrayerMath.forDate(
                    day.get(Calendar.YEAR),
                    day.get(Calendar.MONTH) + 1,
                    day.get(Calendar.DAY_OF_MONTH),
                    city.latitude,
                    city.longitude,
                    offset,
                    PrayerMath.Settings(
                        fajrAngle = method.fajrAngle,
                        ishaAngle = if (method.ishaAngle <= 0.0) 17.5 else method.ishaAngle,
                        asrFactor = if (hanafi) 2.0 else 1.0,
                        adjustFajr = prefs.adjust("fajr"),
                        adjustDhuhr = prefs.adjust("dhuhr"),
                        adjustAsr = prefs.adjust("asr"),
                        adjustMaghrib = prefs.adjust("maghrib"),
                        adjustIsha = prefs.adjust("isha")
                    )
                )
            } catch (t: Throwable) {
                continue
            }
            // Umm al-Qura and Qatar fix isha by an interval after maghrib, the same
            // way the times screen does it.
            val isha = if (method.ishaAngle <= 0.0) {
                PrayerMath.fixHour(times.maghrib + 1.5 + prefs.adjust("isha") / 60.0)
            } else {
                times.isha
            }
            val hours = listOf(times.fajr, times.dhuhr, times.asr, times.maghrib, isha)
            var passed = ""
            for (i in KEYS.indices) {
                val at = midnight + Math.round(hours[i] * 3_600_000.0)
                if (now >= at) passed = KEYS[i]
            }
            if (passed.isNotEmpty()) return passed
        }
        // No times at all: nothing is claimed about the prayer, and the cards that
        // belong to one prayer stay hidden rather than guessing.
        return ""
    }
}
