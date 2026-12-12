package com.temoogin.nadi

import android.content.Intent
import android.view.WindowManager
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The mushaf screen keeps the phone awake while he is reading. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class KeepScreenOnTest {

    @Test
    fun theMushafScreenStaysAwake() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setDark(false)
        prefs.setQuranFont(QuranFonts.NEW)
        prefs.setQuranScript(QuranScripts.UTHMANI)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val a = Robolectric.buildActivity(
            MushafActivity::class.java,
            Intent(app, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, 11)
        ).setup().get()
        val flags = a.window.attributes.flags
        assertTrue(
            "FLAG_KEEP_SCREEN_ON not set",
            flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0
        )
        a.finish()
    }
}
