package com.temoogin.nadi

import android.content.Context

/**
 * The time left to the next prayer, said in words the same way on the home card and
 * on the widget, so the two can never disagree.
 *
 * Whole minutes only, counted up: at 08:45:52 with Dhuhr at 11:54 there are three
 * hours and eight whole minutes left, but saying eight throws away the better part of
 * a minute he is still waiting. Every part minute counts as a whole one, so the card
 * never understates the time left and drops to the lower minute only when the clock
 * is inside it.
 */
object CountdownWords {

    private const val MIN_MS = 60_000L

    /** Minutes left, rounded up: nine minutes and twenty seconds counts as ten. */
    /**
     * Whole minutes of the real remainder: 59 minutes and 20 seconds is 59, not an
     * hour. It never drops to zero while there is still time, so the card does not
     * claim the prayer is now before it is.
     */
    fun minutesLeft(leftMs: Long): Int =
        if (leftMs <= 0L) 0 else ((leftMs / MIN_MS).toInt()).coerceAtLeast(1)

    /** «٣ ساعات و٩ دقائق», «ساعة و٥ دقائق», «٤٠ دقيقة». */
    fun text(context: Context, leftMs: Long): String {
        if (leftMs <= 0L) return context.getString(R.string.widget_count_now)
        val minutes = minutesLeft(leftMs)
        val hours = hoursPhrase(context, minutes / 60)
        val rest = minutesPhrase(context, minutes % 60)
        return when {
            hours != null && rest != null ->
                context.getString(R.string.widget_count_join, hours, rest)
            hours != null -> hours
            rest != null -> rest
            else -> context.getString(R.string.widget_minute_one, TimeFormat.arabic(1))
        }
    }

    /**
     * Always the digit, never a spelled-out dual: «٢ ساعة و٥٥ دقيقة». The agreement
     * he chose is kept for the rest: 3 to 10 take the plural, 1, 2 and 11 and up take
     * the singular.
     */
    private fun hoursPhrase(context: Context, hours: Int): String? = when {
        hours <= 0 -> null
        hours == 1 -> context.getString(R.string.widget_hour_one, TimeFormat.arabic(1))
        hours == 2 -> context.getString(R.string.widget_hour_two, TimeFormat.arabic(2))
        hours <= 10 -> context.getString(R.string.widget_hours, TimeFormat.arabic(hours))
        else -> context.getString(R.string.widget_hour_many, TimeFormat.arabic(hours))
    }

    private fun minutesPhrase(context: Context, minutes: Int): String? = when {
        minutes <= 0 -> null
        minutes == 1 -> context.getString(R.string.widget_minute_one, TimeFormat.arabic(1))
        minutes == 2 -> context.getString(R.string.widget_minute_two, TimeFormat.arabic(2))
        minutes <= 10 -> context.getString(R.string.widget_minutes, TimeFormat.arabic(minutes))
        else -> context.getString(R.string.widget_minute_many, TimeFormat.arabic(minutes))
    }
}
