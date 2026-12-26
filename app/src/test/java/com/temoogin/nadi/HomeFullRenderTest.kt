package com.temoogin.nadi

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
 * الرئيسية كاملة: the whole scroll in one picture, top to bottom, so every block shows
 * in its order — including the ones below the fold.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeFullRenderTest {

    private fun full(name: String, night: Boolean) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(night)
        AppCompatDelegate.setDefaultNightMode(
            if (night) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        val root = a.window.decorView
        val d = a.resources.displayMetrics.density
        val w = (411 * d).toInt()
        // Unbounded height: the scroll lays its whole content out instead of one screen.
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val h = root.measuredHeight
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(if (night) ScreenShot.NIGHT_PAPER else ScreenShot.DAY_PAPER)
        root.draw(canvas)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("FULL $name ${w}x${h}")
        c.pause().stop().destroy()
    }

    @Test
    fun day() = full("home-full-day", false)

    @Test
    fun night() = full("home-full-night", true)
}
