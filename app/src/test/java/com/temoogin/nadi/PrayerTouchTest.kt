package com.temoogin.nadi

import android.app.Activity
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.ScrollView
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/**
 * صفحة الصلاة: a real swipe dispatched through the whole screen - not a call into one
 * view - starting at the top of the page, in its middle, and on the bottom strip.
 *
 * The three places are the three ways a finger can land on this screen: on the title
 * and the times, on the cards under them, and on the strip that overlays the last
 * 56dp. The page has to move from all three, on the first swipe.
 *
 * Measured at 360x726dp, the app area of his 720x1600 phone under the bars.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h726dp-xhdpi")
class PrayerTouchTest {

    private class Screen(val activity: Activity, val scroll: ScrollView)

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
        return Screen(a, firstScroll(root))
    }

    /** The page's own scrolling container, found by walking the tree, not by id. */
    private fun firstScroll(v: View): ScrollView {
        if (v is ScrollView) return v
        if (v is android.view.ViewGroup) {
            for (i in 0 until v.childCount) {
                val found = runCatching { firstScroll(v.getChildAt(i)) }.getOrNull()
                if (found != null) return found
            }
        }
        throw IllegalStateException("no ScrollView on the page")
    }

    /** One swipe, sent through the screen the way the system sends it. */
    private fun swipe(s: Screen, fromDp: Float, toDp: Float, steps: Int = 12): Int {
        val d = s.activity.resources.displayMetrics.density
        val x = 180f * d
        val from = fromDp * d
        val to = toDp * d
        val decor = s.activity.window.decorView
        val t = SystemClock.uptimeMillis()
        decor.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, from, 0))
        for (i in 1..steps) {
            val y = from + (to - from) * i / steps
            decor.dispatchTouchEvent(MotionEvent.obtain(t, t + i * 16L, MotionEvent.ACTION_MOVE, x, y, 0))
        }
        decor.dispatchTouchEvent(MotionEvent.obtain(t, t + steps * 16L + 16L, MotionEvent.ACTION_UP, x, to, 0))
        ShadowLooper.idleMainLooper()
        return s.scroll.scrollY
    }

    private fun travelDp(s: Screen): Int {
        val viewport = s.scroll.height - s.scroll.paddingTop - s.scroll.paddingBottom
        val range = s.scroll.getChildAt(0).height - viewport
        return (range / s.activity.resources.displayMetrics.density).toInt()
    }

    /** A swipe that starts on the title and the times. */
    @Test
    fun aSwipeFromTheTopMovesThePage() {
        val s = open()
        val moved = swipe(s, 150f, 60f)
        println("CASE top: scrollY=$moved travel=${travelDp(s)}dp"); assertTrue("the page moved from a swipe at the top: scrollY=$moved, travel=${travelDp(s)}dp", moved > 0)
    }

    /** A swipe that starts in the middle of the cards. */
    @Test
    fun aSwipeFromTheMiddleMovesThePage() {
        val s = open()
        val moved = swipe(s, 400f, 250f)
        println("CASE middle: scrollY=$moved travel=${travelDp(s)}dp"); assertTrue("the page moved from a swipe in the middle: scrollY=$moved, travel=${travelDp(s)}dp", moved > 0)
    }

    /** A swipe that starts on the bottom strip, which overlays the page. */
    @Test
    fun aSwipeFromTheBottomStripMovesThePage() {
        val s = open()
        val moved = swipe(s, 700f, 550f)
        println("CASE strip: scrollY=$moved travel=${travelDp(s)}dp"); assertTrue("the page moved from a swipe on the strip: scrollY=$moved, travel=${travelDp(s)}dp", moved > 0)
    }

    /** And back down again, from wherever the page ended up. */
    @Test
    fun aSwipeBackDownMovesThePage() {
        val s = open()
        swipe(s, 400f, 250f)
        val atEnd = s.scroll.scrollY
        val back = swipe(s, 250f, 400f)
        println("CASE back-down: was=$atEnd now=$back"); assertTrue("the page came back down: was $atEnd, now $back", back < atEnd)
    }

    /** The travel has to be enough to read the page, not a few dp. */
    @Test
    fun thePageHasRealTravel() {
        val s = open()
        println("CASE travel: ${travelDp(s)}dp"); assertTrue("travel is ${travelDp(s)}dp", travelDp(s) >= 40)
    }
}
