package com.temoogin.nadi

import android.app.Activity
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/**
 * صفحة الصلاة: the page moves when a finger drags anywhere on the screen, the strip at
 * the bottom is not a dead zone, and the last card can be brought clear of the strip.
 *
 * Measured at the phone metrics the report came from: 360x726dp, the app area of a
 * 720x1600 phone under the status and navigation bars.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h726dp-xhdpi")
class PrayerScrollTest {

    private class Screen(val activity: Activity, val scroll: ScrollView, val bar: View, val holder: BarDragThrough)

    private fun open(): Screen {
        val a = Robolectric.buildActivity(PrayerActivity::class.java).setup().get()
        ShadowLooper.idleMainLooper()
        val root = a.window.decorView
        val d = a.resources.displayMetrics.density
        val w = (360 * d).toInt()
        val h = (726 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        ShadowLooper.idleMainLooper()
        val scroll = a.findViewById<ScrollView>(R.id.prayerScroll)
        val bar = a.findViewById<View>(R.id.bottomNav)
        val holder = bar.parent as BarDragThrough
        return Screen(a, scroll, bar, holder)
    }

    private fun event(action: Int, y: Float, t: Long): MotionEvent =
        MotionEvent.obtain(t, t, action, 100f, y, 0).apply {
            setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN)
        }

    /** A drag that starts on the strip must move the page, not vanish. */
    @Test
    fun aDragOnTheStripMovesThePage() {
        val s = open()
        val t = SystemClock.uptimeMillis()
        val down = event(MotionEvent.ACTION_DOWN, 120f, t)
        assertFalse("a finger that has not moved yet is still a tap", s.holder.onInterceptTouchEvent(down))
        var taken = false
        var last = 120f
        for (i in 1..8) {
            last = 120f - i * 25f
            if (s.holder.onInterceptTouchEvent(event(MotionEvent.ACTION_MOVE, last, t + i * 16L))) taken = true
        }
        assertTrue("the strip handed the drag to the page", taken)
        assertTrue("the page moved with the drag, scrollY=${s.scroll.scrollY}", s.scroll.scrollY > 0)
    }

    /** The five tabs are still tapped, not swallowed. */
    @Test
    fun aTapOnTheStripIsStillATap() {
        val s = open()
        val t = SystemClock.uptimeMillis()
        assertFalse(s.holder.onInterceptTouchEvent(event(MotionEvent.ACTION_DOWN, 60f, t)))
        assertFalse(s.holder.onInterceptTouchEvent(event(MotionEvent.ACTION_MOVE, 62f, t + 16L)))
        assertFalse(s.holder.onInterceptTouchEvent(event(MotionEvent.ACTION_UP, 62f, t + 32L)))
        assertEquals(0, s.scroll.scrollY)
    }

    /** The page always has travel, and its last card can be lifted clear of the strip. */
    @Test
    fun thePageHasTravelAndTheLastCardClearsTheStrip() {
        val s = open()
        val content = s.scroll.getChildAt(0)
        val viewport = s.scroll.height - s.scroll.paddingTop - s.scroll.paddingBottom
        val range = content.height - viewport
        assertTrue("the page can move: range=${range}px", range > 0)
        s.scroll.scrollTo(0, range)
        ShadowLooper.idleMainLooper()
        // Where the bottom of the content sits on screen once the page is scrolled to its end.
        val contentBottomOnScreen = s.scroll.top + s.scroll.height - s.scroll.paddingBottom
        val stripTopOnScreen = s.holder.top
        assertTrue(
            "the last card ends above the strip: contentBottom=$contentBottomOnScreen stripTop=$stripTopOnScreen",
            contentBottomOnScreen <= stripTopOnScreen
        )
    }

    /** Leaving the page and coming back keeps the place he left it at. */
    @Test
    fun comingBackKeepsThePlaceOnThePage() {
        val controller = Robolectric.buildActivity(PrayerActivity::class.java).setup()
        val a = controller.get()
        ShadowLooper.idleMainLooper()
        val root = a.window.decorView
        val d = a.resources.displayMetrics.density
        val w = (360 * d).toInt()
        val h = (726 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        ShadowLooper.idleMainLooper()
        val scroll = a.findViewById<ScrollView>(R.id.prayerScroll)
        val range = scroll.getChildAt(0).height - (scroll.height - scroll.paddingTop - scroll.paddingBottom)
        assertTrue(range > 0)
        scroll.scrollTo(0, range)
        ShadowLooper.idleMainLooper()
        val before = scroll.scrollY
        controller.pause()
        controller.resume()
        ShadowLooper.idleMainLooper()
        assertEquals("the page came back where it was left", before, scroll.scrollY)
    }
}
