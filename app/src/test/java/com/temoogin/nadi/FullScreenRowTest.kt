package com.temoogin.nadi

import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The «السماح بالشاشة الكاملة» row: shown only when he wants the adhan screen and
 * the system is actually refusing it, and gone the moment the system allows it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class FullScreenRowTest {

    private val ask = RuntimeEnvironment.getApplication().getString(R.string.set_fullscreen_missing)

    private fun texts(activity: android.app.Activity): List<String> {
        val col = activity.findViewById<LinearLayout>(R.id.colSettings)
        val out = ArrayList<String>()
        fun walk(v: View) {
            if (v is TextView) out.add(v.text?.toString() ?: "")
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(col)
        return out
    }

    private fun shown(list: List<String>) = list.any { it == ask }

    @After
    fun tearDown() {
        ScreenPolicy.allowedOverride = null
    }

    @Test
    fun theRowIsThereWhenHeWantsItAndTheSystemRefuses() {
        ScreenPolicy.allowedOverride = false
        Prefs(RuntimeEnvironment.getApplication()).setFullScreenAdhan(true)
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        assertTrue("the row is missing: ${texts(activity)}", shown(texts(activity)))
    }

    @Test
    fun noRowWhenHisOwnSwitchIsOff() {
        ScreenPolicy.allowedOverride = false
        Prefs(RuntimeEnvironment.getApplication()).setFullScreenAdhan(false)
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        assertFalse("nothing to ask for with the switch off: ${texts(activity)}", shown(texts(activity)))
    }

    @Test
    fun noRowWhenTheSystemAllowsIt() {
        ScreenPolicy.allowedOverride = true
        Prefs(RuntimeEnvironment.getApplication()).setFullScreenAdhan(true)
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        assertFalse("the system already allows it: ${texts(activity)}", shown(texts(activity)))
    }

    @Test
    fun theRowGoesAwayWhenHeComesBackFromTheSystemPage() {
        ScreenPolicy.allowedOverride = false
        Prefs(RuntimeEnvironment.getApplication()).setFullScreenAdhan(true)
        val controller = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        assertTrue(shown(texts(controller.get())))
        // he allowed it in the system page; coming back must rebuild the rows
        ScreenPolicy.allowedOverride = true
        controller.pause().resume()
        assertFalse("the row stayed after the system allowed it: ${texts(controller.get())}",
            shown(texts(controller.get())))
    }
}
