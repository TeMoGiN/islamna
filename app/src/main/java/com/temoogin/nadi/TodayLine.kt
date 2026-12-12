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
            col.orientation = LinearLayout.VERTICAL
            col.gravity = Gravity.CENTER_HORIZONTAL
            row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            val name = TextView(context)
            name.text = context.getString(p.nameRes)
            name.textSize = 14f
            name.gravity = Gravity.CENTER
            name.setTextColor(if (isNext) accent else quiet)
            name.setTypeface(name.typeface, android.graphics.Typeface.BOLD)
            androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                name, 9, 15, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            name.maxLines = 1
            col.addView(name, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

            val time = TextView(context)
            time.text = TimeFormat.clock(p.hours, hour24)
            time.textSize = 14f
            time.setTypeface(time.typeface, android.graphics.Typeface.BOLD)
            time.gravity = Gravity.CENTER
            time.setTextColor(if (isNext) accent else android.graphics.Color.parseColor("#2E3B33"))
            if (isNext) time.setTypeface(time.typeface, android.graphics.Typeface.BOLD)
            androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                time, 9, 15, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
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
