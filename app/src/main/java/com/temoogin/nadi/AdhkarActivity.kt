package com.temoogin.nadi

import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.material.button.MaterialButton

class AdhkarActivity : SimpleBase() {

    private lateinit var prefs: Prefs
    private lateinit var kind: String
    private lateinit var list: LinearLayout
    /** «س من ص», at the head of the page: it scrolls away with the page, never pinned. */
    private var tvProgress: TextView? = null
    private lateinit var tvDone: TextView
    private var quranFont: android.graphics.Typeface? = null
    private var adhkarFace: android.graphics.Typeface? = null
    private var shownFont = ""
    private var shownScript = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        prefs = Prefs(this)
        prefs.pruneAdhkar()
        kind = intent.getStringExtra(EXTRA_KIND) ?: Adhkar.KIND_MORNING
        setContentView(R.layout.activity_adhkar)
        BottomNav.attach(this, BottomNav.ADHKAR)

        // The face he chose in «خط المصحف», so the adhkar read in the same face as
        // the page. Amiri until he picks another; QuranFonts owns that default.
        quranFont = QuranFonts.faceFor(this, prefs.quranScript(), prefs.quranFont())
        adhkarFace = androidx.core.content.res.ResourcesCompat.getFont(
            this, R.font.scheherazade_bold
        )
        shownFont = prefs.quranFont()
        shownScript = prefs.quranScript()
        list = findViewById(R.id.listAdhkar)
        // The list now sits inside a column with the counter block under it, so the
        // scroll view is found by its own id instead of through the list's parent.
        scroller = findViewById(R.id.adhkarScroll)
        tvDone = findViewById(R.id.tvDone)
        tvProgress = findViewById(R.id.tvProgress)

        findViewById<TextView>(R.id.tvTitle).text = when (kind) {
            Adhkar.KIND_EVENING -> getString(R.string.evening_adhkar)
            Adhkar.KIND_SLEEP -> getString(R.string.sleep_adhkar)
            Adhkar.KIND_AFTER_PRAYER -> getString(R.string.after_prayer_adhkar)
            Adhkar.KIND_WAKING -> getString(R.string.waking_adhkar)
            Adhkar.KIND_JAWAMI -> getString(R.string.jawami_adhkar)
            Adhkar.KIND_PROPHETIC -> getString(R.string.prophetic_adhkar)
            Adhkar.KIND_CUSTOM -> getString(R.string.custom_adhkar)
            else -> getString(R.string.morning_adhkar)
        }

        // The size, the same way as the count: two words at the head of the page, part
        // of the page, so they leave with it when he reads and come back with it.
        findViewById<TextView>(R.id.btnFontUp)?.setOnClickListener {
            capturePlace()
            prefs.setFontStep(prefs.fontStep() + 1)
            build()
        }
        findViewById<TextView>(R.id.btnFontDown)?.setOnClickListener {
            capturePlace()
            prefs.setFontStep(prefs.fontStep() - 1)
            build()
        }
        findViewById<MaterialButton>(R.id.btnReset).setOnClickListener {
            capturePlace()
            for (i in Adhkar.set(this, kind).indices) prefs.setCount(kind, i, 0)
            build()
        }

        // Only when this screen still carries the chips (the mushaf does): the adhkar
        // page has none now, and binding to a missing view would fail.
        if (findViewById<TextView>(R.id.tvToolsFont) != null) {
            ReadingTools.bind(this, prefs) {
                capturePlace()
                quranFont = QuranFonts.faceFor(this, prefs.quranScript(), prefs.quranFont())
                shownFont = prefs.quranFont()
                shownScript = prefs.quranScript()
                build()
            }
        }

