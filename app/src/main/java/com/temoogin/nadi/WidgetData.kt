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
    /** True after sunset and before sunrise: the card goes dark and carries the moon. */
    val dark: Boolean = false,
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
        val clock = Calendar.getInstance(tz).apply { timeInMillis = now }
        val nowHours = clock.get(Calendar.HOUR_OF_DAY) + clock.get(Calendar.MINUTE) / 60.0
        return WidgetState(
            hasCity = true,
            dark = Sky.forHours(nowHours, dayTimes).dark,
            nextName = target.name,
            nextTime = TimeFormat.clock(target.hours, prefs.hour24()),
            countdown = countdownText(context, leftMs),
            minutesLeft = leftMs / MIN_MS,
            times = prayers.map { it.name to TimeFormat.clock(it.hours, prefs.hour24()) }
        )
    }

    /**
     * The countdown said in hours and minutes, to the minute: he was shown three
     * hours when three hours and twenty-five minutes were left, and a number that
     * drops a quarter of an hour reads as a wrong number, not as a rounding. Minutes
     * alone once the next prayer is under an hour away.
     */
    fun countdownText(context: Context, leftMs: Long): String {
        if (leftMs <= 0L) return context.getString(R.string.widget_count_now)
        val minutes = (leftMs / MIN_MS).toInt()
        val hours = hoursPhrase(context, minutes / 60)
        val rest = minutesPhrase(context, minutes % 60)
        return when {
            hours != null && rest != null ->
                context.getString(R.string.widget_count_join, hours, rest)
            hours != null -> hours
            rest != null -> rest
            else -> context.getString(R.string.widget_minute_one)
        }
    }

    private fun hoursPhrase(context: Context, hours: Int): String? = when {
        hours <= 0 -> null
        hours == 1 -> context.getString(R.string.widget_hour_one)
        hours == 2 -> context.getString(R.string.widget_hour_two)
        hours <= 10 -> context.getString(R.string.widget_hours, TimeFormat.arabic(hours))
        else -> context.getString(R.string.widget_hour_many, TimeFormat.arabic(hours))
    }

    private fun minutesPhrase(context: Context, minutes: Int): String? = when {
        minutes <= 0 -> null
        minutes == 1 -> context.getString(R.string.widget_minute_one)
        minutes == 2 -> context.getString(R.string.widget_minute_two)
        minutes <= 10 -> context.getString(R.string.widget_minutes, TimeFormat.arabic(minutes))
        else -> context.getString(R.string.widget_minute_many, TimeFormat.arabic(minutes))
    }

    /**
     * How long until the next refresh is worth its wake-up: five minutes while the
     * prayer is far, one minute inside the last hour so the printed minute is true.
     * A day costs about 288 batched wakes, and nothing at all when the widget is not
     * on the home screen.
     */
    fun refreshDelayMillis(minutesLeft: Long, hasCity: Boolean): Long = when {
        !hasCity -> 15 * MIN_MS
        // the card now prints the minutes, so it may not sit on a stale number
        minutesLeft >= 60 -> 5 * MIN_MS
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
