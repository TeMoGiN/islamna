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
        setContentView(R.layout.activity_ruqyah)

        val column = findViewById<LinearLayout>(R.id.columnRuqyah)
        val quranFont = androidx.core.content.res.ResourcesCompat.getFont(this, R.font.amiri_quran)
        styleBand()
        prefs = Prefs(this)
        val step = prefs.fontStep()
        val bodySize = (18f + step * 2f).coerceIn(14f, 34f)
        val captionSize = (12f + step).coerceIn(10f, 20f)

        fun caption(text: String) {
            val tv = TextView(this)
            tv.text = text
            tv.textSize = captionSize + 1f
            tv.setTextColor(getColor(R.color.nadi_accent_dark))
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
            head.setTextColor(getColor(R.color.nadi_text_secondary))
            box.addView(head)

            val tv = TextView(this)
            tv.text = body
            quranFont?.let { tv.typeface = it }
            tv.textSize = bodySize
            tv.setLineSpacing(0f, 1.9f)
            tv.setTextColor(getColor(R.color.tezhip_ink))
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
                val lead = if (passage.from == 1 && Quran.hasBasmalah(passage.surah)) {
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
        guide.setLineSpacing(0f, 1.7f)
        guide.gravity = Gravity.START
        guide.setTextColor(getColor(R.color.nadi_text))
        column.addView(guide)
    }

    /** The band keeps the proportions it was drawn at, and its title fits it. */
    private fun styleBand() {
        val box = findViewById<android.view.View>(R.id.boxBand)
        val title = findViewById<TextView>(R.id.tvTitle)
        box.post {
            val width = (box.parent as? android.view.View)?.width ?: box.width
            if (width <= 0) return@post
            val params = box.layoutParams
            params.height = (width * 0.15f).toInt()
            box.layoutParams = params
            val probe = android.text.TextPaint(title.paint)
            var size = width * 0.052f
            val maxWidth = width * 0.72f
            while (size > 8f) {
                probe.textSize = size
                if (probe.measureText(title.text.toString()) <= maxWidth) break
                size -= 0.5f
            }
            title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size)
        }
    }

    /** Arabic-Indic digits, as on the adhkar counters. */
    private fun digits(n: Int): String {
        val sb = StringBuilder()
        for (c in n.toString()) sb.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        return sb.toString()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
