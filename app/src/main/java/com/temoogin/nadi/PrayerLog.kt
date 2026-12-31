package com.temoogin.nadi

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * سجل الصلاة: which of the five he has prayed today, kept on the phone and nowhere else.
 * Nothing is sent, no account is needed, and a day that passes with all five ticked
 * counts towards the run of days shown on the card.
 */
object PrayerLog {

    val KEYS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
    private const val SP = "prayer_log"

    private fun sp(context: Context) = context.getSharedPreferences(SP, Context.MODE_PRIVATE)

    private fun dayKey(offset: Int = 0): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, offset)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun prayed(context: Context, prayer: String): Boolean =
        sp(context).getBoolean(dayKey() + "_" + prayer, false)

    fun setPrayed(context: Context, prayer: String, on: Boolean) {
        sp(context).edit().putBoolean(dayKey() + "_" + prayer, on).apply()
    }

    fun countToday(context: Context): Int = KEYS.count { prayed(context, it) }

    /** How many of the five were ticked on one calendar day, given its yyyy-MM-dd key. */
    fun countFor(context: Context, day: String): Int =
        KEYS.count { sp(context).getBoolean(day + "_" + it, false) }

    /** Every day of one month: the day of the month and how many of the five were ticked. */
    fun month(context: Context, year: Int, month: Int): List<Pair<Int, Int>> {
        val cal = Calendar.getInstance()
        cal.set(year, month, 1)
        val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return (1..days).map { day ->
            cal.set(year, month, day)
            day to countFor(context, fmt.format(cal.time))
        }
    }

    /** The key of one day of one month, for the same read. */
    fun dayKeyOf(year: Int, month: Int, day: Int): String {
        val cal = Calendar.getInstance()
        cal.set(year, month, day)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    /** How many of the five were ticked on the day [offset] days back, 0 for today. */
    fun countOn(context: Context, offset: Int): Int {
        val p = sp(context)
        val day = dayKey(offset)
        return KEYS.count { p.getBoolean(day + "_" + it, false) }
    }

    /**
     * The last seven days as counts of the five, today first: index 0 is today, index 6
     * is six days ago. The strip and the run line both read this one list, so the marks
     * can never say something the line does not.
     */
    fun lastSeven(context: Context): List<Int> = (0..6).map { countOn(context, -it) }

    /**
     * The run of complete days, counting today when it is already complete, otherwise
     * the run that ended yesterday, so a good run does not read as broken at fajr.
     * Walks the same list the strip draws.
     */
    fun streak(context: Context): Int {
        val days = lastSeven(context)
        var index = if (days[0] >= KEYS.size) 0 else 1
        var run = 0
        while (index < days.size && days[index] >= KEYS.size) {
            run++
            index++
        }
        return run
    }
}
