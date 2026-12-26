package com.temoogin.nadi

import android.content.Context
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/**
 * اليوم's five prayers inside the top card: name, time, and the adhan mark, one
 * column each. The next prayer is in the accent colour and bold, and each mark
 * still switches that prayer's adhan on and off, which is where it lived before
 * the list at the foot of the screen was removed.
 */
object TodayLine {

    private data class Prayer(val key: String, val nameRes: Int, val hours: Double)

    private fun prayers(t: DayTimes): List<Prayer> = listOf(
        Prayer("fajr", R.string.fajr, t.fajr),
        Prayer("dhuhr", R.string.dhuhr, t.dhuhr),
        Prayer("asr", R.string.asr, t.asr),
        Prayer("maghrib", R.string.maghrib, t.maghrib),
        Prayer("isha", R.string.isha, t.isha)
    )

    /**
     * The card's own colours change with the sky behind it, and so must these: on a
     * night card the day colours disappear into the background. The next prayer
     * keeps the accent, everything else takes the card's ink.
     */
    fun recolor(row: LinearLayout, ink: Int, dim: Int, accent: Int, nextKey: String?) {
        for (i in 0 until row.childCount) {
            val col = row.getChildAt(i) as? LinearLayout ?: continue
            val name = col.getChildAt(0) as? TextView ?: continue
            val time = col.getChildAt(1) as? TextView ?: continue
            val isNext = nextKey != null && name.text == nextNameOf(col)
            name.setTextColor(if (isNext) accent else ink)
            time.setTextColor(if (isNext) accent else dim)
        }
    }

    /** The key a column was built for, kept on the column itself. */
    private fun nextNameOf(col: LinearLayout): String? = col.tag as? String

    fun fill(
        row: LinearLayout,
        context: Context,
        t: DayTimes,
        hour24: Boolean,
        nextKey: String?,
        accent: Int,
        quiet: Int,
        alarmOn: (String) -> Boolean,
        onToggle: ((String) -> Unit)? = null
    ) {
        row.removeAllViews()
        // Arabic reads right to left: الفجر on the right, العشاء last on the left.
        row.layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
        val dp = { v: Int -> (v * context.resources.displayMetrics.density).toInt() }
        for (p in prayers(t)) {
            val isNext = p.key == nextKey
            val col = LinearLayout(context)
            col.tag = p.key
            col.orientation = LinearLayout.VERTICAL
            col.gravity = Gravity.CENTER_HORIZONTAL
            row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            val name = TextView(context)
            name.text = context.getString(p.nameRes)
            name.textSize = 15f
            name.gravity = Gravity.CENTER
            name.setTextColor(if (isNext) accent else quiet)
            name.setTypeface(name.typeface, android.graphics.Typeface.BOLD)
            name.maxLines = 1
            col.addView(name, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

            val time = TextView(context)
            time.text = TimeFormat.clock(p.hours, hour24)
            time.textSize = 15f
            time.setTypeface(time.typeface, android.graphics.Typeface.BOLD)
            time.gravity = Gravity.CENTER
            time.setTextColor(if (isNext) accent else context.getColor(R.color.nadi_text_secondary))
            if (isNext) time.setTypeface(time.typeface, android.graphics.Typeface.BOLD)
            time.maxLines = 1
            col.addView(time, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

            val holder = LinearLayout(context)
            holder.gravity = Gravity.CENTER
            holder.isClickable = onToggle != null
            holder.minimumHeight = dp(32)
            val on = alarmOn(p.key)
            val mark = AdhanMark(context)
            mark.on = on
            mark.accentColor = accent
            mark.quietColor = quiet
            holder.addView(mark, LinearLayout.LayoutParams(dp(17), dp(17)))
            if (onToggle != null) holder.setOnClickListener { onToggle(p.key) }
            col.addView(holder, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
    }
}
