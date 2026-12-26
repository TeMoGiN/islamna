package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

/** The marks, the list, and coming back to where he stopped. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MarksRenderTest {

    private fun app() = RuntimeEnvironment.getApplication().also {
        Prefs(it).setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        // tests share one process: start each from no marks at all
        val prefs = Prefs(it)
        prefs.pageMarks().forEach { page -> prefs.togglePageMark(page) }
    }

    private fun shot(name: String, activity: androidx.appcompat.app.AppCompatActivity) {
        val root = activity.findViewById<View>(android.R.id.content)
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }
            .resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name")
    }

    @Test
    fun marksOnThePage() {
        val app = app()
        val prefs = Prefs(app)
        prefs.setLastPage(300)
        prefs.togglePageMark(2); prefs.togglePageMark(300); prefs.togglePageMark(594)
        val intent = Intent(app, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, 2)
        val activity = Robolectric.buildActivity(MushafActivity::class.java, intent).setup().get()
        shot("marks-page", activity)
        // the page he stopped on is not the page on screen, so the way back is offered
        assertTrue(activity.findViewById<View>(R.id.btnResume).visibility == View.VISIBLE)
        activity.finish()
    }

    @Test
    fun marksList() {
        val app = app()
        val prefs = Prefs(app)
        prefs.setLastPage(300)
        prefs.togglePageMark(2); prefs.togglePageMark(300); prefs.togglePageMark(594)
        val intent = Intent(app, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, 2)
        val activity = Robolectric.buildActivity(MushafActivity::class.java, intent).setup().get()
        println("MARKS " + Prefs(app).pageMarks())
        activity.findViewById<View>(R.id.btnMarksList).performClick()
        // The marks list is drawn by NadiDialog, which builds a plain Dialog rather
        // than an AlertDialog, so the AlertDialog shadow never sees it.
        val dialog = ShadowDialog.getLatestDialog()
            ?: error("no marks dialog, marks=" + Prefs(app).pageMarks())
        val decor = dialog.window!!.decorView
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST)
        )
        decor.layout(0, 0, decor.measuredWidth, decor.measuredHeight)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        c.drawColor(0x99000000.toInt())
        c.save()
        c.translate(((w - decor.measuredWidth) / 2).toFloat(), ((h - decor.measuredHeight) / 2).toFloat())
        decor.draw(c)
        c.restore()
        File("/tmp/render-test").resolve("marks-list.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT marks-list")
        dialog.dismiss()
        activity.finish()
    }

    @Test
    fun resumesWhereHeStopped() {
        val app = app()
        val prefs = Prefs(app)
        prefs.setLastPage(300)
        val activity = Robolectric.buildActivity(MushafActivity::class.java).setup().get()
        // opened with no page asked for: it comes back to the stored page
        val shown = shadowOf(activity).let { activity.findViewById<android.widget.TextView>(R.id.tvHeaderPage).text }
        assertTrue("resumed page was $shown", shown.contains("٣٠٠"))
        activity.finish()
    }

    @Test
    fun markingIsKeptOnDisk() {
        val app = app()
        val prefs = Prefs(app)
        prefs.togglePageMark(2)
        prefs.togglePageMark(594)
        assertEquals(listOf(2, 594), Prefs(app).pageMarks())
        assertTrue(prefs.togglePageMark(2).not())
        assertEquals(listOf(594), Prefs(app).pageMarks())
    }
}
