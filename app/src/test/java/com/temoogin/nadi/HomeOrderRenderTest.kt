package com.temoogin.nadi

import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * ترتيب الرئيسية: the prayer-tracking card sits directly under the prayer-times table,
 * with the hijri date under it. Proved by position, not by eye alone, and rendered.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeOrderRenderTest {

    private fun render(name: String, night: Boolean, easy: Boolean) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(night)
        runCatching { Prefs(app).setSimpleMode(easy) }
        AppCompatDelegate.setDefaultNightMode(
            if (night) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        val root = a.window.decorView
        val d = a.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val sky = a.findViewById<View>(R.id.cardNextPrayer)
        val log = a.findViewById<View>(R.id.cardPrayerLog)
        val hijri = a.findViewById<View>(R.id.tvHijri)
        println("ORDER $name sky=" + sky.top + " log=" + log.top + " hijri=" + hijri.top)
        assertTrue("the log card must sit under the prayer table", log.top >= sky.bottom)
        assertTrue("the hijri date must follow the log card", hijri.top >= log.bottom)
        ScreenShot.capture(a, name, night)
        c.pause().stop().destroy()
    }

    @Test
    fun homeDay() = render("home-order-day", false, false)

    @Test
    fun homeNight() = render("home-order-night", true, false)

    @Test
    fun homeEasy() = render("home-order-easy", false, true)
}
