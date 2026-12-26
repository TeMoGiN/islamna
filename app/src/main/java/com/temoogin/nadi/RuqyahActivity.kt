package com.temoogin.nadi

import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

/** الرقية الشرعية: Quran passages, the duas from the licensed dataset, and short guidance. */
class RuqyahActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_ruqyah)

        val column = findViewById<LinearLayout>(R.id.columnRuqyah)
        prefs = Prefs(this)
        val quranFont = QuranFonts.faceFor(this, prefs.quranScript(), prefs.quranFont())
        val step = prefs.fontStep()
        val bodySize = (20.5f + step * 2f).coerceIn(14f, 34f)
        val captionSize = (13.5f + step).coerceIn(10f, 22f)

        fun caption(text: String) {
            val tv = TextView(this)
            tv.text = text
            tv.textSize = captionSize + 1f
            tv.setTextColor(Accent.color(this, R.attr.nadiAccentDeep))
            tv.gravity = Gravity.CENTER
            tv.setPadding(0, dp(18), 0, dp(6))
            column.addView(tv)
        }

        /**
         * One card. When it carries a count it behaves exactly like a dhikr card in
         * the adhkar sets: a tap adds one, the count stops at the target, and a
         * finished card takes the pale green panel and «تم ✓».
         */
        fun card(
            title: String,
            reference: String,
            body: CharSequence,
            kind: String? = null,
            index: Int = 0,
            target: Int = 1
        ) {
            val box = LinearLayout(this)
            box.orientation = LinearLayout.VERTICAL
            box.setBackgroundResource(R.drawable.bg_tezhip_card)
            box.setPadding(dp(14), dp(12), dp(14), dp(12))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.bottomMargin = dp(10)
            box.layoutParams = lp

            val head = TextView(this)
            head.text = if (reference.isEmpty()) title else "$title  ·  $reference"
            head.textSize = 14f
            head.gravity = Gravity.CENTER
            head.setTextColor(getColor(R.color.nadi_text_secondary))
            box.addView(head)

            val tv = TextView(this)
            tv.text = body
            quranFont?.let { tv.typeface = it }
            tv.textSize = bodySize
            TextSpacing.apply(tv)
            tv.setTextColor(getColor(R.color.tezhip_ink))
            tv.gravity = Gravity.CENTER
            tv.setPadding(0, dp(6), 0, 0)
            box.addView(tv)

            if (kind != null) {
                val goal = target.coerceAtLeast(1)
                val counter = MaterialButton(
                    this, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle
                )
                counter.textSize = 14f
                counter.isAllCaps = false

                fun render() {
                    val now = prefs.count(kind, index)
                    val reached = now >= goal
                    counter.text = if (reached) {
                        getString(R.string.adhkar_done, digits(now), digits(goal))
                    } else {
                        getString(R.string.adhkar_counter, digits(now), digits(goal))
                    }
                    box.setBackgroundResource(
                        if (reached) R.drawable.bg_tezhip_card_done else R.drawable.bg_tezhip_card
                    )
                }

                fun bump() {
                    val now = prefs.count(kind, index)
                    if (now >= goal) return
                    prefs.setCount(kind, index, now + 1)
                    render()
                }

                render()
                tv.setOnClickListener { bump() }
                counter.setOnClickListener { bump() }

                val row = LinearLayout(this)
                row.orientation = LinearLayout.HORIZONTAL
                row.gravity = Gravity.CENTER_VERTICAL
                row.setPadding(0, dp(12), 0, 0)
                row.addView(
                    counter,
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                )
                box.addView(row)
            }

            column.addView(box)
        }

        caption(getString(R.string.ruqyah_quran))
        Ruqyah.passages.forEachIndexed { index, passage ->
            val text = Ruqyah.text(this, passage)
            if (text == null) {
                card(passage.title, passage.reference, getString(R.string.quran_error))
            } else {
                // A surah that opens with a basmalah gets it on its own centred
                // line here too, exactly as in the adhkar and the reader.
                val lead = if (passage.from == 1 && Quran.hasBasmalah(this, passage.surah)) {
                    Basmalah.TEXT + "\n"
                } else {
                    ""
                }
                // A passage is recited through once; the count is progress, not a
                // number of repetitions the app invented.
                card(
                    passage.title, passage.reference,
                    Basmalah.centreLeading(lead + text), Ruqyah.KIND_QURAN, index, 1
                )
            }
        }

        caption(getString(R.string.ruqyah_duas))
        Ruqyah.duas(this).forEachIndexed { index, item ->
            // The counter carries the number, so the head no longer repeats it.
            card("", "", item.text, Adhkar.KIND_RUQYAH, index, item.repeat.coerceAtLeast(1))
        }

        caption(getString(R.string.ruqyah_guidance))
        val guide = TextView(this)
        guide.text = getString(R.string.ruqyah_guidance_body)
        guide.textSize = bodySize - 1f
        TextSpacing.apply(guide)
        guide.gravity = Gravity.CENTER
        guide.setTextColor(getColor(R.color.nadi_text))
        column.addView(guide)
    }

    /** Arabic-Indic digits, as on the adhkar counters. */
    private fun digits(n: Int): String {
        val sb = StringBuilder()
        for (c in n.toString()) sb.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        return sb.toString()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }
}
