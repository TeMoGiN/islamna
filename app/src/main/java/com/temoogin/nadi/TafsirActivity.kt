package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/**
 * التفسير: آية واحدة، وأربعة تفاسير يختار بينها من شرائح في أعلاها. النص من قاعدة
 * البيانات التي مع التطبيق، والتعريف باسم التفسير ومؤلفه تحته، وزر يفتح الآية نفسها في
 * المصحف. أول فتح يفكّ القاعدة، فيظهر سطر يقول إنه يُجهَّز.
 */
class TafsirActivity : SimpleBase() {

    private var surah = 18
    private var ayah = 10
    private var chosen = TafsirDb.names.first()

    private var comparing = false
    private lateinit var compareColumn: android.view.ViewGroup
    private lateinit var compareButton: TextView

    private lateinit var chips: android.view.ViewGroup
    private lateinit var body: TextView
    private lateinit var note: TextView
    private lateinit var range: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_tafsir)
        BottomNav.attach(this, BottomNav.SECTIONS)

        // The verse comes from the caller: آية اليوم passes the verse it is showing, and
        // the sections open on today's verse when nothing is passed.
        surah = intent.getIntExtra(EXTRA_SURAH, 0)
        ayah = intent.getIntExtra(EXTRA_AYAH, 0)
        if (surah <= 0 || ayah <= 0) {
            val today = DailyVerse.today(this)?.second
            surah = today?.surah ?: 18
            ayah = today?.ayah ?: 10
        }

        chips = findViewById(R.id.rowTafsirChips)
        compareColumn = findViewById(R.id.colCompare)
        compareButton = findViewById(R.id.btnTafsirCompare)
        compareButton.setOnClickListener {
            comparing = !comparing
            buildChips()
            load()
        }
        body = findViewById(R.id.tvTafsirBody)
        note = findViewById(R.id.tvTafsirNote)
        range = findViewById(R.id.tvTafsirRange)

        val index = Quran.index(this).firstOrNull { it.number == surah }
        findViewById<TextView>(R.id.tvTafsirTitle).text =
            getString(R.string.tafsir_ref, index?.name ?: "", TimeFormat.arabic(ayah))

        findViewById<View>(R.id.btnTafsirMushaf).setOnClickListener {
            startActivity(
                Intent(this, MushafActivity::class.java)
                    .putExtra(MushafActivity.EXTRA_PAGE, Mushaf.pageOf(this, surah, ayah))
            )
        }

        buildChips()
        load()
    }

    private fun buildChips() {
        chips.removeAllViews()
        TafsirDb.names.forEach { name ->
            val chip = TextView(this)
            chip.text = name
            chip.textSize = 12f
            chip.gravity = Gravity.CENTER
            chip.setPadding(dp(10), dp(7), dp(10), dp(7))
            val on = name == chosen
            chip.setBackgroundResource(if (on) R.drawable.bg_pill_on else R.drawable.bg_section_tile)
            chip.setTextColor(
                if (on) Accent.color(this, R.attr.nadiOnAccent)
                else getColor(R.color.tezhip_ink)
            )
            chip.setOnClickListener {
                if (name != chosen) {
                    chosen = name
                    buildChips()
                    load()
                }
            }
            // The names are long: each chip keeps the width its text needs, and the
            // group drops the one that does not fit onto a second row.
            val lp = android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
            chips.addView(chip, lp)
        }
    }

    /** The text itself. The first run unpacks the database, so it runs off the UI thread. */
    private fun load() {
        body.visibility = View.GONE
        range.visibility = View.GONE
        note.visibility = View.VISIBLE
        note.setText(R.string.tafsir_preparing)

        val verse = surah to ayah
        val name = chosen
        if (comparing) {
            compareButton.setText(R.string.tafsir_compare_off)
            chips.visibility = android.view.View.GONE
            compareColumn.visibility = android.view.View.VISIBLE
            compareColumn.removeAllViews()
            Thread {
                val passages = TafsirDb.names.map { it to TafsirDb.passage(this, verse.first, verse.second, it) }
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    note.visibility = android.view.View.GONE
                    body.visibility = android.view.View.GONE
                    range.visibility = android.view.View.GONE
                    compareColumn.removeAllViews()
                    for ((edition, passage) in passages) {
                        val head = TextView(this)
                        head.text = getString(TafsirDb.author(edition))
                        head.textSize = 12.5f
                        head.setTypeface(head.typeface, android.graphics.Typeface.BOLD)
                        head.setTextColor(getColor(R.color.tezhip_gold_deep))
                        head.setPadding(0, dp(12), 0, dp(4))
                        compareColumn.addView(head)
                        val text = TextView(this)
                        text.text = passage?.text ?: getString(R.string.tafsir_missing)
                        text.textSize = 16f
                        text.setTextColor(getColor(R.color.tezhip_ink))
                        text.setLineSpacing(dp(8).toFloat(), 1f)
                        compareColumn.addView(text)
                    }
                }
            }.start()
            return
        }
        compareButton.setText(R.string.tafsir_compare)
        chips.visibility = android.view.View.VISIBLE
        compareColumn.visibility = android.view.View.GONE
        Thread {
            val passage = TafsirDb.passage(this, verse.first, verse.second, name)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                note.setText(TafsirDb.author(name))
                note.visibility = View.VISIBLE
                if (passage == null) {
                    body.visibility = View.GONE
                    range.visibility = View.GONE
                    note.setText(R.string.tafsir_missing)
                    return@runOnUiThread
                }
                body.text = passage.text
                body.visibility = View.VISIBLE
                if (passage.to > passage.from) {
                    range.text = getString(
                        R.string.tafsir_range,
                        TimeFormat.arabic(passage.from),
                        TimeFormat.arabic(passage.to)
                    )
                    range.visibility = View.VISIBLE
                }
            }
        }.start()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_SURAH = "surah"
        const val EXTRA_AYAH = "ayah"
    }
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
