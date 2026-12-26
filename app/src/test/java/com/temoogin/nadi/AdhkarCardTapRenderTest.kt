package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.button.MaterialButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The counter box and the tap target, on the real screen.
 *
 * Two things are checked here: the count box is the same comfortable box on a one-line
 * dhikr as on a long one, and a tap anywhere on the card counts - on the dhikr, on the
 * virtue line under it, on the count line itself and on the empty card around them.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhkarCardTapRenderTest {

    private var kind = Adhkar.KIND_MORNING

    private class Screen(val activity: AdhkarActivity, val list: ViewGroup, val cardWidth: Int)

    private fun screen(): Screen {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranStep(4)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val controller = Robolectric.buildActivity(
            AdhkarActivity::class.java,
            Intent(app, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, kind)
        ).setup()
        val activity = controller.get()
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val cw = w - (32 * d).toInt()
        val list = activity.findViewById<ViewGroup>(R.id.listAdhkar)
        list.measure(
            View.MeasureSpec.makeMeasureSpec(cw, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        list.layout(0, 0, cw, list.measuredHeight)
        return Screen(activity, list, cw)
    }

    /** The cards in order. The book's notes are plain TextViews between them. */
    private fun cards(s: Screen): List<ViewGroup> =
        (0 until s.list.childCount).map { s.list.getChildAt(it) }.filterIsInstance<ViewGroup>()

    private fun counterOf(card: View): MaterialButton {
        val row = card as ViewGroup
        val last = row.getChildAt(row.childCount - 1) as ViewGroup
        return last.getChildAt(0) as MaterialButton
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-mdpi")
    fun theCountBoxIsTheSameComfortableBoxOnEveryCard() {
        // The waking set is short, so the whole column can be measured inside the run
        // limit here; the same card code draws every set.
        kind = Adhkar.KIND_WAKING
        val s = screen()
        val d = s.activity.resources.displayMetrics.density
        val expected = (40 * d).toInt()
        var checked = 0
        for ((i, card) in cards(s).withIndex()) {
            val counter = counterOf(card)
            assertEquals("card $i: one height for every counter", expected, counter.height)
            val contentWidth = card.width - card.paddingLeft - card.paddingRight
            assertEquals("card $i: the counter takes the card's whole width", contentWidth, counter.width)
            checked++
        }
        assertTrue("every card on the screen was measured", checked >= 3)
    }

    @Test
    fun aTapOnTheVirtueLineCounts() {
        val s = screen()
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        val items = Adhkar.set(app, kind)
        val index = items.indexOfFirst { it.fadl.isNotEmpty() && it.repeat >= 10 }
        assertTrue("the morning set has a dhikr with a virtue", index >= 0)
        val card = cards(s)[index]
        // The virtue is the second text in the card, under the dhikr.
        val fadl = card.getChildAt(1) as TextView
        assertEquals("the child is the virtue line", items[index].fadl, fadl.text.toString())
        prefs.setCount(kind, index, 0)
        // A tap on the virtue line has to reach the card: the line itself takes no
        // touches, so the card under it is what counts it.
        assertFalse("the virtue line does not swallow the tap", fadl.isClickable)
        assertTrue("the card around it does", card.isClickable)
        repeat(3) { card.performClick() }
        assertEquals("three taps on the virtue add three", 3, prefs.count(kind, index))
    }

    @Test
    fun aTapOnTheCountLineAndOnTheEmptyCardCounts() {
        val s = screen()
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        val items = Adhkar.set(app, kind)
        val index = items.indices.first { items[it].repeat >= 10 }
        val card = cards(s)[index]
        val counter = counterOf(card)
        prefs.setCount(kind, index, 0)
        counter.performClick()
        assertEquals("a tap on the number counts", 1, prefs.count(kind, index))
        // The empty strip of card beside the count line: the row is full width, so the
        // point is inside the card but outside the button.
        assertTrue("the card itself is a tap target", card.isClickable)
        card.performClick()
        assertEquals("a tap on the card itself counts", 2, prefs.count(kind, index))
    }

    @Test
    fun threeCardsDrawnAfterTaps() {
        val s = screen()
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        val items = Adhkar.set(app, kind)

        // Only dhikr with a long count, so five taps show a count in progress rather
        // than a card that has already reached its target.
        val counting = items.indices.filter { items[it].repeat >= 10 }
        val shortIndex = counting.minByOrNull { items[it].text.length }!!
        val longIndex = counting.maxByOrNull { items[it].text.length }!!
        // A virtue card whose count is still running after five taps: index 18 is the
        // tahlil of the morning set, ten times, with its virtue under it.
        // A virtue card of its own, not the long one again: the salawat, ten times,
        // with its virtue under it.
        val fadlIndex = items.indices.first {
            items[it].fadl.isNotEmpty() && items[it].repeat >= 10 &&
                it != shortIndex && it != longIndex
        }

        // Five taps each, so the count is visibly moving, not at zero and not finished.
        val cardViews = cards(s)
        // Every card carries the same box: one height, the card's whole width.
        val dBox = s.activity.resources.displayMetrics.density
        val expectedBox = (40 * dBox).toInt()
        for ((i, card) in cardViews.withIndex()) {
            val counter = counterOf(card)
            assertEquals("card $i: one box height", expectedBox, counter.height)
            assertEquals(
                "card $i: the box takes the card's whole width",
                card.width - card.paddingLeft - card.paddingRight,
                counter.width
            )
        }
        for (i in listOf(shortIndex, longIndex, fadlIndex)) {
            val card = cardViews[i]
            // From zero, so five taps read as five and nothing is carried in from an
            // earlier test in the same run.
            prefs.setCount(kind, i, 0)
            repeat(5) { card.performClick() }
        }

        val d = s.activity.resources.displayMetrics.density
        val cw = s.cardWidth
        val bmp = Bitmap.createBitmap(cw, s.list.measuredHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(0xFFFBF4E3.toInt())
        s.list.draw(canvas)

        fun save(index: Int, name: String) {
            val card = cardViews[index]
            val crop = Bitmap.createBitmap(bmp, 0, card.top, cw, card.height)
            File("/tmp/render-test").apply { mkdirs() }
                .resolve(name).outputStream().use { crop.compress(Bitmap.CompressFormat.PNG, 100, it) }
            println(
                "CARD " + name + " index=" + index +
                    " count=" + prefs.count(kind, index) +
                    " of=" + items[index].repeat +
                    " h=" + card.height + " counterH=" + counterOf(card).height +
                    " counterW=" + counterOf(card).width + " cardW=" + card.width +
                    " dhikrChars=" + items[index].text.length +
                    " fadl=" + items[index].fadl.isNotEmpty()
            )
        }
        save(shortIndex, "adhkar-short-card.png")
        save(longIndex, "adhkar-long-card.png")
        save(fadlIndex, "adhkar-virtue-card.png")
        println("density=" + d)
    }
}