        build()
    }

    override fun onResume() {
        super.onResume()
        Accent.check(this)
        // Back from the face picker: the adhkar take the new face at once.
        if (!this::prefs.isInitialized) return
        ReadingTools.refresh(this, prefs)
        if (prefs.quranFont() != shownFont || prefs.quranScript() != shownScript) {
            capturePlace()
            quranFont = QuranFonts.faceFor(this, prefs.quranScript(), prefs.quranFont())
            shownFont = prefs.quranFont()
            shownScript = prefs.quranScript()
            build()
        }
    }

    /** The card under the reader's eye, held across a rebuild: its index in the list and
     *  how far into that card. A rebuild replaces every view, so the scroll position has
     *  to be carried over by hand or the list snaps back to its first card. */
    private var holdIndex = -1
    private var holdFrac = 0f
    private var holdPlace = false
    private var scroller: ScrollView? = null

    private fun capturePlace() {
        val sv = scroller ?: return
        if (list.childCount == 0) {
            holdPlace = false
            return
        }
        val y = sv.scrollY
        var index = 0
        while (index < list.childCount - 1 && list.getChildAt(index).bottom <= y) index++
        val child = list.getChildAt(index)
        holdIndex = index
        holdFrac = if (child.height > 0) ((y - child.top).toFloat() / child.height).coerceIn(0f, 1f) else 0f
        holdPlace = true
    }

    private fun restorePlace() {
        val sv = scroller ?: return
        sv.post {
            if (holdIndex in 0 until list.childCount) {
                val child = list.getChildAt(holdIndex)
                sv.scrollTo(0, (child.top + holdFrac * child.height).toInt())
            }
            holdPlace = false
        }
    }

    private fun build() {
        val items = Adhkar.set(this, kind)
        list.removeAllViews()

        items.forEachIndexed { index, dhikr ->
            val card = LinearLayout(this)
            card.orientation = LinearLayout.VERTICAL
            card.setBackgroundResource(R.drawable.bg_tezhip_card)
            // The count box is 40dp, four over the 36dp the uploaded build actually drew.
            // What it gives up against the 48dp step goes into the card: on a one-line
            // dhikr the card ends up 216dp, eight more than it reached at 48. The room
            // sits above the box, so the box keeps its place at the foot of the card
            // instead of leaving an empty band under it.
            card.setPadding(dp(16), dp(16), dp(16), dp(16))
            // Every card is at least tall enough for one line of dhikr, the gap and a
            // full-size counter: a one-line dhikr must not squeeze the tap target the
            // way a full card never does. The content centres in the extra room, so a
            // short card reads as deliberate rather than stretched.
            card.minimumHeight = dp(158)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.bottomMargin = dp(10)
            card.layoutParams = lp

            val text = TextView(this)
            text.text = Basmalah.layout(dhikr.text, plain = true)
            // Every dhikr is set in the heavy cut of Scheherazade New, the family the
            // mushaf face comes from: a real 700 weight, so the strokes thicken without
            // the smeared harakat a synthetic bold gives. One face, one weight, whether
            // the dhikr is one line or ten.
            text.typeface = adhkarFace ?: quranFont
            val bodySp = (19.5f + prefs.fontStep() * 2f).coerceIn(13f, 34f)
            text.textSize = bodySp
            TextSpacing.apply(text)
            text.setTextColor(getColor(R.color.tezhip_ink))
            // The dhikr takes all the room the counter leaves, and centres in it, so the
            // counter sits at the bottom of the card on every card, short or long.
            card.addView(
                text,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            )

            // A short dhikr — one that fits in two lines at the size he is reading
            // at — is centred, so it sits in the middle of the card instead of hanging
            // at the right with an empty half beside it. Anything longer keeps the
            // right-aligned flow, because centring a full passage reads worse, not
            // better. The weight is the same for every dhikr: no bold on the short
            // ones, so no entry looks heavier than its neighbour.
            // Centred both ways: horizontally so a short dhikr sits in the middle of the
            // card instead of hanging to one side, and vertically so the dhikr, its
            // virtue and the counter read as one block in the middle of the card at
            // every text size — no empty band left above the counter.
            text.gravity = Gravity.CENTER

            // The virtue, inside the card and under the dhikr, in a small muted line:
            // it belongs to the dhikr, so it reads as part of it, and it never takes
            // room the counter needs.
            if (dhikr.fadl.isNotEmpty()) {
                val fadl = TextView(this)
                fadl.text = dhikr.fadl
                fadl.textSize = 12.5f
                fadl.gravity = Gravity.CENTER
                fadl.setTextColor(getColor(R.color.tezhip_ink))
                fadl.alpha = 0.66f
                fadl.setPadding(0, dp(10), 0, 0)
                card.addView(fadl)
            }

            // One height for every card, short dhikr or long: the box he taps is the
            // same box everywhere, and it takes the whole width of the card.
            val counterHeight = dp(40)
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(14), 0, 0)
            row.minimumHeight = counterHeight

            val target = dhikr.repeat.coerceAtLeast(1)
            val counter = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
            counter.textSize = 20f
            counter.isAllCaps = false
            counter.minimumHeight = counterHeight
            counter.insetTop = 0
            counter.insetBottom = 0
            counter.gravity = Gravity.CENTER
            // The count is bold by weight, like every other bold line in the app, not
            // by size: the number has to read from arm's length without the box growing.
            counter.setTypeface(counter.typeface, android.graphics.Typeface.BOLD)

            // The count follows the reading: a tap on the dhikr or on the number
            // adds one, and it stops at the target rather than running past it.
            fun render() {
                // A target can be corrected without changing the card's stored index.
                val now = prefs.count(kind, index).coerceAtMost(target)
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
                    if (reached) Accent.color(this) else getColor(R.color.tezhip_ink)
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
            // The whole card is the tap target: the dhikr, the virtue under it and the
            // count line itself all add one. The children are not clickable, so a tap
            // anywhere inside the card reaches the card's own listener.
            card.isClickable = true
            card.isFocusable = true
            card.setOnClickListener { bump() }
            text.isClickable = false
            counter.setOnClickListener { bump() }
            row.addView(counter, LinearLayout.LayoutParams(0, counterHeight, 1f))
            card.addView(row)

            list.addView(card)

            // The book's note is reference material under its card, outside the
            // words being counted. The note itself does not increment the counter.
            if (dhikr.note.isNotEmpty()) {
                val note = TextView(this)
                note.text = dhikr.note
                note.textSize = 14f
                note.gravity = Gravity.CENTER
                note.setTextColor(getColor(R.color.tezhip_ink))
                note.alpha = 0.72f
                note.setPadding(dp(16), dp(2), dp(16), dp(12))
                list.addView(note)
            }
        }

        updateProgress(items)
        // The cards are rebuilt; put the reader back on the card he was on.
        if (holdPlace) restorePlace()
    }

    /** The done count and the banner, refreshed on the same tap that moves a counter. */
    private fun updateProgress(items: List<Adhkar.Item>) {
        val doneCount = items.indices.count { prefs.count(kind, it) >= items[it].repeat.coerceAtLeast(1) }
        tvProgress?.text = getString(R.string.adhkar_progress, digits(doneCount), digits(items.size))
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
