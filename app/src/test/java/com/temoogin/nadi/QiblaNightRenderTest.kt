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

/** The same screen at night: the rose must take the night paper, not stay cream. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QiblaNightRenderTest {

    private fun shot(name: String, heading: Float) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(true)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        val a = Robolectric.buildActivity(QiblaActivity::class.java).setup().get()
        val rose = a.findViewById<QiblaView>(R.id.qiblaRose)
        rose.hasSensor = true
        rose.azimuth = heading
        // A working compass: the screen's own text for a missing sensor is a
        // different state and is covered by the activity, not this picture.
        a.findViewById<android.widget.TextView>(R.id.tvQiblaState).visibility = View.GONE
        val root = a.findViewById<View>(android.R.id.content)
        val d = a.resources.displayMetrics.density
        val w = (411 * d).toInt(); val h = (891 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(0xFF101715.toInt()); root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name qibla=${rose.qibla} heading=$heading")
        a.finish()
    }

    @Test fun needleAtNorth() = shot("qibla-night", 0f)
}
