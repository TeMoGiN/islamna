package com.temoogin.nadi

import android.content.Intent
import android.os.Looper
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

/**
 * His report, 1 Jan 2027: reading the Quran, he leaves the app for another app and
 * comes back — and the screen sends him to an old mark instead of the page he was on.
 *
 * Two rules, and they must not fight:
 *  - a cold open of the mushaf lands on the newest mark he made;
 *  - coming back from another app stays on the page he was reading.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class MushafReturnTest {

    private fun freshPrefs(): Prefs {
        val prefs = Prefs(RuntimeEnvironment.getApplication())
        prefs.setBookmark(2, 255, 42)
        prefs.setNewestMarkPage(42)
        return prefs
    }

    private fun openAt(page: Int): ActivityController<MushafActivity> {
        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(app, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, page)
        val controller = Robolectric.buildActivity(MushafActivity::class.java, intent).setup()
        shadowOf(Looper.getMainLooper()).idle()
        return controller
    }

    /** The bug: leaving for another app and coming back must not move the page. */
    @Test
    fun comingBackFromAnotherAppStaysOnThePageHeWasReading() {
        freshPrefs()
        val controller = openAt(10)
        val activity = controller.get()
        val before = activity.pageOnScreen()
        println("RETURN-TEST before leaving = page $before")

        controller.pause()
        controller.stop()
        controller.restart()
        controller.resume()
        shadowOf(Looper.getMainLooper()).idle()

        val after = activity.pageOnScreen()
        println("RETURN-TEST after coming back = page $after (mark sits on 42)")
        assertEquals("coming back must stay on the page he was reading", before, after)
    }

    /** The rule he asked for earlier: a cold open lands on the newest mark. */
    @Test
    fun aColdOpenStillLandsOnTheNewestMark() {
        freshPrefs()
        val app = RuntimeEnvironment.getApplication()
        val controller = Robolectric.buildActivity(MushafActivity::class.java, Intent(app, MushafActivity::class.java)).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val page = controller.get().pageOnScreen()
        println("RETURN-TEST cold open = page $page (mark sits on 42)")
        assertEquals("a cold open lands on the newest mark", 42, page)
    }

    /** Killed in the background and rebuilt: the place he was reading wins over the mark. */
    @Test
    fun rebuiltAfterBeingKilledInTheBackgroundKeepsHisPage() {
        freshPrefs()
        val first = openAt(10)
        first.pause()
        val state = android.os.Bundle()
        first.saveInstanceState(state)
        first.stop()
        first.destroy()

        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(app, MushafActivity::class.java)
        val second = Robolectric.buildActivity(MushafActivity::class.java, intent)
            .setup(state)
        shadowOf(Looper.getMainLooper()).idle()
        val page = second.get().pageOnScreen()
        println("RETURN-TEST rebuilt after a background kill = page $page (mark sits on 42)")
        assertEquals("a rebuild after a background kill keeps his page", 10, page)
    }
}
