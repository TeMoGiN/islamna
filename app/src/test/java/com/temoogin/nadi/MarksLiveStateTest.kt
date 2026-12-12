package com.temoogin.nadi

import android.content.Intent
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The chips above the page read live state: his place, his marks and how many
 * there are. Every assertion here is a state that was wrong on the phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class MarksLiveStateTest {

    private fun openAt(page: Int, clearMarks: Boolean = true): MushafActivity {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setDark(false)
        prefs.setQuranFont(QuranFonts.NEW)
        prefs.setQuranScript(QuranScripts.UTHMANI)
        prefs.setQuranStep(0)
        if (clearMarks) for (m in prefs.pageMarks()) prefs.togglePageMark(m)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val intent = Intent(app, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, page)
        return Robolectric.buildActivity(MushafActivity::class.java, intent).setup().get()
    }

    private fun chipText(a: MushafActivity, id: Int): String =
        a.findViewById<TextView>(id).text.toString()

    @Test
    fun theResumeChipOffersThePlaceHeLeftAndThePlaceItselfMovesLive() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setLastPage(9)
        prefs.togglePageMark(9)
        val a = openAt(11)
        // he is reading 11 now, so 11 is his place
        assertEquals(11, prefs.lastPage())
        // and the chip still offers where he left, on the page he jumped to
        val resume = a.findViewById<TextView>(R.id.btnResume)
        assertEquals(View.VISIBLE, resume.visibility)
        assertTrue(
            "chip said: " + resume.text,
            resume.text.contains(a.getString(R.string.resume_page, TimeFormat.arabic(9)))
        )
        a.finish()
    }

    @Test
    fun turningAPageDropsTheChip() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setLastPage(9)
        val a = openAt(11)
        a.findViewById<View>(R.id.btnNextPage).performClick()
        assertEquals(12, prefs.lastPage())
        assertEquals(View.GONE, a.findViewById<TextView>(R.id.btnResume).visibility)
        a.finish()
    }

    @Test
    fun theMarkCountFollowsAddAndRemove() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setLastPage(11)
        val a = openAt(11)
        val chip = a.findViewById<TextView>(R.id.btnMarksList)
        assertEquals(a.getString(R.string.mark_list, TimeFormat.arabic(0)), chip.text.toString())
        // add one from the page
        a.findViewById<TextView>(R.id.btnPageMark).performClick()
        assertEquals(1, prefs.pageMarks().size)
        assertEquals(a.getString(R.string.mark_list, TimeFormat.arabic(1)), chip.text.toString())
        // remove it again
        a.findViewById<TextView>(R.id.btnPageMark).performClick()
        assertEquals(0, prefs.pageMarks().size)
        assertEquals(a.getString(R.string.mark_list, TimeFormat.arabic(0)), chip.text.toString())
        a.finish()
    }

    @Test
    fun aRemovedMarkIsGoneFromTheListImmediately() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setLastPage(9)
        prefs.togglePageMark(9)
        prefs.togglePageMark(11)
        val a = openAt(11, clearMarks = false)
        val chip = a.findViewById<TextView>(R.id.btnMarksList)
        assertEquals(a.getString(R.string.mark_list, TimeFormat.arabic(2)), chip.text.toString())
        prefs.togglePageMark(9)
        // the screen is told, the way the list dialog tells it
        a.findViewById<View>(R.id.btnNextPage).performClick()
        a.findViewById<View>(R.id.btnPrevPage).performClick()
        assertEquals(a.getString(R.string.mark_list, TimeFormat.arabic(1)), chip.text.toString())
        a.finish()
    }
}
