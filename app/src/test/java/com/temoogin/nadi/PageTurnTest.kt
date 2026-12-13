package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Turning the page by finger. In an Arabic book the leaf turns from left to
 * right, so moving the page to the RIGHT shows the NEXT page.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PageTurnTest {

    private fun open(page: Int): MushafActivity {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val intent = Intent(app, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, page)
        val activity = Robolectric.buildActivity(MushafActivity::class.java, intent).setup().get()
        val root = activity.findViewById<View>(android.R.id.content)
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        return activity
    }

    private fun pageShown(activity: MushafActivity): String =
        activity.findViewById<android.widget.TextView>(R.id.tvHeaderPage).text.toString()

    private fun drag(activity: MushafActivity, fromX: Float, toX: Float) {
        val y = activity.findViewById<View>(R.id.boxPage).height / 2f
        val t = SystemClock.uptimeMillis()
        activity.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, fromX, y, 0))
        for (i in 1..6) {
            val x = fromX + (toX - fromX) * i / 6f
            activity.dispatchTouchEvent(MotionEvent.obtain(t, t + i * 16L, MotionEvent.ACTION_MOVE, x, y, 0))
        }
        activity.dispatchTouchEvent(MotionEvent.obtain(t, t + 120L, MotionEvent.ACTION_UP, toX, y, 0))
        shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    @Test
    fun draggingRightShowsTheNextPage() {
        val activity = open(300)
        val before = pageShown(activity)
        drag(activity, fromX = 120f, toX = 620f)
        val after = pageShown(activity)
        assertTrue("page did not advance: $before -> $after", before != after)
        assertTrue("expected page ٣٠١, got $after", after.contains("٣٠١"))
        activity.finish()
    }

    @Test
    fun draggingLeftShowsThePreviousPage() {
        val activity = open(300)
        drag(activity, fromX = 620f, toX = 120f)
        val after = pageShown(activity)
        assertTrue("expected page ٢٩٩, got $after", after.contains("٢٩٩"))
        activity.finish()
    }

    @Test
    fun aShortDragComesBack() {
        val activity = open(300)
        val before = pageShown(activity)
        drag(activity, fromX = 300f, toX = 360f)
        assertEquals("a short drag must settle back on the same page", before, pageShown(activity))
        activity.finish()
    }

    @Test
    fun theEndsDoNotRunOff() {
        val first = open(1)
        drag(first, fromX = 620f, toX = 120f)   // previous at the first page
        assertTrue("first page moved to ${pageShown(first)}", pageShown(first).contains("١"))
        first.finish()
        val last = open(604)
        drag(last, fromX = 120f, toX = 620f)    // next at the last page
        assertTrue("last page moved to ${pageShown(last)}", pageShown(last).contains("٦٠٤"))
        last.finish()
    }

    /** Laying the page out again after its text changed, the way the screen does. */
    private fun relayout(activity: MushafActivity) {
        val root = activity.findViewById<View>(android.R.id.content)
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    /**
     * A page he turns to starts at its head, never at its foot. He reported the new
     * page arriving from below: the scroll of the page he left was carried over.
     */
    @Test
    fun aNewPageStartsAtItsTop() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setQuranStep(10)          // big enough that the page really scrolls
        val activity = open(300)
        relayout(activity)
        val scroll = activity.findViewById<android.widget.ScrollView>(R.id.scrollPage)
        scroll.scrollTo(0, 400)
        assertTrue("the page does not scroll, so the check would prove nothing", scroll.scrollY > 0)

        drag(activity, fromX = 120f, toX = 620f)   // to the next page
        relayout(activity)
        assertEquals("the next page did not start at its top", 0, scroll.scrollY)

        scroll.scrollTo(0, 400)
        assertTrue("the page does not scroll", scroll.scrollY > 0)
        drag(activity, fromX = 620f, toX = 120f)   // back to the previous page
        relayout(activity)
        assertEquals("the previous page did not start at its top", 0, scroll.scrollY)
        activity.finish()

        // and it still holds after the reader has been left and opened again
        Prefs(app).setLastPage(300)
        val again = open(0)
        relayout(again)
        val scrollAgain = again.findViewById<android.widget.ScrollView>(R.id.scrollPage)
        assertEquals("a reopened page did not start at its top", 0, scrollAgain.scrollY)
        again.finish()
    }

    @Test
    fun thePageFollowsTheFinger() {
        val activity = open(300)
        val box = activity.findViewById<View>(R.id.boxPage)
        // a frame mid-drag, with the page moved a third of the way to the right
        box.translationX = box.width / 3f
        val root = activity.findViewById<View>(android.R.id.content)
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        File("/tmp/render-test").resolve("page-dragging.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT page-dragging")
        assertNotNull(bmp)
        activity.finish()
    }
}
