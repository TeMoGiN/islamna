package com.temoogin.nadi

import android.icu.text.SimpleDateFormat
import android.icu.util.Calendar as IcuCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Calendar as GregorianCalendar

/**
 * التقويم الهجري: the month from the phone's own Umm al-Qura calendar — the same one the
 * date line on the home screen uses — with the Gregorian day under each Hijri day. No
 * arithmetic of our own, so the calendar agrees with what people around him see.
 */
class HijriCalendarActivity : SimpleBase() {

    private val arabic = ULocale("ar-u-ca-islamic-umalqura")
    private lateinit var calendar: IcuCalendar
    private var monthOffset = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_hijri)
        BottomNav.attach(this, BottomNav.SECTIONS)

        calendar = IcuCalendar.getInstance(TimeZone.getDefault(), arabic)
        findViewById<android.view.View>(R.id.btnPrevMonth).setOnClickListener {
            monthOffset--
            render()
        }
        findViewById<android.view.View>(R.id.btnNextMonth).setOnClickListener {
            monthOffset++
            render()
        }
        render()
    }

    private fun render() {
        val base = IcuCalendar.getInstance(TimeZone.getDefault(), arabic)
        base.add(IcuCalendar.MONTH, monthOffset)
        base.set(IcuCalendar.DAY_OF_MONTH, 1)
        val monthName = SimpleDateFormat("MMMM y", arabic).format(base.time)
        findViewById<TextView>(R.id.tvHijriMonth).text = monthName

        val weekdays = findViewById<LinearLayout>(R.id.rowWeekdays)
        weekdays.removeAllViews()
        // The week starts on Saturday, and the first child sits on the right in RTL,
        // so Saturday is added first and lands in the right-hand column.
        for (name in listOf("س", "ح", "ن", "ث", "ر", "خ", "ج")) {
            val tv = TextView(this)
            tv.text = name
            tv.gravity = Gravity.CENTER
            tv.textSize = 12f
            tv.setTextColor(getColor(R.color.tezhip_gold_deep))
            tv.setTypeface(tv.typeface, android.graphics.Typeface.BOLD)
            weekdays.addView(tv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }

        val grid = findViewById<LinearLayout>(R.id.gridHijri)
        grid.removeAllViews()
        val daysInMonth = base.getActualMaximum(IcuCalendar.DAY_OF_MONTH)
        val firstWeekday = base.get(IcuCalendar.DAY_OF_WEEK) // 1 = Sunday ... 7 = Saturday
        // Saturday is the first column, so Saturday (7) gives 0 and Sunday (1) gives 1.
        val lead = firstWeekday % 7

        var row: LinearLayout? = null
        var column = 0
        for (i in 0 until lead) {
            if (row == null) row = newRow(grid)
            row?.addView(cell(""), LinearLayout.LayoutParams(0, dp(58), 1f))
            column++
        }
        for (day in 1..daysInMonth) {
            if (column % 7 == 0) {
                row = newRow(grid)
            }
            base.set(IcuCalendar.DAY_OF_MONTH, day)
            val millis = base.timeInMillis
            val gregorian = GregorianCalendar.getInstance().apply { timeInMillis = millis }
            val gDay = gregorian.get(GregorianCalendar.DAY_OF_MONTH)
            val isToday = day == todayDay() && monthOffset == 0
            row?.addView(cell(arabic(day), arabic(gDay), isToday), LinearLayout.LayoutParams(0, dp(58), 1f))
            val chosen = millis
            row?.getChildAt(row!!.childCount - 1)?.setOnClickListener {
                findViewById<TextView>(R.id.tvHijriPick).text = getString(
                    R.string.hijri_picked,
                    Hijri.format(this, chosen, true)
                )
            }
            column++
        }
        while (column % 7 != 0) {
            row?.addView(cell(""), LinearLayout.LayoutParams(0, dp(58), 1f))
            column++
        }
        findViewById<TextView>(R.id.tvHijriPick).text = ""
    }

    private fun newRow(parent: LinearLayout): LinearLayout {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        parent.addView(row, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        return row
    }

    /** One day: the Hijri number, and under it the Gregorian day, quieter and smaller,
     *  so the pair never reads as two equal numbers. */
    private fun cell(day: String, gregorian: String = "", today: Boolean = false): LinearLayout {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.gravity = Gravity.CENTER
        if (today) box.setBackgroundResource(R.drawable.bg_pill_on)
        if (day.isNotEmpty()) {
            val main = TextView(this)
            main.text = day
            main.gravity = Gravity.CENTER
            main.textSize = 15f
            main.setTypeface(main.typeface, android.graphics.Typeface.BOLD)
            main.setTextColor(if (today) Accent.color(this, R.attr.nadiOnAccent) else getColor(R.color.tezhip_ink))
            box.addView(main)
        }
        if (gregorian.isNotEmpty()) {
            val sub = TextView(this)
            sub.text = gregorian
            sub.gravity = Gravity.CENTER
            sub.textSize = 11f
            sub.setTextColor(if (today) Accent.color(this, R.attr.nadiOnAccent) else getColor(R.color.nadi_text_secondary))
            box.addView(sub)
        }
        return box
    }

    private fun todayDay(): Int {
        val now = IcuCalendar.getInstance(TimeZone.getDefault(), arabic)
        return now.get(IcuCalendar.DAY_OF_MONTH)
    }

    private fun arabic(n: Int): String {
        val sb = StringBuilder()
        for (c in n.toString()) sb.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        return sb.toString()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
