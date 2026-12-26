package com.temoogin.nadi

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

/**
 * رمضان: الإمساكية، وقائمة العبادات، وجدول الشهر، وصيام التطوع، وزكاة الفطر والفدية
 * والزكاة، وأدلة الحج والعمرة. الأوقات من حساب الشمس في الجهاز، والتواريخ من تقويم
 * الهاتف، والحسابات كلها محلية: الشاشة تعمل بلا إنترنت.
 */
class RamadanActivity : SimpleBase() {

    private lateinit var prefs: Prefs
    private var tableOpen = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_ramadan)
        BottomNav.attach(this, BottomNav.SECTIONS)
        prefs = Prefs(this)

        addHeader()
        val list = findViewById<LinearLayout>(R.id.listRamadan)
        addToday(list)
        addChecklist(list)
        addTimetable(list)
        addFasts(list)
        addMoney(list)
        addGuides(list)
    }

    // ---------- رأس الشاشة ----------

    private fun addHeader() {
        findViewById<TextView>(R.id.tvRamadanStatus).text = RamadanTools.headline(this)
    }

    // ---------- إمساكية اليوم ----------

    private fun addToday(list: LinearLayout) {
        val box = card(R.string.ramadan_today_card)
        list.addView(box)

        val times = RamadanTools.todayTimes(this)
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.topMargin = dp(10)
        row.layoutParams = params

        val none = getString(R.string.ramadan_no_times)
        column(row, getString(R.string.ramadan_suhoor), times?.let { TimeFormat.clock(it.first, prefs.hour24()) } ?: none)
        column(row, getString(R.string.ramadan_iftar), times?.let { TimeFormat.clock(it.second, prefs.hour24()) } ?: none)
        box.addView(row)

        line(box, getString(R.string.ramadan_imsak_note))
    }

    private fun column(parent: LinearLayout, label: String, value: String) {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.gravity = Gravity.CENTER

        val title = TextView(this)
        title.text = label
        title.textSize = 12f
        title.gravity = Gravity.CENTER
        title.setTextColor(getColor(R.color.nadi_text_secondary))

        val number = TextView(this)
        number.text = value
        number.textSize = 20f
        number.gravity = Gravity.CENTER
        number.setTypeface(number.typeface, android.graphics.Typeface.BOLD)
        number.setTextColor(Accent.color(this))

        box.addView(title)
        box.addView(number)
        parent.addView(box, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
    }

    // ---------- قائمة العبادات ----------

    private fun addChecklist(list: LinearLayout) {
        val box = card(R.string.ramadan_check_title)
        list.addView(box)

        val progress = TextView(this)
        progress.textSize = 12f
        progress.setTextColor(getColor(R.color.nadi_text_secondary))
        progress.setPadding(0, dp(4), 0, dp(4))
        box.addView(progress)

        fun refresh() {
            progress.text = getString(
                R.string.ramadan_check_count,
                TimeFormat.arabic(RamadanCheck.count(this)),
                TimeFormat.arabic(RamadanCheck.KEYS.size)
            )
        }

        val items = listOf(
            R.string.ramadan_check_quran to "quran",
            R.string.ramadan_check_adhkar to "adhkar",
            R.string.ramadan_check_sawm to "sawm",
            R.string.ramadan_check_qiyam to "qiyam",
            R.string.ramadan_check_sadaqa to "sadaqa",
            R.string.ramadan_check_sila to "sila"
        )

        for ((labelRes, key) in items) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(7), 0, dp(7))

            val label = TextView(this)
            label.setText(labelRes)
            label.textSize = 14f
            label.setTypeface(label.typeface, android.graphics.Typeface.BOLD)
            label.setTextColor(getColor(R.color.tezhip_ink))
            row.addView(label, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            val mark = TextView(this)
            mark.textSize = 13f
            mark.gravity = Gravity.CENTER
            mark.setTextColor(Accent.color(this, R.attr.nadiOnAccent))

            fun paint() {
                val done = RamadanCheck.done(this, key)
                mark.text = if (done) "✓" else ""
                mark.setBackgroundResource(if (done) R.drawable.bg_pill_on else R.drawable.bg_pill_off)
            }
            paint()
            row.addView(mark, LinearLayout.LayoutParams(dp(28), dp(28)))

            row.setOnClickListener {
                RamadanCheck.toggle(this, key)
                paint()
                refresh()
            }
            box.addView(row)
        }
        refresh()
    }

    // ---------- جدول الشهر ----------

    private fun addTimetable(list: LinearLayout) {
        val box = card(R.string.ramadan_table_title)
        list.addView(box)

        val days = RamadanTools.timetable(this)
        if (days.isEmpty()) {
            line(box, getString(R.string.ramadan_no_times))
            return
        }

        val toggle = TextView(this)
        toggle.setText(R.string.ramadan_table_open)
        toggle.textSize = 13f
        toggle.setTypeface(toggle.typeface, android.graphics.Typeface.BOLD)
        toggle.setTextColor(Accent.color(this))
        toggle.setPadding(0, dp(8), 0, dp(4))
        box.addView(toggle)

        val holder = LinearLayout(this)
        holder.orientation = LinearLayout.VERTICAL
        holder.visibility = View.GONE
        box.addView(holder)

        tableRow(
            holder,
            getString(R.string.ramadan_col_day),
            getString(R.string.ramadan_col_suhoor),
            getString(R.string.ramadan_col_iftar),
            true,
            getColor(R.color.tezhip_gold_deep)
        )
        for (day in days) {
            tableRow(
                holder,
                TimeFormat.arabic(day.hijriDay) + "\n" + day.date,
                TimeFormat.clock(day.suhoor, prefs.hour24()),
                TimeFormat.clock(day.iftar, prefs.hour24()),
                false,
                getColor(R.color.tezhip_ink)
            )
        }

        toggle.setOnClickListener {
            tableOpen = !tableOpen
            holder.visibility = if (tableOpen) View.VISIBLE else View.GONE
            toggle.setText(if (tableOpen) R.string.ramadan_table_close else R.string.ramadan_table_open)
        }
    }

    private fun tableRow(
        parent: LinearLayout,
        first: String,
        second: String,
        third: String,
        header: Boolean,
        colour: Int
    ) {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(5), 0, dp(5))
        for (text in listOf(first, second, third)) {
            val cell = TextView(this)
            cell.text = text
            cell.textSize = 12.5f
            cell.gravity = Gravity.CENTER
            cell.setTextColor(colour)
            if (header) cell.setTypeface(cell.typeface, android.graphics.Typeface.BOLD)
            row.addView(cell, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        parent.addView(row)
    }

    // ---------- صيام التطوع ----------

    private fun addFasts(list: LinearLayout) {
        val box = card(R.string.ramadan_fast_title)
        list.addView(box)

        for (fast in RamadanTools.voluntaryFasts()) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(6), 0, dp(6))

            val name = TextView(this)
            name.setText(fast.nameRes)
            name.textSize = 13.5f
            name.setTypeface(name.typeface, android.graphics.Typeface.BOLD)
            name.setTextColor(getColor(R.color.tezhip_ink))
            row.addView(name, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            val date = TextView(this)
            date.text = fast.date
            date.textSize = 12.5f
            date.setTextColor(getColor(R.color.nadi_text_secondary))
            row.addView(date)

            box.addView(row)
        }
        line(box, getString(R.string.ramadan_fast_note))
    }

    // ---------- زكاة الفطر والفدية والزكاة ----------

    private fun addMoney(list: LinearLayout) {
        val box = card(R.string.ramadan_money_title)
        list.addView(box)

        val people = inputRow(box, R.string.ramadan_fitr_people)
        val price = inputRow(box, R.string.ramadan_fitr_price)
        val fitr = result(box)
        watch(people, price) { a, b -> fitr.text = getString(R.string.ramadan_total, money(a * b)) }

        val days = inputRow(box, R.string.ramadan_fidya_days)
        val perDay = inputRow(box, R.string.ramadan_fidya_price)
        val fidya = result(box)
        watch(days, perDay) { a, b -> fidya.text = getString(R.string.ramadan_total, money(a * b)) }

        val wealth = inputRow(box, R.string.ramadan_zakat_wealth)
        val zakat = result(box)
        watch(wealth, null) { a, _ ->
            zakat.text = getString(R.string.ramadan_zakat_amount, money(a * 0.025))
        }

        line(box, getString(R.string.ramadan_money_note))
    }

    private fun inputRow(box: LinearLayout, labelRes: Int): EditText {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.topMargin = dp(8)
        row.layoutParams = params

        val label = TextView(this)
        label.setText(labelRes)
        label.textSize = 12.5f
        label.setTextColor(getColor(R.color.nadi_text_secondary))
        row.addView(label, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val input = EditText(this)
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER or
            android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        input.textSize = 14f
        input.gravity = Gravity.CENTER
        input.setSingleLine(true)
        input.setTextColor(getColor(R.color.tezhip_ink))
        row.addView(input, LinearLayout.LayoutParams(dp(92), LinearLayout.LayoutParams.WRAP_CONTENT))

        box.addView(row)
        return input
    }

    private fun result(box: LinearLayout): TextView {
        val tv = TextView(this)
        tv.textSize = 14f
        tv.setTypeface(tv.typeface, android.graphics.Typeface.BOLD)
        tv.setTextColor(Accent.color(this))
        tv.setPadding(0, dp(2), 0, dp(4))
        box.addView(tv)
        return tv
    }

    private fun watch(first: EditText, second: EditText?, update: (Double, Double) -> Unit) {
        val listener = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                update(number(first), if (second == null) 0.0 else number(second))
            }
        }
        first.addTextChangedListener(listener)
        second?.addTextChangedListener(listener)
    }

    /** الأرقام تُقبل كما يكتبها: عربية أو لاتينية، وبفاصلة عشرية عربية أو نقطة. */
    private fun number(input: EditText): Double {
        val raw = input.text?.toString()?.trim() ?: return 0.0
        val latin = StringBuilder()
        for (c in raw) latin.append(if (c in '\u0660'..'\u0669') ('0' + (c - '\u0660')) else c)
        return latin.toString().replace('\u066B', '.').toDoubleOrNull() ?: 0.0
    }

    private fun money(value: Double): String {
        val text = String.format(Locale.US, "%.2f", value)
        if (!Locale.getDefault().language.startsWith("ar")) return text
        val out = StringBuilder()
        for (c in text) {
            when {
                c in '0'..'9' -> out.append('\u0660' + (c - '0'))
                c == '.' -> out.append('\u066B')
                else -> out.append(c)
            }
        }
        return out.toString()
    }

    // ---------- أدلة الحج والعمرة ----------

    private fun addGuides(list: LinearLayout) {
        val box = card(R.string.ramadan_guide_title)
        list.addView(box)
        collapsible(box, R.string.ramadan_umrah_title, R.string.ramadan_umrah_steps)
        collapsible(box, R.string.ramadan_hajj_title, R.string.ramadan_hajj_steps)
        line(box, getString(R.string.ramadan_guide_note))
    }

    /** عنوان يُفتح على خطواته ويُطوى، فالخطوات طويلة ولا تزاحم بقية الشاشة. */
    private fun collapsible(box: LinearLayout, titleRes: Int, bodyRes: Int) {
        val head = TextView(this)
        head.setText(titleRes)
        head.textSize = 14f
        head.setTypeface(head.typeface, android.graphics.Typeface.BOLD)
        head.setTextColor(getColor(R.color.tezhip_ink))
        head.setPadding(0, dp(12), 0, dp(4))

        val body = TextView(this)
        body.setText(bodyRes)
        body.textSize = 12.5f
        body.setLineSpacing(dp(4).toFloat(), 1f)
        body.setTextColor(getColor(R.color.nadi_text_secondary))
        body.visibility = View.GONE

        head.setOnClickListener {
            body.visibility = if (body.visibility == View.GONE) View.VISIBLE else View.GONE
        }
        box.addView(head)
        box.addView(body)
    }

    // ---------- أدوات ----------

    private fun card(titleRes: Int): LinearLayout {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setBackgroundResource(R.drawable.bg_card)
        box.setPadding(dp(16), dp(14), dp(16), dp(14))
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.topMargin = dp(12)
        box.layoutParams = params

        val title = TextView(this)
        title.setText(titleRes)
        title.textSize = 15f
        title.setTypeface(title.typeface, android.graphics.Typeface.BOLD)
        title.setTextColor(getColor(R.color.tezhip_gold_deep))
        box.addView(title)
        return box
    }

    private fun line(parent: LinearLayout, text: CharSequence) {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = 12f
        tv.setLineSpacing(dp(3).toFloat(), 1f)
        tv.setTextColor(getColor(R.color.nadi_text_secondary))
        tv.setPadding(0, dp(8), 0, 0)
        parent.addView(tv)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
