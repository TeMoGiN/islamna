package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.MotionEvent
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat

/**
 * The mushaf page view: one page of the 604-page Madinah division on screen,
 * with a frame, a header carrying the surah, the juz and the page number, and
 * ayah numbers as rosettes. Swipe or use the buttons to turn the page.
 */
class MushafActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private var shownFont = ""
    private lateinit var btnMarksList: TextView
    private lateinit var btnMarkPage: TextView
    private lateinit var btnResume: TextView
    private lateinit var boxPage: android.view.View
    /** The page he stopped on before this screen opened, for «أكمل من …». */
    /** The place he was at before this screen opened: what «أكمل من» offers. */
    private var leftAt = 1
    /** True while the page was asked for by number, from the surah index. */
    /** The page he jumped to from the index, while that jump is still a visit. */
    private var visitPage = 0

    /** True when the next render is his own reading place and may be written as such.
     *  Opening on a page he asked to look at is a visit; turning a page or jumping to
     *  his own mark makes it his place again. */
    private var visitWritePending = true
    private var shownScript = ""
    private lateinit var tvHeaderJuz: TextView
    private lateinit var tvHeaderSurah: TextView
    private lateinit var tvHeaderPage: TextView
    private lateinit var tvSurahBand: TextView
    /** Character ranges of the verses drawn on this page, for tap-to-mark. */
    private val ayahRanges = mutableListOf<IntArray>()
    private var lastTap: Pair<Float, Float>? = null

    private lateinit var tvBasmalah: TextView
    private lateinit var boxSurahBand: android.view.View
    private lateinit var boxBasmalah: android.view.View
    private lateinit var tvBody: TextView
    /** حالة التلوين اللي الصفحة اترسمت بيها، علشان نعرف لو اتغيّرت من الإعدادات. */
    private var shownTajweed = false

    /** The page's own top padding, before the marks are given their room. */
    private var basePadTop = 0
    private var basePadBottom = 0
    private var pageIndex = 0
    private lateinit var tvFooterJuz: TextView
    private lateinit var tvFooter: TextView
    private lateinit var scrollPage: android.widget.ScrollView
    private var all: List<Mushaf.Page> = emptyList()
    private var cache = HashMap<Int, List<String>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_mushaf)
        // The five doors stay in place on the page too, as the mockup has it.
        BottomNav.attach(this, BottomNav.QURAN)
        scrollPage = findViewById(R.id.scrollPage)
        tvFooterJuz = findViewById(R.id.tvFooterJuz)
        tvFooter = findViewById(R.id.tvFooterPage)
        prefs = Prefs(this)
        // Reading a page is a sit-down job: the screen stays lit while this
        // screen is open and goes back to its own timeout when he leaves. No
        // permission is involved, and nothing runs in the background.
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        tvHeaderJuz = findViewById(R.id.tvHeaderJuz)
        tvHeaderSurah = findViewById(R.id.tvHeaderSurah)
        tvHeaderPage = findViewById(R.id.tvHeaderPage)
        tvSurahBand = findViewById(R.id.tvSurahBand)
        tvBasmalah = findViewById(R.id.tvBasmalah)
        boxSurahBand = findViewById(R.id.boxSurahBand)
        boxBasmalah = findViewById(R.id.boxBasmalah)
        tvBody = findViewById(R.id.tvMushafBody)
        basePadTop = tvBody.paddingTop
        basePadBottom = tvBody.paddingBottom
        tvBody.setOnTouchListener { _, event ->
            if (event.actionMasked == android.view.MotionEvent.ACTION_UP) {
                lastTap = event.x to event.y
            }
            false
        }
        tvBody.setOnClickListener {
            val (x, y) = lastTap ?: return@setOnClickListener
            val verse = verseAt(x, y) ?: return@setOnClickListener
            markDialog(verse[3], verse[4], x, y)
        }

        findViewById<android.view.View>(R.id.btnReadingMode).setOnClickListener {
            startActivity(android.content.Intent(this, QuranActivity::class.java))
        }

        try {
            open()
        } catch (t: Throwable) {
            showError(t)
        }
    }

    /** The face this page must be drawn in, for the script it is showing. */
    private fun applyFace() {
        shownFont = prefs.quranFont()
        shownScript = prefs.quranScript()
        try {
            QuranFonts.faceFor(this, shownScript, shownFont)?.let { tvBody.typeface = it }
        } catch (t: Throwable) {
            // fall back to the system font rather than failing the screen
        }
    }

    override fun onResume() {
        super.onResume()
        Accent.check(this)
        // Back from the face picker: take the new face without leaving the page.
        val face = prefs.quranFont()
        val script = prefs.quranScript()
        ReadingTools.refresh(this, prefs)
        // التلوين مفتاحه في الإعدادات: لو اتغيّر وهو راجع للمصحف، الصفحة بتترسم
        // تاني فورًا. من غير ده الصفحة المفتوحة كانت بتفضل من غير ألوان.
        val tajweed = prefs.tajweed()
        if (face != shownFont || script != shownScript || tajweed != shownTajweed) {
            shownTajweed = tajweed
            // A new face or a new colouring is a redraw of the page he is on, not a
            // jump back to its first line: the place is read before the new metrics
            // draw it, or the redraw starts the page from its head.
            capturePlace()
            applyFace()
            render()
        }
        // Coming back to the app lands on his newest mark, the same rule a cold open
        // uses. The first resume is the screen opening, which open() already placed, so
        // a surah he tapped in the index still opens on that surah.
        if (returnedOnce) {
            val mark = prefs.newestMarkPage()
            val index = if (mark > 0) all.indexOfFirst { it.number == mark } else -1
            if (index >= 0 && index != pageIndex) jumpTo(mark)
        }
        returnedOnce = true
    }

    override fun onPause() {
        super.onPause()
        // Where he actually stopped, written on the way out: a page he reached from the
        // surah list or from a mark is where he was reading, and it is what the next
        // open has to come back to.
        savePlace()
    }

    /** The place on screen, page and line, kept for the next open. */
    private fun savePlace() {
        if (all.isEmpty() || tvBody.layout == null) return
        capturePlace()
        val page = all[pageIndex].number
        prefs.setLastPage(page)
        prefs.setReadingPlace(page, anchorOffset, anchorFrac)
    }

    private fun open() {
        all = Mushaf.pages(this)
        if (all.isEmpty()) {
            showError(IllegalStateException("pages asset: " + (Mushaf.error() ?: "empty")))
            return
        }

        // Where he actually stopped, read before this screen moves the position.
        leftAt = prefs.lastPage()
        visitPage = intent.getIntExtra(EXTRA_PAGE, 0)

        // Opened from the surah list or the resume row: go straight to that page.
        // Otherwise carry on from the page he last read.
        val wanted = intent.getIntExtra(EXTRA_PAGE, 0)
        // A page named in the intent is somewhere he asked to look; opening without one
        // is him coming back to where he was, and that is his place.
        visitWritePending = wanted <= 0
        // Opening the mushaf goes to the mark he made last when there is one, and to
        // the place he stopped at when there is not. The place is still written as he
        // reads, so removing the mark falls back to it.
        val newestMark = prefs.newestMarkPage()
        val markIndex = if (newestMark > 0) {
            val exact = all.indexOfFirst { it.number == newestMark }
            // A page number outside the range is clamped into it, never dropped.
            if (exact >= 0) exact else if (newestMark < all.first().number) 0 else all.lastIndex
        } else {
            -1
        }
        pageIndex = if (wanted > 0) {
            all.indexOfFirst { it.number == wanted }.let { if (it >= 0) it else 0 }
        } else if (markIndex >= 0) {
            markIndex
        } else {
            (prefs.lastPage() - 1).coerceIn(0, all.lastIndex)
        }

        // Coming back to the page he stopped on: the line he was on goes back under
        // his eye, not the page's head. The offset belongs to this page's text, so it
        // is only used for the page it was taken from.
        if (prefs.placePage() == all[pageIndex].number && prefs.placeOffset() >= 0) {
            anchorOffset = prefs.placeOffset()
            anchorFrac = prefs.placeFraction()
            keepPlace = true
        }

        applyFace()

        // The same two choices as الإعدادات, right above the page.
        ReadingTools.bind(this, prefs) {
            // Same page, same place: only the face or the script changed.
            capturePlace()
            applyFace()
            render()
        }
        // The chips sit on this screen's paper page, not on the night page the other
        // reading screens show, so they take the page ink and the paper face here and
        // keep the dark card everywhere else.
        listOf(R.id.tvToolsFont, R.id.tvToolsScript).forEach { id ->
            findViewById<TextView>(id).apply {
                setTextColor(getColor(R.color.page_ink))
                setBackgroundResource(R.drawable.bg_r2_card_paper)
            }
        }

        btnMarksList = findViewById(R.id.btnMarksList)
        btnResume = findViewById(R.id.btnResume)
        btnMarksList.setOnClickListener { showMarks() }
        // «علامة»: the page on screen, marked or unmarked, written the moment it is
        // tapped so it survives leaving the screen and the app.
        btnMarkPage = findViewById(R.id.btnMarkPage)
        btnMarkPage.setOnClickListener {
            val number = all[pageIndex].number
            val marked = prefs.togglePageMark(number)
            Toast.makeText(
                this,
                getString(
                    if (marked) R.string.mark_added else R.string.mark_deleted,
                    TimeFormat.arabic(number)
                ),
                Toast.LENGTH_SHORT
            ).show()
            render()
        }
        btnResume.setOnClickListener { jumpTo(leftAt) }

        // The bar the mockup draws: listen, the page's tools, and the marks.
        findViewById<android.view.View>(R.id.btnListen).setOnClickListener {
            val page = all[pageIndex]
            startActivity(
                android.content.Intent(this, ListenActivity::class.java)
                    .putExtra(ListenActivity.EXTRA_SURAH, page.firstSurah)
                    .putExtra(ListenActivity.EXTRA_AYAH, page.firstAyah)
            )
        }
        findViewById<android.view.View>(R.id.btnMarks).setOnClickListener { showMarks() }
        findViewById<android.view.View>(R.id.btnAa).setOnClickListener { showPageTools() }

        // Zooming redraws this same page in place. It never recreates the screen: a
        // recreation rebuilds from the intent that opened it, so a page he reached by
        // turning came back as the page he first arrived on, and the reading place in
        // the page was lost with it.
        findViewById<TextView>(R.id.btnFontUp).setOnClickListener { zoom(1) }
        findViewById<TextView>(R.id.btnFontDown).setOnClickListener { zoom(-1) }

        // The outlined buttons carry the theme accent from their style, and a style beats
        // a layout attribute, so the page ink has to be set on them here: on the paper
        // page the night accent is a pale green that nearly vanishes.
        listOf(R.id.btnPrevPage, R.id.btnNextPage, R.id.btnShareTrace).forEach { id ->
            findViewById<TextView>(id).setTextColor(getColor(R.color.page_ink))
        }
        findViewById<android.view.View>(R.id.btnPrevPage).setOnClickListener { turn(-1) }
        findViewById<android.view.View>(R.id.btnNextPage).setOnClickListener { turn(1) }

        boxPage = findViewById(R.id.boxPage)

        render()
    }

    /** The phone is the only place this can be observed, so the reason goes on screen. */
    private fun showError(t: Throwable) {
        val trace = buildString {
            val version = try {
                packageManager.getPackageInfo(packageName, 0).versionName
            } catch (e: Throwable) {
                "?"
            }
            append(getString(R.string.app_name)).append(' ').append(version).append(" · mushaf\n")
            append(t.javaClass.name).append(": ").append(t.message).append("\n\n")
            for (line in t.stackTrace.take(20)) append(line.toString()).append("\n")
        }
        tvBody.textSize = 13f
        tvBody.text = getString(R.string.quran_error) + "\n\n" + trace
        val button = findViewById<android.view.View>(R.id.btnShareTrace)
        button.visibility = android.view.View.VISIBLE
        button.setOnClickListener {
            try {
                val dir = getExternalFilesDir(null) ?: filesDir
                val file = java.io.File(dir, "nadi-mushaf-error.txt")
                file.writeText(trace)
                val share = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, trace)
                }
                startActivity(android.content.Intent.createChooser(share, getString(R.string.share_trace)))
            } catch (inner: Throwable) {
                // the text is already on screen, which is the important part
            }
        }
    }

    /**
     * The pages he marked. Two things are his mark: a page he marked with «علامة», and
     * the verse bookmark — which is a mark he made and which the chip never counted, so
     * a bookmark read as «العلامات (٠)». Nothing already saved is moved or dropped.
     */
    private fun markedPages(): List<Int> {
        val marks = prefs.pageMarks().toMutableList()
        val mark = prefs.bookmark()
        if (mark != null) {
            val page = Mushaf.pageOf(this, mark.first, mark.second)
            if (page > 0 && !marks.contains(page)) marks.add(0, page)
        }
        return marks
    }

    /** The two mark chips and the resume chip, from the page actually on screen. */
    private fun updateMarkChips(page: Mushaf.Page) {
        btnMarksList.text = getString(
            R.string.mark_list, TimeFormat.arabic(markedPages().size)
        )
        // The button says what it will do to this page, and the list beside it counts
        // what is actually saved.
        btnMarkPage.text = getString(
            if (prefs.isPageMarked(page.number)) R.string.mark_put_done else R.string.mark_put
        )
        // «أكمل من» is the place he left, offered only while he is still standing
        // on the page he jumped to: turning a page makes that page his place and
        // the chip goes. Both numbers are read from the live state, never from a
        // copy taken when the screen opened.
        val canResume = visitPage > 0 && page.number == visitPage &&
            leftAt > 1 && leftAt != page.number
        btnResume.visibility = if (canResume) android.view.View.VISIBLE else android.view.View.GONE
        if (canResume) {
            btnResume.text = getString(
                R.string.resume_chip, getString(R.string.resume_page, TimeFormat.arabic(leftAt))
            )
        }
    }

    private fun jumpTo(pageNumber: Int) {
        val index = all.indexOfFirst { it.number == pageNumber }
        if (index < 0) return
        pageIndex = index
        visitWritePending = true
        render()
    }

    /** The Aa button: the page's own tools in one place — the text size, the face, the
     *  script, and the way into the surah index. */
    private fun showPageTools() {
        val rows = listOf(
            getString(R.string.font_larger) to { findViewById<android.view.View>(R.id.btnFontUp).performClick() },
            getString(R.string.font_smaller) to { findViewById<android.view.View>(R.id.btnFontDown).performClick() },
            getString(R.string.font_pick) to { startActivity(android.content.Intent(this, FontsActivity::class.java)) },
            getString(R.string.script_pick) to {
                SettingsDialogs.script(this, prefs) {
                    ReadingTools.refresh(this, prefs)
                    applyFace()
                    capturePlace()
                    render()
                }
            },
            getString(R.string.mode_reading) to { startActivity(android.content.Intent(this, QuranActivity::class.java)) }
        )
        val box = android.widget.LinearLayout(this)
        box.orientation = android.widget.LinearLayout.VERTICAL
        box.setBackgroundResource(R.drawable.bg_r2_card_paper)
        val pad = (14 * resources.displayMetrics.density).toInt()
        box.setPadding(pad, pad, pad, pad)
        val dialog = android.app.Dialog(this)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dialog.setContentView(box)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        rows.forEach { (label, action) ->
            val row = TextView(this)
            row.text = label
            row.textSize = 16f
            row.gravity = android.view.Gravity.CENTER
            row.setTextColor(getColor(R.color.page_ink))
            row.setPadding(0, pad, 0, pad)
            row.setOnClickListener {
                dialog.dismiss()
                action()
            }
            box.addView(row)
        }
        dialog.show()
    }

    /** His marks, each with the surah it opens, a way to jump to it and a way to drop it. */
    private fun showMarks() {
        val marks = markedPages()
        if (marks.isEmpty()) {
            NadiDialog.message(
                this,
                getString(R.string.mark_list_title),
                getString(R.string.mark_none),
                getString(R.string.mark_close)
            )
            return
        }
        val rows = marks.map { number ->
            number to (all.firstOrNull { it.number == number }?.surahNames?.firstOrNull() ?: "")
        }
        val inflater = android.view.LayoutInflater.from(this)
        val adapter = object : android.widget.BaseAdapter() {
            var onRemoved: (() -> Unit)? = null

            override fun getCount(): Int = rows.size
            override fun getItem(position: Int): Any = rows[position]
            override fun getItemId(position: Int): Long = rows[position].first.toLong()
            override fun getView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup?): android.view.View {
                val row = convertView ?: inflater.inflate(R.layout.item_page_mark, parent, false)
                val (number, surah) = rows[position]
                row.findViewById<TextView>(R.id.tvMarkLine).text = getString(
                    R.string.mark_line, TimeFormat.arabic(number), surah
                )
                row.findViewById<TextView>(R.id.btnMarkRemove).setOnClickListener {
                    // The verse bookmark is removed as a bookmark; a page mark as a mark.
                    val mark = prefs.bookmark()
                    if (mark != null && Mushaf.pageOf(this@MushafActivity, mark.first, mark.second) == number) {
                        val was = prefs.bookmark()
                        prefs.clearBookmark()
                        if (was != null) {
                            prefs.forgetNewestMark(Mushaf.pageOf(this@MushafActivity, was.first, was.second))
                        }
                    } else {
                        prefs.togglePageMark(number)
                    }
                    Toast.makeText(
                        this@MushafActivity,
                        getString(R.string.mark_deleted, TimeFormat.arabic(number)),
                        Toast.LENGTH_SHORT
                    ).show()
                    render()
                    onRemoved?.invoke()
                }
                return row
            }
        }
        val list = android.widget.ListView(this)
        list.adapter = adapter
        list.divider = null
        val dialog = NadiDialog.custom(
            this,
            getString(R.string.mark_list_title),
            list,
            null,
            getString(R.string.mark_close)
        )
        // A tap on a mark takes him there and closes the list: the page changes behind
        // the sheet, so leaving the sheet open made the tap look like nothing happened.
        list.setOnItemClickListener { _, _, which, _ ->
            dialog.dismiss()
            jumpTo(rows[which].first)
        }
        // The row's own remove button closes the card itself: the view hierarchy does
        // not lead back to the dialog, so the dialog is handed to it directly.
        adapter.onRemoved = { dialog.dismiss() }
    }

    // ---- page turning by finger -------------------------------------------------
    //
    /** The page he is on, and when he landed on it. */
    private var countingPage: Int = -1
    private var landedAt: Long = 0L

    /**
     * A page counts for the khatma once it has been in front of him for
     * [READ_MILLISECONDS]. Five seconds is long enough that a quick flip through to a
     * surah does not count, and short enough that real reading is never questioned.
     */
    private fun countIfRead(page: Int) {
        // الكهف on screen means Friday's reminder has been answered.
        if (Mushaf.hasSurah(this, page, 18)) FridayKahfAlarm.markRead(this)
        val now = System.currentTimeMillis()
        val previous = countingPage
        val stayed = now - landedAt
        if (previous > 0 && previous != page && stayed >= READ_MILLISECONDS) {
            Khatma.recordPage(this, previous)
        }
        if (page != previous) {
            countingPage = page
            landedAt = now
        }
    }

    // The page follows the finger while he drags and settles when he lets go. The
    // direction is the Arabic book's: the leaf turns from left to right, so moving
    // the page right shows the NEXT page (which comes in from the left), and moving
    // it left shows the previous one. A vertical scroll never turns a page, and a
    // second finger cancels the gesture instead of guessing.

    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var dragging = false
    private var multiTouch = false

    private val touchSlop by lazy {
        android.view.ViewConfiguration.get(this).scaledTouchSlop
    }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        when (ev.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                downX = ev.x; downY = ev.y; lastX = ev.x
                dragging = false
                multiTouch = false
            }
            android.view.MotionEvent.ACTION_POINTER_DOWN -> {
                // pinching or a second finger: this gesture is not a page turn
                multiTouch = true
                if (dragging) {
                    dragging = false
                    settlePage(0f)
                }
            }
            android.view.MotionEvent.ACTION_MOVE -> {
                if (multiTouch) return super.dispatchTouchEvent(ev)
                val dx = ev.x - downX
                val dy = ev.y - downY
                if (!dragging) {
                    if (kotlin.math.abs(dx) > touchSlop && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.5f) {
                        dragging = true
                        boxPage.translationX = 0f
                    } else {
                        return super.dispatchTouchEvent(ev)
                    }
                }
                lastX = ev.x
                boxPage.translationX = resist(dx)
                return true
            }
            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                if (dragging) {
                    dragging = false
                    settlePage(ev.x - lastX)
                    return true
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    /**
     * Past the ends the page still moves, but only a third as far, and it always
     * comes back: there is no page 0 and no page after the last one, so a drag
     * there can never leave a blank screen.
     */
    private fun resist(dx: Float): Float {
        val wantsNext = dx > 0
        val atEdge = if (wantsNext) pageIndex >= all.lastIndex else pageIndex <= 0
        return if (atEdge) dx / 3f else dx
    }

    private fun settlePage(velocityX: Float) {
        val width = boxPage.width.toFloat().coerceAtLeast(1f)
        val dx = boxPage.translationX
        val wantsNext = dx > 0
        val atEdge = if (wantsNext) pageIndex >= all.lastIndex else pageIndex <= 0
        val far = kotlin.math.abs(dx) > width * 0.3f
        val quick = kotlin.math.abs(velocityX) > width * 0.8f
        if (!atEdge && (far || quick)) {
            // out in the direction of the drag, then the new page in from the other side
            val out = if (wantsNext) width else -width
            boxPage.animate().translationX(out).setDuration(150).withEndAction {
                pageIndex = (pageIndex + if (wantsNext) 1 else -1).coerceIn(0, all.lastIndex)
                render()
                boxPage.translationX = -out
                boxPage.animate().translationX(0f).setDuration(170).start()
            }.start()
        } else {
            boxPage.animate().translationX(0f).setDuration(140).start()
        }
    }

    private fun turn(delta: Int) {
        val next = (pageIndex + delta).coerceIn(0, all.lastIndex)
        if (next == pageIndex) return
        pageIndex = next
        visitWritePending = true
        render()
    }

    /** Where the eye is, held across a redraw: the line's first character and how far
     *  into that line, so the same words stay under the eye at the new size. A fraction
     *  of the whole page's height would drift, because the height itself changes. */
    /** The first resume belongs to opening the screen; only later ones are a return. */
    private var returnedOnce = false

    private var anchorOffset = -1
    private var anchorFrac = 0f
    private var keepPlace = false

    private fun baseSpFor(page: Mushaf.Page): Float = when {
        ayahCountOf(page) <= 6 -> 24f
        ayahCountOf(page) <= 8 -> 22f
        ayahCountOf(page) <= 10 -> 20f
        ayahCountOf(page) <= 13 -> 18.5f
        else -> 17.5f
    }

    private fun textSizeFor(page: Mushaf.Page, step: Int): Float =
        (baseSpFor(page) + step * 2.5f).coerceIn(12f, 44f)

    private fun capturePlace() {
        val layout = tvBody.layout ?: return
        val y = scrollPage.scrollY
        val line = layout.getLineForVertical(y).coerceIn(0, (layout.lineCount - 1).coerceAtLeast(0))
        val top = layout.getLineTop(line)
        val bottom = layout.getLineBottom(line)
        anchorOffset = layout.getLineStart(line)
        anchorFrac = if (bottom > top) ((y - top).toFloat() / (bottom - top)).coerceIn(0f, 1f) else 0f
        keepPlace = true
    }

    /** Redraw the page at the next size without moving the reader. At the floor and the
     *  ceiling the size does not change, so nothing is redrawn and nothing moves. */
    /** A button at the end of its range is dimmed and stops taking taps, so a tap that
     *  cannot change anything never reads as a button that stopped working. */
    private fun updateZoomButtons() {
        val page = all[pageIndex]
        val step = prefs.quranStep()
        val size = textSizeFor(page, step)
        val up = findViewById<TextView>(R.id.btnFontUp)
        val down = findViewById<TextView>(R.id.btnFontDown)
        val nextUp = (step + 1).coerceIn(Prefs.STEP_MIN, Prefs.STEP_MAX)
        val nextDown = (step - 1).coerceIn(Prefs.STEP_MIN, Prefs.STEP_MAX)
        val canUp = nextUp != step && textSizeFor(page, nextUp) != size
        val canDown = nextDown != step && textSizeFor(page, nextDown) != size
        up.isEnabled = canUp
        down.isEnabled = canDown
        up.alpha = if (canUp) 1f else 0.35f
        down.alpha = if (canDown) 1f else 0.35f
    }

    private fun zoom(delta: Int) {
        val page = all[pageIndex]
        val step = prefs.quranStep()
        val before = textSizeFor(page, step)
        val next = (step + delta).coerceIn(Prefs.STEP_MIN, Prefs.STEP_MAX)
        if (next == step || textSizeFor(page, next) == before) return
        capturePlace()
        prefs.setQuranStep(next)
        render()
    }

    private fun restorePlace() {
        scrollPage.post {
            val layout = tvBody.layout
            if (layout != null && anchorOffset >= 0) {
                val line = layout.getLineForOffset(
                    anchorOffset.coerceIn(0, layout.text.length)
                ).coerceIn(0, (layout.lineCount - 1).coerceAtLeast(0))
                val top = layout.getLineTop(line)
                val bottom = layout.getLineBottom(line)
                scrollPage.scrollTo(0, (top + anchorFrac * (bottom - top)).toInt())
            }
            keepPlace = false
        }
    }

    /** Read by the zoom tests: the page on screen, and the first character of the line
     *  at the top of the scroll. Both are what "the same place" means on this screen. */
    internal fun pageOnScreen(): Int = if (all.isEmpty()) 0 else all[pageIndex].number

    internal fun topLineOffset(): Int {
        val layout = tvBody.layout ?: return -1
        return layout.getLineStart(layout.getLineForVertical(scrollPage.scrollY))
    }

    internal fun bodyTextSize(): Float = tvBody.textSize

    /** Read by the reopen tests: the line the screen is holding for this page. */
    internal fun heldOffset(): Int = anchorOffset

    private fun render() {
        val page = all[pageIndex]
        // Opened from the index to look at another page: that is a visit, not a
        // move of his place, so the position he stopped on stays where it was.
        // Where he is is where he is: the position is written for every page he
        // lands on, so the resume chip and the marks list always read live state.
        if (visitWritePending) {
            prefs.setLastPage(page.number)
            // A page he turned to starts at its head, so that is the place for it.
            prefs.setReadingPlace(page.number, 0, 0f)
        }
        SurahProgress.record(this, page.number)
        // The daily wird counts the page the first time he opens it today, and
        // says so the moment the target is met — once, on that day.
        val wird = Wird.record(this, page.number)
        // The khatma counts what he actually reads, but only once he has stayed on the
        // page long enough to be reading it rather than flipping past it to a surah.
        countIfRead(page.number)
        if (wird.doneToday && Wird.announceOnce(this)) showWirdDone()
        updateMarkChips(page)

        tvFooterJuz.text = getString(R.string.mushaf_juz, TimeFormat.arabic(page.juz))
        tvFooter.text = if (prefs.tajweed())
            getString(R.string.mushaf_page, TimeFormat.arabic(page.number)) + " · " +
                getString(R.string.mushaf_tajweed_legend)
        else getString(R.string.mushaf_page, TimeFormat.arabic(page.number))
        tvHeaderJuz.text = getString(R.string.mushaf_juz, TimeFormat.arabic(page.juz))
        tvHeaderPage.text = getString(R.string.mushaf_page, TimeFormat.arabic(page.number))
        // One line under the name, as the mockup has it: the juz and the page, nothing else.
        findViewById<TextView>(R.id.tvHeaderSub).text = getString(
            R.string.mushaf_head_sub,
            TimeFormat.arabic(page.juz),
            TimeFormat.arabic(page.number)
        )

        val startsSurah = page.firstAyah == 1
        // One rule everywhere: the band carries the surah name when a surah
        // starts on this page, and the header carries it when one continues.
        if (startsSurah) {
            boxSurahBand.visibility = android.view.View.VISIBLE
            // The plate carries the name and, under it, one quiet line: where the surah
            // was revealed and how many ayahs it has. One line, never two labels.
            val name = page.surahNames.first()
            val place = getString(
                if (SurahRevelation.isMakki(page.firstSurah)) R.string.mushaf_makki
                else R.string.mushaf_madani
            )
            val sub = getString(
                R.string.mushaf_surah_sub,
                place,
                TimeFormat.arabic(Quran.index(this).firstOrNull { it.number == page.firstSurah }?.ayahCount ?: 0)
            )
            val plate = android.text.SpannableStringBuilder(name).append("\n").append(sub)
            plate.setSpan(
                android.text.style.RelativeSizeSpan(0.46f),
                name.length + 1, plate.length,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            tvSurahBand.text = plate
            tvHeaderSurah.visibility = android.view.View.GONE
            boxBasmalah.visibility =
                if (Quran.hasBasmalah(this, page.firstSurah)) android.view.View.VISIBLE else android.view.View.GONE
        } else {
            boxSurahBand.visibility = android.view.View.GONE
            boxBasmalah.visibility = android.view.View.GONE
            tvHeaderSurah.visibility = android.view.View.VISIBLE
            tvHeaderSurah.text = page.surahNames.joinToString(" · ")
        }
        // the ornament pieces keep their designed proportions
        sizeBox(boxSurahBand, 0.125f, tvSurahBand, 0.048f)
        sizeBox(boxBasmalah, 0.10f, tvBasmalah, 0.05f)
        sizeBox(findViewById(R.id.boxFoot), 0.13f)

        // A printed page holds a fixed amount of text, so the default size
        // follows the ayah count and the reader's own size overrides it.
        // A readable floor, then the page scrolls: 17.5sp is the smallest we
        // will set Quran text, because unreadable type is worse than a scroll.
        val baseSp = baseSpFor(page)
        // The reader's own size overrides the page's base, over a wider range than
        // the rest of the app: eleven steps up from the default, floored at a size
        // that is still readable and topped where the page fills the screen.
        tvBody.textSize = textSizeFor(page, prefs.quranStep())
        // The page is set from the face's own marks at whatever size this is.
        TextSpacing.apply(tvBody)
        // The basmalah is drawn by its own ornament box above the page text, so
        // nothing is added to the body here.

        ayahRanges.clear()
        val tajweedOn = prefs.tajweed()
        shownTajweed = tajweedOn
        val spanned = android.text.SpannableStringBuilder()
        val narrow = androidx.core.content.ContextCompat.getDrawable(this, R.drawable.tezhip_rosette_gold)
        val wide = androidx.core.content.ContextCompat.getDrawable(this, R.drawable.tezhip_rosette_wide_gold)
        val inkColor = androidx.core.content.ContextCompat.getColor(this, R.color.page_ink)

        var surah = page.firstSurah
        var ayah = page.firstAyah
        while (true) {
            val ayahs = ayahsOf(surah)
            if (ayahs == null) {
                showError(IllegalStateException("surah " + surah + ": " + (Quran.lastError ?: "?")))
                return
            }
            if (ayah - 1 in ayahs.indices) {
                val verseStart = spanned.length
                spanned.append(ayahs[ayah - 1])
                // تلوين التجويد: قواعد مستخرجة من النص نفسه (Tajweed.kt)، والمدى
                // بيتزح بمقدار ما اتكتب قبل الآية على الصفحة.
                if (tajweedOn) {
                    for (span in Tajweed.spans(ayahs[ayah - 1])) {
                        spanned.setSpan(
                            android.text.style.ForegroundColorSpan(tajweedColor(span.rule)),
                            verseStart + span.start, verseStart + span.end,
                            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                    }
                }
                spanned.append("  ")
                val start = spanned.length
                val number = TimeFormat.arabic(ayah)
                spanned.append(number)
                val source = if (number.length >= 3) wide else narrow
                if (source != null) {
                    spanned.setSpan(
                        AyahSpan(
                            source.constantState!!.newDrawable().mutate(),
                            number, inkColor, number.length
                        ),
                        start, spanned.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
                spanned.append("  ")
                ayahRanges.add(
                    intArrayOf(
                        verseStart, verseStart + ayahs[ayah - 1].length, spanned.length, surah, ayah
                    )
                )
            }
            if (surah == page.lastSurah && ayah == page.lastAyah) break
            if (ayah < ayahs.size) {
                ayah += 1
            } else {
                surah += 1
                ayah = 1
                if (surah > page.lastSurah) break
                // A surah that begins inside the page carries its name and its
                // basmala, the way a printed page does. التوبة is the one surah
                // with no basmala.
                spanned.append("\n")
                val nameStart = spanned.length
                val name = Quran.index(this).firstOrNull { it.number == surah }?.name ?: ""
                spanned.append(name)
                spanned.setSpan(
                    android.text.style.RelativeSizeSpan(1.18f), nameStart, spanned.length,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                spanned.setSpan(
                    android.text.style.ForegroundColorSpan(inkColor), nameStart, spanned.length,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                // Centred on its own line, the way a printed page sets it, and carrying
                // the same two gold rules as the name at the top of a page.
                spanned.setSpan(
                    android.text.style.AlignmentSpan.Standard(
                        android.text.Layout.Alignment.ALIGN_CENTER
                    ),
                    nameStart, spanned.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                spanned.setSpan(
                    SurahPlateSpan(
                        androidx.core.content.ContextCompat.getColor(this, R.color.tezhip_gold),
                        4f * resources.displayMetrics.density,
                        resources.displayMetrics.density,
                        true
                    ),
                    nameStart, spanned.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                spanned.append("\n")
                if (surah != 9) {
                    val basStart = spanned.length
                    spanned.append(Basmalah.TEXT)
                    spanned.setSpan(
                        android.text.style.AlignmentSpan.Standard(
                            android.text.Layout.Alignment.ALIGN_CENTER
                        ),
                        basStart, spanned.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                    // The basmala carries the same calm plate as the name above it, so a
                    // surah that begins mid-page reads as one family with one at the top.
                    spanned.setSpan(
                        SurahPlateSpan(
                            androidx.core.content.ContextCompat.getColor(this, R.color.tezhip_gold),
                            3f * resources.displayMetrics.density,
                            resources.displayMetrics.density,
                            false,
                            androidx.core.content.ContextCompat.getDrawable(
                                this, R.drawable.tezhip_foot_rule
                            )
                        ),
                        basStart, spanned.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                    spanned.append("\n")
                }
            }
        }
        val mark = prefs.bookmark()
        if (mark != null) {
            for (r in ayahRanges) {
                if (r[3] == mark.first && r[4] == mark.second) {
                    spanned.setSpan(
                        VerseBand(
                            r[0], r[1],
                            androidx.core.content.ContextCompat.getColor(this, R.color.mark_tint),
                            tvBody
                        ),
                        r[0], r[1], android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
        }
        // The page's first line carries marks that reach above the face's own
        // ascent, and the top of the frame cut them. The room comes out of the
        // page's padding only: the line pitch and the Madinah match are not
        // touched.
        // Measured on the FIRST line alone: the whole page gives the union of every
        // line's ink, which at the larger sizes came out too small and cut the first
        // line under the head of the page.
        val firstLineEnd = spanned.indexOf('\n').let { if (it < 0) spanned.length else it }
        val room = maxOf(
            TextSpacing.roomAboveFirstLine(tvBody.paint, spanned.subSequence(0, firstLineEnd))
                .toFloat(),
            6f * resources.displayMetrics.density
        ).toInt() + (6 * resources.displayMetrics.density).toInt()
        tvBody.setPaddingRelative(
            tvBody.paddingStart, basePadTop + room, tvBody.paddingEnd, basePadBottom
        )

        tvBody.text = spanned

        // A new page starts at its top. The scroll of the page he left must not carry
        // over, or the page he turns to arrives from its bottom instead of its head.
        // It is set now and once more after the layout pass, while this page is still
        // the one shown, because the text only has its new height after it is laid out.
        val shown = page.number
        if (keepPlace) {
            // Same page, new size: the reader stays on the same words.
            restorePlace()
        } else {
            scrollPage.scrollTo(0, 0)
            scrollPage.post {
                if (all[pageIndex].number == shown) scrollPage.scrollTo(0, 0)
            }
        }
        updateZoomButtons()
    }

    /** «تم تحقيق الورد اليومي»: said once, on the page that completes the wird. */
    private fun showWirdDone() {
        val dialog = android.app.Dialog(this)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_wird_done)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.setCanceledOnTouchOutside(true)
        val status = Wird.status(this)
        val streak = dialog.findViewById<TextView>(R.id.tvDoneStreak)
        if (status.streak > 1) {
            streak.text = getString(R.string.wird_streak, TimeFormat.arabic(status.streak))
        } else {
            streak.visibility = android.view.View.GONE
        }
        dialog.findViewById<android.view.View>(R.id.btnDoneOk).setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
    }

    /** The verse under a tap in the page text, or null outside any verse. */
    private fun verseAt(x: Float, y: Float): IntArray? {
        val offset = tvBody.getOffsetForPosition(x, y)
        return ayahRanges.firstOrNull { offset >= it[0] && offset < it[2] }
    }

    /** وضع علامة / إزالة العلامة, on the verse he tapped in the page view. */
    private fun markDialog(surah: Int, ayah: Int, tapX: Float, tapY: Float) {
        MarkPopup.show(this, tvBody, tapX, tapY, verseActions(surah, ayah))
    }

    /**
     * The actions on a tapped verse, in the order he sees them. Kept apart from the
     * popup so the list can be checked on its own, without a screen or a tap.
     */
    internal fun verseActions(surah: Int, ayah: Int): List<Pair<String, () -> Unit>> {
        val current = prefs.bookmark()
        val marked = current != null && current.first == surah && current.second == ayah
        val kept = Favourites.isFavourite(this, surah, ayah)
        val actions = ArrayList<Pair<String, () -> Unit>>()

        // وضع العلامة أو إزالتها: العلامة الواحدة التي يعود إليها من الشاشة الرئيسية.
        actions.add(
            getString(if (marked) R.string.bookmark_remove else R.string.bookmark_put) to {
                if (marked) {
                    prefs.clearBookmark()
                    android.widget.Toast.makeText(
                        this, getString(R.string.bookmark_removed),
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                } else {
                    prefs.setBookmark(surah, ayah, Mushaf.pageOf(this, surah, ayah))
                    prefs.setNewestMarkPage(Mushaf.pageOf(this, surah, ayah))
                    android.widget.Toast.makeText(
                        this, getString(R.string.bookmark_set, TimeFormat.arabic(ayah)),
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
                render()
            }
        )

        // المفضلة: كما يشاء من الآيات، لا واحدة فقط.
        actions.add(
            getString(
                if (kept) R.string.favourite_remove else R.string.favourite_add
            ) to {
                val now = Favourites.toggle(this, surah, ayah)
                android.widget.Toast.makeText(
                    this,
                    getString(
                        if (now) R.string.favourite_added else R.string.favourite_removed,
                        TimeFormat.arabic(ayah)
                    ),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
                render()
            }
        )

        actions.add(
            getString(R.string.share_verse_as_image) to { ShareVerse.share(this, surah, ayah) }
        )

        // التفسير لكل آية في كل سورة: نفس شاشة التفسير، بالآية اللي ضغط عليها.
        actions.add(
            getString(R.string.study_tafsir_title) to {
                startActivity(
                    Intent(this, TafsirActivity::class.java)
                        .putExtra(TafsirActivity.EXTRA_SURAH, surah)
                        .putExtra(TafsirActivity.EXTRA_AYAH, ayah)
                )
            }
        )

        // معاني الكلمات: المعنى والغريب والتحليل الصرفي للآية نفسها.
        actions.add(
            getString(R.string.maany_menu) to {
                startActivity(
                    Intent(this, MaanyActivity::class.java)
                        .putExtra(MaanyActivity.EXTRA_SURAH, surah)
                        .putExtra(MaanyActivity.EXTRA_AYAH, ayah)
                )
            }
        )

        return actions
    }

    /**
     * Give an ornament box the aspect ratio it was drawn at, and set its text to
     * the share of the box width the ornament was designed for, so the piece and
     * its text keep their proportions on any screen.
     */
    /** ألوان التجويد: خمس قواعد، كل واحدة بلون ثابت وواضح على ورق المصحف. */
    private fun tajweedColor(rule: String): Int = when (rule) {
        Tajweed.GHUNNAH -> 0xFF6A1B9A.toInt()
        Tajweed.IKHFA -> 0xFF00695C.toInt()
        Tajweed.IDGHAM -> 0xFFAD1457.toInt()
        Tajweed.IQLAB -> 0xFF1565C0.toInt()
        Tajweed.QALQALA -> 0xFFB71C1C.toInt()
        else -> 0xFF000000.toInt()
    }

    private fun sizeBox(box: android.view.View, ratio: Float, label: TextView? = null, textRatio: Float = 0f) {
        box.post {
            val width = (box.parent as? android.view.View)?.width ?: box.width
            if (width > 0) {
                val params = box.layoutParams
                params.height = (width * ratio).toInt()
                box.layoutParams = params
                if (label != null && textRatio > 0f) {
                    label.setTextSize(
                        android.util.TypedValue.COMPLEX_UNIT_PX,
                        width * textRatio
                    )
                    // The words must sit inside the gold field, not on the rule
                    // around it: shrink until they fit the width and the height.
                    val probe = android.text.TextPaint(label.paint)
                    var size = label.textSize
                    val text = label.text.toString()
                    val maxWidth = width * 0.72f
                    val maxHeight = width * ratio * 0.62f
                    while (size > 8f) {
                        probe.textSize = size
                        val fm = probe.fontMetrics
                        if (probe.measureText(text) <= maxWidth && (fm.descent - fm.ascent) <= maxHeight) break
                        size -= 0.5f
                    }
                    label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size)
                }
            }
        }
    }

    private fun ayahCountOf(page: Mushaf.Page): Int {
        var count = 0
        var surah = page.firstSurah
        var ayah = page.firstAyah
        while (true) {
            count += 1
            if (surah == page.lastSurah && ayah == page.lastAyah) break
            val size = ayahsOf(surah)?.size ?: break
            if (ayah < size) ayah += 1 else { surah += 1; ayah = 1; if (surah > page.lastSurah) break }
        }
        return count
    }

    private fun ayahsOf(surah: Int): List<String>? {
        cache[surah]?.let { return it }
        val loaded = Quran.ayahs(this, surah) ?: return null
        cache[surah] = loaded
        return loaded
    }

    companion object {
        /** Ask the page view for a particular printed page. */
        const val EXTRA_PAGE = "page"

        /** How long a page must stay in front of him before the khatma counts it. */
        private const val READ_MILLISECONDS = 5_000L
    }
}
