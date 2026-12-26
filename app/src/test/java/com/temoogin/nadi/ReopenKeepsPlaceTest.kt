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
 * Coming back to the mushaf has to land where he stopped: the same page and the same
 * line, after a plain reopen, after the process was killed, and after an update.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class ReopenKeepsPlaceTest {

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun lay(a: Activity) {
        val w = a.resources.displayMetrics.widthPixels
        val h = a.resources.displayMetrics.heightPixels
        a.findViewById<View>(android.R.id.content).measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        a.findViewById<View>(android.R.id.content).layout(0, 0, w, h)
        idle()
    }

    private fun controller(page: Int?): org.robolectric.android.controller.ActivityController<MushafActivity> {
        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(app, MushafActivity::class.java)
        if (page != null) intent.putExtra(MushafActivity.EXTRA_PAGE, page)
        val c = Robolectric.buildActivity(MushafActivity::class.java, intent).setup()
        idle()
        lay(c.get())
        return c
    }

    private fun open(page: Int?): MushafActivity = controller(page).get()

    @Test
    fun a_page_opened_from_the_list_is_where_he_is_next_time() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setLastPage(1)
        // He taps سورة البقرة in the list: page 2, and he reads it.
        val visit = controller(Mushaf.pageOf(app, 2, 1))
        val seen = visit.get().pageOnScreen()
        // He leaves the screen the way a back press does.
        visit.pause().stop().destroy()
        // Back to the app, and he opens the mushaf again with no page named.
        val again = open(null)
        assertEquals("the page he was reading must be the page he comes back to",
            seen, again.pageOnScreen())
    }

    @Test
    fun the_line_he_stopped_on_is_the_line_he_comes_back_to() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setLastPage(2)
        Prefs(app).setReadingPlace(2, 300, 0.25f)
        val again = open(2)
        assertEquals("the same line must be under his eye, not the page's head",
            300, again.heldOffset())
    }

    @Test
    fun the_saved_page_survives_a_new_process() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setLastPage(50)
        // A fresh activity is what a new process builds.
        val again = open(null)
        assertEquals(50, again.pageOnScreen())
    }
}
