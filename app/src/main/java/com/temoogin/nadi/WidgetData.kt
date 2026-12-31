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
    /** True when the app is set to the night theme: the card goes dark and carries the moon. */
    val dark: Boolean = false,
    /** Today's five prayers in order, each as name and clock time. */
    val times: List<Pair<String, String>> = emptyList(),
    /** «٢٢ رجب ١٤٤٨» as the app writes it. */
    val hijri: String = "",
    /** The place the times are worked out for, as the app names it. */
    val cityName: String = "",
    /** The prayer after the next one, and its clock time: the ٤×٢ card names it. */
    val followingName: String = "",
    val followingTime: String = "",
    /** الورد: pages read today out of the target, 0 when he has set none. */
    val wirdRead: Int = 0,
    val wirdTarget: Int = 0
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
        var target = prayers.firstOrNull { instant(base, it.hours, tz) > now }
        if (target == null) {
            // Every prayer of today has passed: the next one is tomorrow's fajr.
            val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
            val next = timesOf(prefs, city, tomorrow, tz) ?: return WidgetState(hasCity = false)
            target = slots(context, next).first { it.prayer }
            base = tomorrow.timeInMillis
        }

        val leftMs = (instant(base, target.hours, tz) - now).coerceAtLeast(0L)
        // The prayer after the next one: the ٤×٢ card names it under the countdown.
        val tomorrowDay = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val tomorrowPrayers = WidgetData.timesOf(prefs, city, tomorrowDay, tz)
            ?.let { slots(context, it).filter { s -> s.prayer } }
        val following = when {
            // After the last prayer of the day the next one is tomorrow's fajr, so the
            // one after it is tomorrow's dhuhr, not a prayer of today that has passed.
            base != today.timeInMillis -> tomorrowPrayers?.getOrNull(1)
            else -> prayers.firstOrNull { it.hours > target!!.hours } ?: tomorrowPrayers?.firstOrNull()
        }
        return WidgetState(
            hasCity = true,
            // The card follows the theme chosen inside the app. It used to follow the
            // sun, and after sunset it came up dark while the app itself was set to the
            // daylight theme, which is not what he chose.
            dark = prefs.dark(),
            nextName = target.name,
            nextTime = TimeFormat.clock(target.hours, prefs.hour24()),
            countdown = countdownText(context, leftMs),
            minutesLeft = leftMs / MIN_MS,
            times = prayers.map { it.name to TimeFormat.clock(it.hours, prefs.hour24()) },
            hijri = Hijri.today(context, arabicDigits = true),
            cityName = city.name,
            followingName = following?.name ?: "",
            followingTime = following?.let { TimeFormat.clock(it.hours, prefs.hour24()) } ?: "",
            wirdRead = Wird.readToday(context),
            wirdTarget = Wird.target(context)
        )
    }

    /**
     * The countdown, said in the same words as the home card: whole minutes rounded
     * up, hours and minutes together, minutes alone under the hour.
     */
    fun countdownText(context: Context, leftMs: Long): String =
        CountdownWords.text(context, leftMs)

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

    /**
     * The day's times as the widget computes them. Internal rather than private so a
     * test can hold them against the app's own calculation for every method: the two
     * paths are one rule written twice, and the widget once drifted from it.
     */
    internal fun timesOf(prefs: Prefs, city: City, day: Calendar, tz: TimeZone): DayTimes? {
        // Noon, not midnight: a clock change lands in the small hours, so noon is past it.
        val offset = tz.getOffset(day.timeInMillis + 12L * 3_600_000L) / 3_600_000.0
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
        val times = runCatching {
            PrayerMath.forDate(
                day.get(Calendar.YEAR),
                day.get(Calendar.MONTH) + 1,
                day.get(Calendar.DAY_OF_MONTH),
                city.latitude,
                city.longitude,
                offset,
                settings
            )
        }.getOrNull()?.takeIf { it.valid } ?: return null
        // Umm al-Qura and Qatar fix isha by an interval after maghrib rather than by a
        // twilight angle. The home screen honours that, so the widget has to as well or
        // the two show different times for the same prayer.
        return if (method.ishaAngle <= 0.0) {
            times.copy(isha = PrayerMath.fixHour(times.maghrib + 1.5 + prefs.adjust("isha") / 60.0))
        } else {
            times
        }
    }

    private fun instant(midnight: Long, hours: Double, tz: TimeZone): Long =
        PrayerMath.instantOf(midnight, hours, tz)
}
