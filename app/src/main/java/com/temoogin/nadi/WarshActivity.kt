package com.temoogin.nadi

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/**
 * قراءة رواية ورش: فهرس السور بأعداد آياتها في ورش، وبالضغط على سورة يفتح نصها.
 * الشاشة بنفس شكل شاشة المواضيع (activity_study)، والنص بخط مجمع الملك فهد.
 */
class WarshActivity : SimpleBase() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_study)
        BottomNav.attach(this, BottomNav.SECTIONS)

        val surah = intent.getIntExtra(EXTRA_SURAH, 0)
        if (surah > 0) showSurah(surah) else showList()
    }

    private fun showList() {
        findViewById<TextView>(R.id.tvStudyTitle).setText(R.string.warsh_title)
        findViewById<TextView>(R.id.tvSampleNote).apply {
            text = getString(R.string.warsh_note)
            visibility = View.VISIBLE
        }
        val list = findViewById<LinearLayout>(R.id.listStudy)
        list.removeAllViews()
        val index = Quran.index(this)
        for (surah in index) {
            val n = Warsh.ayahCount(this, surah.number)
            val card = card(
                surah.name,
                getString(R.string.warsh_count, arabic(n)) + " · " + getString(R.string.warsh_number, arabic(surah.number))
            )
            card.setOnClickListener {
                startActivity(
                    android.content.Intent(this, WarshActivity::class.java)
                        .putExtra(EXTRA_SURAH, surah.number)
                )
            }
            list.addView(card)
        }
    }

    private fun showSurah(number: Int) {
        val index = Quran.index(this)
        val meta = index.firstOrNull { it.number == number }
        val name = meta?.name ?: ""
        findViewById<TextView>(R.id.tvStudyTitle).text = name
        findViewById<TextView>(R.id.tvSampleNote).apply {
            text = getString(R.string.warsh_reading_note)
            visibility = View.VISIBLE
        }
        val list = findViewById<LinearLayout>(R.id.listStudy)
        list.removeAllViews()
        val ayahs = Warsh.ayahs(this, number)
        if (ayahs == null || ayahs.isEmpty()) {
            list.addView(note(getString(R.string.study_empty)))
            return
        }
        val body = TextView(this)
        val basmalah = Warsh.basmalah(this)
        body.text = buildString {
            if (Warsh.hasBasmalah(number)) {
                append(basmalah)
                append("\n")
            }
            for ((i, ayah) in ayahs.withIndex()) {
                append(ayah)
                append(" ")
                append(TimeFormat.arabic(i + 1))
                append("  ")
            }
        }
        body.textSize = 26f
        body.setLineSpacing(dp(14).toFloat(), 1f)
        body.setTypeface(Warsh.typeface(this))
        body.setTextColor(getColor(R.color.tezhip_ink))
        body.setTextDirection(View.TEXT_DIRECTION_RTL)
        list.addView(body)

        val back = note(getString(R.string.warsh_back))
        back.isClickable = true
        back.setOnClickListener { finish() }
        list.addView(back)
    }

    private fun card(title: String, sub: String): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setBackgroundResource(R.drawable.bg_section_tile)
        box.setPadding(dp(14), dp(13), dp(14), dp(13))
        val head = TextView(this)
        head.text = title
        head.textSize = 16f
        head.setTypeface(head.typeface, android.graphics.Typeface.BOLD)
        head.setTextColor(getColor(R.color.tezhip_ink))
        val line = TextView(this)
        line.text = sub
        line.textSize = 11f
        line.setTextColor(getColor(R.color.nadi_text_secondary))
        line.setPadding(0, dp(3), 0, 0)
        box.addView(head)
        box.addView(line)
        box.isClickable = true
        box.isFocusable = true
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = dp(8)
        box.layoutParams = lp
        return box
    }

    private fun note(text: String): TextView {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = 15f
        tv.setTextColor(getColor(R.color.tezhip_ink))
        tv.setPadding(0, dp(10), 0, dp(6))
        return tv
    }

    private fun arabic(n: Int): String = TimeFormat.arabic(n)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_SURAH = "surah_number"
    }
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
