package com.temoogin.nadi

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * المرحلة الثانية: فهرس السور والورد اليومي، نهارًا وليلًا.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Stage2ScreensRenderTest {

    private val dir = File("/tmp/stage2").apply { mkdirs() }

    private fun shot(name: String, night: Boolean, cls: Class<out Activity>) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(night)
        AppCompatDelegate.setDefaultNightMode(
            if (night) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        val c = Robolectric.buildActivity(cls).setup()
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
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(if (night) ScreenShot.NIGHT_PAPER else ScreenShot.DAY_PAPER)
        root.draw(canvas)
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("STAGE2 $name")
        c.pause().stop().destroy()
    }

    @Test fun suraDay() = shot("sura-day", false, QuranActivity::class.java)
    @Test fun suraNight() = shot("sura-night", true, QuranActivity::class.java)
    /** A target of five pages, three of them read today, and a one-khatma month. */
    private fun seedWird() {
        val app = RuntimeEnvironment.getApplication()
        Wird.setTarget(app, 5)
        for (page in listOf(1, 2, 3)) Wird.record(app, page)
        Khatma.setTarget(app, 1)
        for (page in listOf(1, 2, 3)) Khatma.recordPage(app, page)
    }

    @Test fun wirdDay() { seedWird(); shot("wird-day", false, WirdActivity::class.java) }
    @Test fun wirdNight() { seedWird(); shot("wird-night", true, WirdActivity::class.java) }
}
