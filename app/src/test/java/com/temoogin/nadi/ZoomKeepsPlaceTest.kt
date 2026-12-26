package com.temoogin.nadi

import android.app.Activity
import android.content.Intent
import android.os.Looper
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Zooming in and out keeps the reader where he is, on the mushaf and on the adhkar.
 *
 * The shipped 0.28.66 lost the place both ways: the mushaf rebuilt itself from the intent
 * that opened it (so a page he had turned to came back as the page he first arrived on)
 * and reset the scroll; the adhkar rebuilt every card and the list snapped back to its
 * first card.
 *
 * The place on the mushaf is held by [ReadingAnchor], and that is what the layout tests
 * below exercise: a real StaticLayout at two type sizes, which is the same code the screen
 * runs. The screen tests cover the page and the scroll, and the adhkar test covers the
 * whole view path.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h640dp-xxhdpi")
class ZoomKeepsPlaceTest {

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun lay(activity: Activity) {
        val root = activity.findViewById<View>(android.R.id.content)
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (640 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        idle()
    }

    private fun mushaf(page: Int, step: Int = 0): MushafActivity {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranStep(step)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val intent = Intent(app, MushafActivity::class.java)
            .putExtra(MushafActivity.EXTRA_PAGE, page)
        val activity = Robolectric.buildActivity(MushafActivity::class.java, intent).setup().get()
        lay(activity)
        return activity
    }

    private fun turn(activity: MushafActivity, times: Int) {
        repeat(times) {
            activity.findViewById<View>(R.id.btnNextPage).performClick()
            idle()
            lay(activity)
        }
    }

    private fun zoomIn(activity: MushafActivity) {
        activity.findViewById<TextView>(R.id.btnFontUp).performClick()
        idle()
        lay(activity)
    }

    private fun zoomOut(activity: MushafActivity) {
        activity.findViewById<TextView>(R.id.btnFontDown).performClick()
        idle()
        lay(activity)
    }

    private fun scroll(activity: MushafActivity): ScrollView =
        activity.findViewById(R.id.scrollPage)

    // ------------------------------------------------------------- the anchor

    private val passage = (
        "وَلَا نَوْمٌ لَّهُۥ مَا فِى ٱلسَّمَٰوَٰتِ وَمَا فِى ٱلْأَرْضِ مَن ذَا ٱلَّذِى يَشْفَعُ " +
            "عِندَهُۥٓ إِلَّا بِإِذْنِهِۦ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ " +
            "وَلَا يُحِيطُونَ بِشَىْءٍ مِّنْ عِلْمِهِۦٓ إِلَّا بِمَا شَآءَ وَسِعَ كُرْسِيُّهُ "
        ).repeat(4)

    private fun layoutAt(sp: Float, widthPx: Int): Layout {
        val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG)
        paint.textSize = sp * RuntimeEnvironment.getApplication().resources.displayMetrics.scaledDensity
        return StaticLayout.Builder.obtain(passage, 0, passage.length, paint, widthPx)
            .setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE)
            .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
            .build()
    }

    /** The line the reader would be reading at [y], as its first characters. */
    private fun lineAt(layout: Layout, y: Int): String {
        val line = layout.getLineForVertical(y.coerceIn(0, (layout.height - 1).coerceAtLeast(0)))
        val start = layout.getLineStart(line)
        val end = layout.getLineEnd(line)
        return passage.substring(start, minOf(end, passage.length)).trim()
    }

    @Test
    fun anchor_keeps_the_same_line_when_the_text_grows() {
        val small = layoutAt(18f, 1200)
        val large = layoutAt(26f, 1200)
        val y = small.height / 2
        val place = ReadingAnchor.capture(small, y)
        val restored = ReadingAnchor.restore(large, place)

        assertEquals("the same line must be at the top", lineAt(small, y), lineAt(large, restored))
        assertTrue("the restored scroll must be inside the page", restored in 0..large.height)
    }

    @Test
    fun anchor_keeps_the_same_line_when_the_text_shrinks() {
        val large = layoutAt(26f, 1200)
        val small = layoutAt(18f, 1200)
        val y = large.height / 2
        val place = ReadingAnchor.capture(large, y)
        val restored = ReadingAnchor.restore(small, place)

        assertEquals(lineAt(large, y), lineAt(small, restored))
    }

    @Test
    fun anchor_at_the_same_size_restores_the_same_scroll() {
        val layout = layoutAt(20f, 1200)
        val y = layout.height / 2
        val place = ReadingAnchor.capture(layout, y)
        val restored = ReadingAnchor.restore(layout, place)
        assertEquals("nothing changed, so nothing moves", y, restored)
    }

    // ------------------------------------------------------------- the screen

    @Test
    fun page_fifty_turn_three_zoom_in_twice_keeps_page() {
        val a = mushaf(50)
        turn(a, 3)
        assertEquals(53, a.pageOnScreen())

        zoomIn(a)
        zoomIn(a)

        assertEquals("page 53 must still be the page on screen", 53, a.pageOnScreen())
    }

    @Test
    fun page_fifty_turn_three_zoom_out_three_keeps_page() {
        val a = mushaf(50, step = 4)
        turn(a, 3)
        assertEquals(53, a.pageOnScreen())

        zoomOut(a)
        zoomOut(a)
        zoomOut(a)

        assertEquals(53, a.pageOnScreen())
    }

    @Test
    fun at_the_ceiling_and_the_floor_the_size_stops_and_the_page_stays() {
        val density = RuntimeEnvironment.getApplication().resources.displayMetrics.scaledDensity

        val high = mushaf(53, step = 40)
        assertEquals("the size is capped at 44sp", 44f * density, high.bodyTextSize(), 0.5f)
        zoomIn(high)
        zoomIn(high)
        assertEquals(44f * density, high.bodyTextSize(), 0.5f)
        assertEquals(53, high.pageOnScreen())

        val low = mushaf(53, step = -40)
        assertEquals("the size is floored at 12sp", 12f * density, low.bodyTextSize(), 0.5f)
        zoomOut(low)
        zoomOut(low)
        assertEquals(12f * density, low.bodyTextSize(), 0.5f)
        assertEquals(53, low.pageOnScreen())
    }

    @Test
    fun after_a_zoom_turning_a_page_starts_at_the_top() {
        val a = mushaf(53)
        zoomIn(a)
        a.findViewById<View>(R.id.btnNextPage).performClick()
        idle()
        lay(a)

        assertEquals(54, a.pageOnScreen())
        assertEquals("a page he turns to must start at its head", 0, scroll(a).scrollY)
    }

    // ---------------------------------------------------------------- adhkar

    private fun adhkar(): AdhkarActivity {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setFontStep(0)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val intent = Intent(app, AdhkarActivity::class.java)
            .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING)
        val activity = Robolectric.buildActivity(AdhkarActivity::class.java, intent).setup().get()
        lay(activity)
        return activity
    }

    private fun adhkarScroller(a: AdhkarActivity): ScrollView =
        (a.findViewById<LinearLayout>(R.id.listAdhkar).parent as ScrollView)

    private fun adhkarCards(a: AdhkarActivity): LinearLayout = a.findViewById(R.id.listAdhkar)

    /** The card at the top of the list, and how far into it the list is scrolled. */
    private fun adhkarPlace(a: AdhkarActivity): Pair<Int, Int> {
        val sv = adhkarScroller(a)
        val list = adhkarCards(a)
        var index = 0
        while (index < list.childCount - 1 && list.getChildAt(index).bottom <= sv.scrollY) index++
        return index to (sv.scrollY - list.getChildAt(index).top)
    }

    @Test
    fun adhkar_zoom_keeps_the_card_and_the_counts() {
        val a = adhkar()
        val prefs = Prefs(a)
        // Counts on a few cards, so a rebuild that lost them would show.
        prefs.setCount(Adhkar.KIND_MORNING, 1, 2)
        prefs.setCount(Adhkar.KIND_MORNING, 3, 1)

        val sv = adhkarScroller(a)
        val list = adhkarCards(a)
        assertTrue("the morning set needs a scrollable list", list.childCount > 7)
        val target = list.getChildAt(7)
        sv.scrollTo(0, target.top + 40)
        idle()
        val (indexBefore, intoBefore) = adhkarPlace(a)
        assertEquals("the seventh card is the one at the top", 7, indexBefore)

        a.findViewById<TextView>(R.id.btnFontUp).performClick()
        idle()
        lay(a)

        val (indexAfter, intoAfter) = adhkarPlace(a)
        assertEquals("same card under the eye", indexBefore, indexAfter)
        assertEquals("same place inside that card", intoBefore, intoAfter)
        assertEquals(2, prefs.count(Adhkar.KIND_MORNING, 1))
        assertEquals(1, prefs.count(Adhkar.KIND_MORNING, 3))

        // And back down again.
        a.findViewById<TextView>(R.id.btnFontDown).performClick()
        idle()
        lay(a)
        val (indexDown, intoDown) = adhkarPlace(a)
        assertEquals(indexAfter, indexDown)
        assertEquals(intoAfter, intoDown)
        assertEquals(2, prefs.count(Adhkar.KIND_MORNING, 1))
        assertEquals(1, prefs.count(Adhkar.KIND_MORNING, 3))
    }
}
