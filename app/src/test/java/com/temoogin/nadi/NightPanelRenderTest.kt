package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The chosen night panel on the real home screen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NightPanelRenderTest {

    @Test fun nightPanel() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(true)
        Sky.override = Sky.NIGHT_PANEL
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
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(ScreenShot.NIGHT_PAPER)
        root.draw(canvas)
        File("/tmp/render-test").apply { mkdirs() }.resolve("night-panel.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        Sky.override = null
        c.pause().stop().destroy()
    }
}
