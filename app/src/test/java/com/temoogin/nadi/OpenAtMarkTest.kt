package com.temoogin.nadi

import android.app.Activity
import android.content.Intent
import android.os.Looper
import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Opening the mushaf goes to the mark he made last; with no mark it goes to the place
 * he stopped reading, which is still being written all along.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class OpenAtMarkTest {

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun openController(page: Int?): org.robolectric.android.controller.ActivityController<MushafActivity> {
        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(app, MushafActivity::class.java)
        if (page != null) intent.putExtra(MushafActivity.EXTRA_PAGE, page)
        val c = Robolectric.buildActivity(MushafActivity::class.java, intent).setup()
        idle()
        val a = c.get()
        val w = a.resources.displayMetrics.widthPixels
        val h = a.resources.displayMetrics.heightPixels
        a.findViewById<View>(android.R.id.content).measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        a.findViewById<View>(android.R.id.content).layout(0, 0, w, h)
        idle()
        return c
    }

    private fun open(page: Int?): MushafActivity {
        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(app, MushafActivity::class.java)
        if (page != null) intent.putExtra(MushafActivity.EXTRA_PAGE, page)
        val a = Robolectric.buildActivity(MushafActivity::class.java, intent).setup().get()
        idle()
        val w = a.resources.displayMetrics.widthPixels
        val h = a.resources.displayMetrics.heightPixels
        a.findViewById<View>(android.R.id.content).measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        a.findViewById<View>(android.R.id.content).layout(0, 0, w, h)
        idle()
        return a
    }

    private fun clean() {
        val app = RuntimeEnvironment.getApplication()
        val p = Prefs(app)
        p.pageMarks().forEach { p.togglePageMark(it) }
        p.clearBookmark()
        p.setLastPage(1)
    }

    @Test
    fun a_mark_is_where_the_mushaf_opens() {
        clean()
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setLastPage(1)
        Prefs(app).togglePageMark(9)
        assertEquals(9, open(null).pageOnScreen())
    }

    @Test
    fun with_no_mark_it_opens_on_the_place_he_stopped() {
        clean()
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setLastPage(4)
        assertEquals(4, open(null).pageOnScreen())
    }

    @Test
    fun removing_the_mark_falls_back_to_the_place_he_stopped() {
        clean()
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setLastPage(4)
        Prefs(app).togglePageMark(9)
        assertEquals(9, open(null).pageOnScreen())
        Prefs(app).togglePageMark(9)   // the mark is removed
        // With no mark left, the place he stopped at is what the next open uses.
        Prefs(app).setLastPage(4)
        assertEquals(4, open(null).pageOnScreen())
    }

    @Test
    fun the_newest_mark_wins() {
        clean()
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).togglePageMark(2)
        Prefs(app).togglePageMark(9)
        assertEquals(9, open(null).pageOnScreen())
        Prefs(app).togglePageMark(2)   // off
        Prefs(app).togglePageMark(2)   // and on again, so it is the newest now
        assertEquals(2, open(null).pageOnScreen())
    }

    @Test
    fun coming_back_from_the_background_lands_on_the_mark() {
        clean()
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setLastPage(3)
        Prefs(app).togglePageMark(2)
        val c = openController(null)
        val a = c.get()
        assertEquals("a cold open lands on the mark", 2, a.pageOnScreen())
        // He reads on: the page moves away from the mark.
        val next = a.findViewById<View>(R.id.btnNextPage)
        next.performClick()
        idle()
        assertEquals(3, a.pageOnScreen())
        // Home, then back to the app: the activity is the same one, resumed.
        c.pause().resume()
        idle()
        assertEquals("coming back lands on the mark again", 2, a.pageOnScreen())
    }

    @Test
    fun a_mark_made_before_this_version_still_opens() {
        clean()
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setLastPage(3)
        // What an older build left on disk: the mark itself, and no newest-mark pointer.
        app.getSharedPreferences("nadi", android.content.Context.MODE_PRIVATE)
            .edit().putString("page_marks", "2").remove("mark_newest_page").commit()
        assertEquals("the mark he made is where it opens, pointer or no pointer",
            2, open(null).pageOnScreen())
    }

    @Test
    fun a_mark_outside_the_range_is_clamped_not_ignored() {
        clean()
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setLastPage(3)
        app.getSharedPreferences("nadi", android.content.Context.MODE_PRIVATE)
            .edit().putString("page_marks", "9999").putInt("mark_newest_page", 9999).commit()
        val last = Mushaf.pages(app).last().number
        assertEquals(last, open(null).pageOnScreen())
    }

    @Test
    fun a_verse_bookmark_is_a_mark_too() {
        clean()
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).togglePageMark(2)
        // «وضع علامة» on a verse of سورة البقرة: a later mark, so it is the newest.
        val page = Mushaf.pageOf(app, 2, 6)
        Prefs(app).setBookmark(2, 6, page)
        Prefs(app).setNewestMarkPage(page)
        assertEquals(page, open(null).pageOnScreen())
    }
}
