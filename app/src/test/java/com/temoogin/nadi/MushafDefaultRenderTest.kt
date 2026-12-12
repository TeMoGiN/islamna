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

/** The mushaf page as the real screen draws it, in the default face. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MushafDefaultRenderTest {

    private fun shot(name: String, step: Int) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranFont(QuranFonts.NEW)
        Prefs(app).setQuranStep(step)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val controller = Robolectric.buildActivity(MushafActivity::class.java).setup()
        val activity = controller.get()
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
        println("SHOT $name h=${bmp.height}")
        controller.pause().stop().destroy()
    }

    @Test
    fun defaultFace() = shot("mushaf-default-new", 0)

    @Test
    fun largestFace() = shot("mushaf-new-largest", 10)
}
