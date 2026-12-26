package com.temoogin.nadi

import android.app.Activity
import android.content.Intent
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/**
 * Changing the face or the writing style keeps the reader where he is, like zooming does.
 *
 * The zoom was held first (see [ZoomKeepsPlaceTest]). The face and the script redraw the
 * same page from two other doors — the chip above the page and the face picker screen —
 * and both of them used to draw the page again from its head, so a reader who was halfway
 * down a page came back to its first line. The place on the mushaf is a character offset
 * plus how far into that line, which is exactly what [ReadingAnchor] restores here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h640dp-xxhdpi")
class FontChangeKeepsPlaceTest {

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun lay(activity: Activity) {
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

    /** A page big enough to scroll: at the default size the page fits the screen whole,
     *  and a place on it would be a place there is nothing to keep. */
    private fun open(page: Int, step: Int = 8): ActivityController<MushafActivity> {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranStep(step)
        Prefs(app).setQuranFont(QuranFonts.NEW)
        Prefs(app).setQuranScript(QuranScripts.UTHMANI)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val intent = Intent(app, MushafActivity::class.java)
            .putExtra(MushafActivity.EXTRA_PAGE, page)
        val controller = Robolectric.buildActivity(MushafActivity::class.java, intent).setup()
        lay(controller.get())
        return controller
    }

    private fun scrollPage(a: MushafActivity): ScrollView = a.findViewById(R.id.scrollPage)

    /** Somewhere down the page, as a fraction of the distance it can actually scroll. */
    private fun scrollTo(a: MushafActivity, fraction: Float) {
        val sv = scrollPage(a)
        val max = (sv.getChildAt(0).height - sv.height).coerceAtLeast(0)
        sv.scrollTo(0, (max * fraction).toInt())
        idle()
    }

    private fun zoom(a: MushafActivity, up: Boolean) {
        a.findViewById<TextView>(if (up) R.id.btnFontUp else R.id.btnFontDown).performClick()
        idle()
        lay(a)
    }

    private fun turn(a: MushafActivity) {
        a.findViewById<View>(R.id.btnNextPage).performClick()
        idle()
        lay(a)
    }

    private fun clickRowWithText(root: View, text: String): Boolean {
        if (root is TextView && root.text?.toString() == text) {
            var v: View? = root
            while (v != null) {
                if (v.isClickable) {
                    v.performClick()
                    return true
                }
                v = v.parent as? View
            }
        }
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                if (clickRowWithText(root.getChildAt(i), text)) return true
            }
        }
        return false
    }

    // ------------------------------------------------- the face picker screen

    /** The door Adel used: the picker is a screen of its own, so the page is redrawn in
     *  onResume when he comes back to it. */
    @Test
    fun back_from_the_face_picker_keeps_the_line() {
        val controller = open(53)
        val a = controller.get()
        scrollTo(a, 0.5f)
        val yBefore = scrollPage(a).scrollY
        val lineBefore = a.topLineOffset()
        assertTrue("the page has to scroll for this test to mean anything", yBefore > 0)

        // What the picker does: it writes the choice, and the reader comes back.
        Prefs(a).setQuranFont(QuranFonts.LATEEF)
        controller.pause().resume()
        idle()
        lay(a)

        assertEquals("still the page he was on", 53, a.pageOnScreen())
        assertEquals("the same line must still be at the top", lineBefore, a.topLineOffset())
        assertEquals("and the place he stopped at must not move", 53, Prefs(a).lastPage())
    }

    @Test
    fun back_from_the_face_picker_keeps_the_line_on_a_turned_page() {
        val controller = open(50)
        val a = controller.get()
        turn(a)
        turn(a)
        assertEquals(52, a.pageOnScreen())
        scrollTo(a, 0.4f)
        val lineBefore = a.topLineOffset()
        assertTrue(scrollPage(a).scrollY > 0)

        Prefs(a).setQuranFont(QuranFonts.LATEEF)
        controller.pause().resume()
        idle()
        lay(a)

        assertEquals("a page reached by turning stays the page on screen", 52, a.pageOnScreen())
        assertEquals(lineBefore, a.topLineOffset())
    }

    // ------------------------------------------------------- the chip above

    /** The other door: the writing style, chosen from the chip over the page. */
    @Test
    fun the_script_chip_keeps_the_line() {
        val a = open(53).get()
        scrollTo(a, 0.5f)
        val lineBefore = a.topLineOffset()
        assertTrue(scrollPage(a).scrollY > 0)

        a.findViewById<TextView>(R.id.tvToolsScript).performClick()
        idle()
        val dialog = ShadowDialog.getLatestDialog()
        assertTrue("the script chooser has to open", dialog != null && dialog.isShowing)
        val label = QuranScripts.label(a, QuranScripts.IMLAEI)
        assertTrue(
            "the chooser has to offer $label",
            clickRowWithText(dialog!!.window!!.decorView, label)
        )
        idle()
        lay(a)

        assertEquals("the choice is taken", QuranScripts.IMLAEI, Prefs(a).quranScript())
        assertEquals("the same place on the page", lineBefore, a.topLineOffset())
    }

    // ------------------------------------------------------------- the zoom

    /** The complaint itself, checked as a place and not only as a page number: several
     *  positions, up and back down, on the same page. */
    @Test
    fun zoom_in_and_out_keep_the_line_at_several_positions() {
        val a = open(53).get()
        for (fraction in listOf(0.2f, 0.5f, 0.8f)) {
            scrollTo(a, fraction)
            val before = a.topLineOffset()
            assertTrue("scrollable page", scrollPage(a).scrollY > 0)

            zoom(a, up = true)
            assertEquals("zoomed in at $fraction", before, a.topLineOffset())

            zoom(a, up = true)
            assertEquals("zoomed in twice at $fraction", before, a.topLineOffset())

            zoom(a, up = false)
            assertEquals("back down once at $fraction", before, a.topLineOffset())

            zoom(a, up = false)
            assertEquals("back to where he started at $fraction", before, a.topLineOffset())
            assertEquals("and still the same page", 53, a.pageOnScreen())
        }
    }

    // -------------------------------------------------------- nothing else

    /** Turning a page still starts at its head, and still moves his place: only the
     *  redraw in place is held. */
    @Test
    fun a_page_turn_still_starts_at_the_top() {
        val a = open(53).get()
        scrollTo(a, 0.5f)
        zoom(a, up = true)

        turn(a)

        assertEquals(54, a.pageOnScreen())
        assertEquals("a page he turns to must start at its head", 0, scrollPage(a).scrollY)
        assertEquals("turning is reading, so it moves his place", 54, Prefs(a).lastPage())
    }

}
