package com.temoogin.nadi

import android.content.Intent
import android.os.Looper
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Where the mushaf opens, and what counts as his reading place.
 *
 * Opening a page he asked to look at (the index, a surah, الكهف) is a visit. The screen
 * used to write that page as his place on every draw, so a glance at the index moved his
 * reading there and the next open followed it. These tests hold the place to his own
 * reading only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h640dp-xxhdpi")
class MushafReadingPlaceTest {

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun lay(activity: android.app.Activity) {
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

    private fun open(page: Int?, step: Int = 0): MushafActivity {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranStep(step)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val intent = Intent(app, MushafActivity::class.java)
        if (page != null) intent.putExtra(MushafActivity.EXTRA_PAGE, page)
        val activity = Robolectric.buildActivity(MushafActivity::class.java, intent).setup().get()
        lay(activity)
        return activity
    }

    @Test
    fun opening_on_a_page_to_look_at_does_not_move_his_place() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setLastPage(40)

        val a = open(2)

        assertEquals("the page he asked for is on screen", 2, a.pageOnScreen())
        assertEquals("his place must not move", 40, Prefs(app).lastPage())
    }

    @Test
    fun opening_without_a_page_returns_to_his_place() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setLastPage(40)

        val a = open(null)

        assertEquals("the mushaf opens where he stopped", 40, a.pageOnScreen())
        assertEquals(40, Prefs(app).lastPage())
    }

    @Test
    fun turning_a_page_after_a_visit_makes_it_his_place() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setLastPage(40)

        val a = open(2)
        a.findViewById<View>(R.id.btnNextPage).performClick()
        idle()
        lay(a)

        assertEquals(3, a.pageOnScreen())
        assertEquals("turning from a visit is reading", 3, Prefs(app).lastPage())
    }

    @Test
    fun zooming_during_a_visit_does_not_move_his_place() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setLastPage(40)

        val a = open(2)
        a.findViewById<TextView>(R.id.btnFontUp).performClick()
        idle()
        lay(a)

        assertEquals(2, a.pageOnScreen())
        assertEquals("a zoom is not a move of his place", 40, Prefs(app).lastPage())
    }

    @Test
    fun the_zoom_buttons_stop_at_the_ends_of_the_range() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setLastPage(2)
        val a = open(null)
        val up = a.findViewById<TextView>(R.id.btnFontUp)
        val down = a.findViewById<TextView>(R.id.btnFontDown)

        // Zoom up until it stops on its own.
        var guard = 0
        while (up.isEnabled && guard++ < 40) {
            up.performClick()
            idle()
            lay(a)
        }
        assertFalse("at the top of the range the plus is done", up.isEnabled)
        assertEquals("and it says so", 0.35f, up.alpha, 0.01f)
        assertTrue("the minus still works", down.isEnabled)

        // And down until it stops.
        guard = 0
        while (down.isEnabled && guard++ < 40) {
            down.performClick()
            idle()
            lay(a)
        }
        assertFalse("at the bottom of the range the minus is done", down.isEnabled)
        assertTrue("the plus works again", up.isEnabled)
    }
}
