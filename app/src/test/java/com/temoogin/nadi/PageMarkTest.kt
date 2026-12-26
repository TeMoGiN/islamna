package com.temoogin.nadi

import android.app.Activity
import android.content.Intent
import android.os.Looper
import android.view.View
import android.widget.TextView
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
 * A page mark has to be makeable, saved, counted and still there after the app is
 * closed: the list said «اضغط «علامة» على الصفحة» and there was no such button, so the
 * count could only ever be zero.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class PageMarkTest {

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun open(page: Int): MushafActivity {
        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(app, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, page)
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

    @Test
    fun the_page_on_screen_can_be_marked_and_unmarked() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).togglePageMark(2)   // start from a known empty list
        Prefs(app).togglePageMark(2)
        val a = open(2)
        val button = a.findViewById<TextView>(R.id.btnMarkPage)
        assertEquals("nothing is marked yet", "علامة", button.text.toString())
        button.performClick()
        idle()
        assertEquals("the page on screen is the one saved", listOf(2), Prefs(a).pageMarks())
        assertTrue(
            "the list's own count has to move with it",
            a.findViewById<TextView>(R.id.btnMarksList).text.toString().contains("١")
        )
        assertEquals("مُعلَّمة", a.findViewById<TextView>(R.id.btnMarkPage).text.toString())
        a.findViewById<TextView>(R.id.btnMarkPage).performClick()
        idle()
        assertEquals(emptyList<Int>(), Prefs(a).pageMarks())
    }

    @Test
    fun the_verse_bookmark_counts_as_a_mark() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).togglePageMark(2)
        Prefs(app).togglePageMark(2)
        Prefs(app).clearBookmark()
        // What «وضع علامة» on a verse does, on page 3.
        Prefs(app).setBookmark(2, 6)
        val a = open(3)
        assertTrue(
            "a bookmark is a mark he made; the chip must not read zero",
            a.findViewById<TextView>(R.id.btnMarksList).text.toString().contains("١")
        )
    }

    @Test
    fun a_mark_is_still_there_after_the_app_is_closed() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).togglePageMark(2)
        Prefs(app).togglePageMark(2)
        val a = open(2)
        a.findViewById<TextView>(R.id.btnMarkPage).performClick()
        idle()
        // A new Prefs is what a new process reads.
        assertEquals(listOf(2), Prefs(RuntimeEnvironment.getApplication()).pageMarks())
    }
}
