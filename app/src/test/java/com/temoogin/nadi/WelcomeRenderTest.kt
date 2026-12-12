package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The first-run screen as it draws, and the promise that it opens only once. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WelcomeRenderTest {

    @Test
    fun draws() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val activity = Robolectric.buildActivity(WelcomeActivity::class.java).setup().get()
        val scroll = activity.findViewById<ViewGroup>(R.id.scrollWelcome)
        val content = scroll.getChildAt(0)
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val cw = w - (8 * d).toInt()
        content.measure(
            View.MeasureSpec.makeMeasureSpec(cw, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        content.layout(0, 0, cw, content.measuredHeight)
        val bmp = Bitmap.createBitmap(cw, content.measuredHeight, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        content.draw(c)
        File("/tmp/render-test").apply { mkdirs() }
            .resolve("welcome.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("WELCOME h=" + bmp.height)
        // six faces, three styles, three permissions, all built from the real data
        val fonts = activity.findViewById<ViewGroup>(R.id.fontList)
        val scripts = activity.findViewById<ViewGroup>(R.id.scriptList)
        val perms = activity.findViewById<ViewGroup>(R.id.permList)
        assertTrue("fonts " + fonts.childCount, fonts.childCount == QuranFonts.all.size)
        assertTrue("scripts " + scripts.childCount, scripts.childCount == QuranScripts.all.size)
        assertTrue("perms " + perms.childCount, perms.childCount == 3)
        activity.finish()
    }

    /** True when the welcome screen is among what this launch started. */
    private fun startedWelcome(activity: android.app.Activity): Boolean {
        val shadow = shadowOf(activity)
        var seen = false
        while (true) {
            val intent = shadow.nextStartedActivity ?: break
            if (intent.component?.className == WelcomeActivity::class.java.name) seen = true
        }
        return seen
    }

    @Test
    fun opensOnceOnly() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setWelcomeDone(false)
        val first = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        assertTrue("the welcome screen did not open on a first run", startedWelcome(first))
        first.finish()
        val second = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        assertTrue("the welcome screen opened a second time", !startedWelcome(second))
        second.finish()
    }
}
