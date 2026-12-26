package com.temoogin.nadi

import android.app.Activity
import android.content.Intent
import android.os.Looper
import android.view.View
import android.widget.ListView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/** Tapping a mark has to take him to that page, and the list has to get out of the way. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class MarkJumpTest {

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
    fun tapping_a_mark_goes_to_its_page_and_closes_the_list() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).togglePageMark(2); Prefs(app).togglePageMark(2)
        Prefs(app).togglePageMark(5); Prefs(app).togglePageMark(5)
        Prefs(app).clearBookmark()
        Prefs(app).togglePageMark(2)
        Prefs(app).togglePageMark(5)

        val a = open(2)
        // The marks sheet, opened the way the chip opens it.
        val show = MushafActivity::class.java.getDeclaredMethod("showMarks")
        show.isAccessible = true
        show.invoke(a)
        idle()
        val dialog = ShadowDialog.getLatestDialog()
        val list = dialog.findViewById<ListView>(android.R.id.list)
            ?: (dialog.window!!.decorView as View).findViewWithTag<ListView>(null)
        val listView = list ?: findList(dialog.window!!.decorView)
        assertEquals("both marks have to be listed", 2, listView.adapter.count)

        // The rows are the marks in the order they were made: page 2 first, page 5 second.
        val row = listView.adapter.count - 1
        listView.performItemClick(listView.getChildAt(row) ?: listView, row, listView.adapter.getItemId(row))
        idle()

        assertEquals("the page he picked", 5, a.pageOnScreen())
        assertFalse("the list must close, or the tap looks like nothing happened", dialog.isShowing)
    }

    private fun findList(v: View): ListView {
        if (v is ListView) return v
        if (v is android.view.ViewGroup) {
            for (i in 0 until v.childCount) {
                val found = runCatching { findList(v.getChildAt(i)) }.getOrNull()
                if (found != null) return found
            }
        }
        throw IllegalStateException("no list in the marks sheet")
    }
}
