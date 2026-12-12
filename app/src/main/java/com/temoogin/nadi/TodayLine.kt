package com.temoogin.nadi

import android.content.Context
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.graphics.Typeface

/**
 * اليوم's five prayers on one line inside the top card: «الفجر ٥:١٢ · الظهر ١١:٤٥ …»
 * with the next prayer in the accent colour and bold. Sunrise is not a prayer and
 * is not on this line; the list that carried it is gone from the main screen.
 */
object TodayLine {

    /** The five prayers in order, as (string resource, hours). */
    fun prayers(context: Context, t: DayTimes): List<Pair<String, Double>> = listOf(
        context.getString(R.string.fajr) to t.fajr,
        context.getString(R.string.dhuhr) to t.dhuhr,
        context.getString(R.string.asr) to t.asr,
        context.getString(R.string.maghrib) to t.maghrib,
        context.getString(R.string.isha) to t.isha
    )

    fun build(
        context: Context,
        t: DayTimes,
        hour24: Boolean,
        nextName: String?,
        accent: Int
    ): CharSequence {
        val out = SpannableStringBuilder()
        val prayers = prayers(context, t)
        for ((i, pair) in prayers.withIndex()) {
            val (name, hours) = pair
            if (i > 0) out.append(" · ")
            val start = out.length
            out.append(name).append(' ').append(TimeFormat.clock(hours, hour24))
            if (nextName != null && name == nextName) {
                out.setSpan(ForegroundColorSpan(accent), start, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                out.setSpan(StyleSpan(Typeface.BOLD), start, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        return out
    }
}
