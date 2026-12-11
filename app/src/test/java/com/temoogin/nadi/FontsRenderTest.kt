package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The font picker as it draws, with the real ayat and the real faces. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FontsRenderTest {

    @Test
    fun picker() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val controller = Robolectric.buildActivity(FontsActivity::class.java).setup()
        val activity = controller.get()
        val scroll = activity.findViewById<ViewGroup>(R.id.scrollFonts)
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
            .resolve("fonts-picker.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("PICKER h=" + bmp.height)
        controller.pause().stop().destroy()
    }
}
