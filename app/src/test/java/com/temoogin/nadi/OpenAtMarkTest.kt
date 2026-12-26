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
    fun a_verse_bookmark_is_a_mark_too() {
        clean()
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).togglePageMark(2)
        // «وضع علامة» on a verse of سورة البقرة: a later mark, so it is the newest.
        val page = Mushaf.pageOf(app, 2, 6)
        Prefs(app).setBookmark(2, 6)
        Prefs(app).setNewestMarkPage(page)
        assertEquals(page, open(null).pageOnScreen())
    }
}
