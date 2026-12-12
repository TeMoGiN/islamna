package com.temoogin.nadi

import android.content.Context
import java.util.Calendar
import java.util.TimeZone

/** What the prayer widget shows, worked out from the same settings the app uses. */
data class WidgetState(
    val hasCity: Boolean,
    val nextName: String = "",
    val nextTime: String = "",
    val countdown: String = "",
    val minutesLeft: Long = 0L,
    /** Today's five prayers in order, each as name and clock time. */
    val times: List<Pair<String, String>> = emptyList()
)

/**
 * The widget's data, and the rule for how often it is worth waking the phone to
 * keep its countdown honest. Nothing here draws anything; the provider does.
 */
object WidgetData {

    private const val MIN_MS = 60_000L

    /** A prayer or a sunrise, with the instant it falls on today. */
    private data class Slot(val key: String, val name: String, val hours: Double, val prayer: Boolean)

    fun read(context: Context): WidgetState {
        val prefs = Prefs(context)
        if (!prefs.hasCity()) return WidgetState(hasCity = false)
        val city = prefs.city()
        val tz = TimeZone.getTimeZone(city.timeZone)
        val now = System.currentTimeMillis()

        val today = Calendar.getInstance(tz).apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayTimes = timesOf(prefs, city, today, tz) ?: return WidgetState(hasCity = false)
        val prayers = slots(context, dayTimes).filter { it.prayer }

        var base = today.timeInMillis
        var target = prayers.firstOrNull { instant(base, it.hours) > now }
        if (target == null) {
            // Every prayer of today has passed: the next one is tomorrow's fajr.
            val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
            val next = timesOf(prefs, city, tomorrow, tz) ?: return WidgetState(hasCity = false)
            target = slots(context, next).first { it.prayer }
            base = tomorrow.timeInMillis
        }

        val leftMs = (instant(base, target.hours) - now).coerceAtLeast(0L)
        return WidgetState(
            hasCity = true,
            nextName = target.name,
            nextTime = TimeFormat.clock(target.hours, prefs.hour24()),
            countdown = countdownText(context, leftMs),
            minutesLeft = leftMs / MIN_MS,
            times = prayers.map { it.name to TimeFormat.clock(it.hours, prefs.hour24()) }
        )
    }

    /**
     * The countdown, said at the precision the refresh can actually keep: hours when
     * it is far off, minutes to the nearest five inside the last hour, and the exact
     * minute inside the last ten. A widget cannot tick, so it must not print a number
     * it will be caught out on.
     */
    fun countdownText(context: Context, leftMs: Long): String {
        if (leftMs <= 0L) return context.getString(R.string.widget_count_now)
        val minutes = leftMs / MIN_MS
        return when {
            minutes >= 60 -> context.getString(
                R.string.widget_count_hours, TimeFormat.arabic((minutes / 60).toInt())
            )
            minutes >= 10 -> context.getString(
                R.string.widget_count_minutes, TimeFormat.arabic(((minutes / 5) * 5).toInt())
            )
            minutes > 1 -> context.getString(
                R.string.widget_count_minutes, TimeFormat.arabic(minutes.toInt())
            )
            else -> context.getString(R.string.widget_count_minute)
        }
    }

    /**
     * How long until the next refresh is worth its wake-up: a quarter of an hour while
     * the prayer is far, five minutes inside the last hour, one minute inside the last
     * ten. A day costs about 96 batched wakes plus the short run-up to each of the five
     * prayers, and nothing at all when the widget is not on the home screen.
     */
    fun refreshDelayMillis(minutesLeft: Long, hasCity: Boolean): Long = when {
        !hasCity -> 15 * MIN_MS
        minutesLeft >= 60 -> 15 * MIN_MS
        minutesLeft >= 10 -> 5 * MIN_MS
        else -> MIN_MS
    }

    private fun slots(context: Context, t: DayTimes): List<Slot> = listOf(
        Slot("fajr", context.getString(R.string.fajr), t.fajr, true),
        Slot("sunrise", context.getString(R.string.sunrise), t.sunrise, false),
        Slot("dhuhr", context.getString(R.string.dhuhr), t.dhuhr, true),
        Slot("asr", context.getString(R.string.asr), t.asr, true),
        Slot("maghrib", context.getString(R.string.maghrib), t.maghrib, true),
        Slot("isha", context.getString(R.string.isha), t.isha, true)
    )

    private fun timesOf(prefs: Prefs, city: City, day: Calendar, tz: TimeZone): DayTimes? {
        val offset = tz.getOffset(day.timeInMillis) / 3_600_000.0
        val method = prefs.method()
        val settings = PrayerMath.Settings(
            fajrAngle = method.fajrAngle,
            ishaAngle = if (method.ishaAngle <= 0.0) 17.5 else method.ishaAngle,
            asrFactor = if (prefs.hanafi()) 2.0 else 1.0,
            adjustFajr = prefs.adjust("fajr"),
            adjustDhuhr = prefs.adjust("dhuhr"),
            adjustAsr = prefs.adjust("asr"),
            adjustMaghrib = prefs.adjust("maghrib"),
            adjustIsha = prefs.adjust("isha")
        )
        return runCatching {
            PrayerMath.forDate(
                day.get(Calendar.YEAR),
                day.get(Calendar.MONTH) + 1,
                day.get(Calendar.DAY_OF_MONTH),
                city.latitude,
                city.longitude,
                offset,
                settings
            )
        }.getOrNull()?.takeIf { it.valid }
    }

    private fun instant(midnight: Long, hours: Double): Long =
        midnight + Math.round(hours * 3_600_000.0)
}
