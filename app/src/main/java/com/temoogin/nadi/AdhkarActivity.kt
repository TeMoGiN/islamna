package com.temoogin.nadi

import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class AdhkarActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var kind: String
    private lateinit var list: LinearLayout
    private lateinit var tvProgress: TextView
    private lateinit var tvDone: TextView
    private var quranFont: android.graphics.Typeface? = null
    private var shownFont = ""
    private var shownScript = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        prefs.pruneAdhkar()
        kind = intent.getStringExtra(EXTRA_KIND) ?: Adhkar.KIND_MORNING
        setContentView(R.layout.activity_adhkar)

        // The face he chose in «خط المصحف», so the adhkar read in the same face as
        // the page. Amiri until he picks another; QuranFonts owns that default.
        quranFont = QuranFonts.faceFor(this, prefs.quranScript(), prefs.quranFont())
        shownFont = prefs.quranFont()
        shownScript = prefs.quranScript()
        list = findViewById(R.id.listAdhkar)
        tvProgress = findViewById(R.id.tvProgress)
        tvDone = findViewById(R.id.tvDone)

        findViewById<TextView>(R.id.tvTitle).text = when (kind) {
            Adhkar.KIND_EVENING -> getString(R.string.evening_adhkar)
            Adhkar.KIND_SLEEP -> getString(R.string.sleep_adhkar)
            Adhkar.KIND_AFTER_PRAYER -> getString(R.string.after_prayer_adhkar)
            Adhkar.KIND_WAKING -> getString(R.string.waking_adhkar)
            Adhkar.KIND_JAWAMI -> getString(R.string.jawami_adhkar)
            Adhkar.KIND_PROPHETIC -> getString(R.string.prophetic_adhkar)
            else -> getString(R.string.morning_adhkar)
        }

        styleBand()
        findViewById<TextView>(R.id.btnFontUp).setOnClickListener {
            prefs.setFontStep(prefs.fontStep() + 1)
            build()
        }
        findViewById<TextView>(R.id.btnFontDown).setOnClickListener {
            prefs.setFontStep(prefs.fontStep() - 1)
            build()
        }
        findViewById<MaterialButton>(R.id.btnReset).setOnClickListener {
            for (i in Adhkar.set(this, kind).indices) prefs.setCount(kind, i, 0)
            build()
        }

        ReadingTools.bind(this, prefs) {
            quranFont = QuranFonts.faceFor(this, prefs.quranScript(), prefs.quranFont())
            shownFont = prefs.quranFont()
            shownScript = prefs.quranScript()
            build()
        }

        build()
    }

    override fun onResume() {
        super.onResume()
        // Back from the face picker: the adhkar take the new face at once.
        if (!this::prefs.isInitialized) return
        ReadingTools.refresh(this, prefs)
        if (prefs.quranFont() != shownFont || prefs.quranScript() != shownScript) {
            quranFont = QuranFonts.faceFor(this, prefs.quranScript(), prefs.quranFont())
            shownFont = prefs.quranFont()
            shownScript = prefs.quranScript()
            build()
        }
    }

    /**
     * The band keeps the proportions it was drawn at, and its title shrinks to
     * sit inside the gold field rather than running over the rule.
     */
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

    private fun build() {
        val items = Adhkar.set(this, kind)
        list.removeAllViews()

        items.forEachIndexed { index, dhikr ->
            val card = LinearLayout(this)
            card.orientation = LinearLayout.VERTICAL
            card.setBackgroundResource(R.drawable.bg_tezhip_card)
            card.setPadding(dp(16), dp(14), dp(16), dp(14))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.bottomMargin = dp(10)
            card.layoutParams = lp

            val text = TextView(this)
            text.text = Basmalah.layout(dhikr.text, plain = true)
            // The dhikr itself is Arabic religious text, so it is set in the
            // same face as the mushaf. Counters and numerals stay in the
            // interface font, where digits read more clearly.
            quranFont?.let { text.typeface = it }
            val bodySp = (17f + prefs.fontStep() * 2f).coerceIn(13f, 34f)
            text.textSize = bodySp
            TextSpacing.apply(text)
            text.setTextColor(getColor(R.color.tezhip_ink))
            card.addView(text)

            // A short dhikr — one that fits in two lines at the size he is reading
            // at — is centred and bold, so it sits in the middle of the card instead
            // of hanging at the right with an empty half beside it. Anything longer
            // keeps the right-aligned flow, because centring a full passage reads
            // worse, not better. The line count is measured here, before layout, so
            // the decision costs one measurement and no relayout.
            if (isShort(text.text, text.typeface, bodySp, cardWidthPx())) {
                text.gravity = Gravity.CENTER_HORIZONTAL
                text.setTypeface(text.typeface, android.graphics.Typeface.BOLD)
            }

            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(12), 0, 0)

            val target = dhikr.repeat.coerceAtLeast(1)
            val counter = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
            counter.textSize = 14f
            counter.isAllCaps = false

            // The count follows the reading: a tap on the dhikr or on the number
            // adds one, and it stops at the target rather than running past it.
            fun render() {
                val now = prefs.count(kind, index)
                val reached = now >= target
                counter.text = if (reached) {
                    getString(R.string.adhkar_done, digits(now), digits(target))
                } else {
                    getString(R.string.adhkar_counter, digits(now), digits(target))
                }
                // Finished entries take the pale green panel; the text stays at
                // full strength, since the shading alone says "done".
                card.setBackgroundResource(
                    if (reached) R.drawable.bg_tezhip_card_done else R.drawable.bg_tezhip_card
                )
                // the finished count takes the accent, so the word and the number say
                // "done" as well as the panel does
                counter.setTextColor(
                    getColor(if (reached) R.color.nadi_accent else R.color.tezhip_ink)
                )
            }

            fun bump() {
                val now = prefs.count(kind, index)
                if (now >= target) return
                prefs.setCount(kind, index, now + 1)
                render()
                updateProgress(items)
            }

            render()
            text.setOnClickListener { bump() }
            counter.setOnClickListener { bump() }
            row.addView(counter, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            card.addView(row)

            list.addView(card)
        }

        updateProgress(items)
    }

    /** The done count and the banner, refreshed on the same tap that moves a counter. */
    private fun updateProgress(items: List<Adhkar.Item>) {
        val doneCount = items.indices.count { prefs.count(kind, it) >= items[it].repeat.coerceAtLeast(1) }
        tvProgress.text = getString(R.string.adhkar_progress, digits(doneCount), digits(items.size))
        val complete = doneCount == items.size
        tvDone.visibility = if (complete) TextView.VISIBLE else TextView.GONE
        tvDone.text = when (kind) {
            Adhkar.KIND_EVENING -> getString(R.string.evening_complete)
            Adhkar.KIND_SLEEP -> getString(R.string.sleep_complete)
            Adhkar.KIND_AFTER_PRAYER -> getString(R.string.after_prayer_complete)
            Adhkar.KIND_WAKING -> getString(R.string.waking_complete)
            Adhkar.KIND_JAWAMI -> getString(R.string.jawami_complete)
            Adhkar.KIND_PROPHETIC -> getString(R.string.prophetic_complete)
            else -> getString(R.string.morning_complete)
        }
    }

    /** Arabic-Indic digits, because these numbers are read in Arabic. */
    private fun digits(n: Int): String {
        val western = n.toString()
        val sb = StringBuilder()
        for (c in western) sb.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        return sb.toString()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_KIND = "kind"
    }

    /** The width a dhikr is drawn into: the page padding and the card padding off the screen. */
    private fun cardWidthPx(): Int =
        resources.displayMetrics.widthPixels - dp(21 * 2) - dp(16 * 2)

    /** True when the text lays out in two lines or fewer at [sp] in [face]. */
    private fun isShort(
        body: CharSequence,
        face: android.graphics.Typeface?,
        sp: Float,
        widthPx: Int
    ): Boolean {
        if (widthPx <= 0 || body.isEmpty()) return false
        val paint = android.text.TextPaint().apply {
            typeface = face
            textSize = sp * resources.displayMetrics.scaledDensity
        }
        val layout = android.text.StaticLayout.Builder
            .obtain(body, 0, body.length, paint, widthPx)
            .setLineSpacing(0f, 1f)
            .setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY)
            .build()
        return layout.lineCount in 1..2
    }
}
