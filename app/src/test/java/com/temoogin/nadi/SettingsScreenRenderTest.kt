package com.temoogin.nadi

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The whole settings list, every row, day and night, at the default text size and
 * with the system font enlarged. The rows are built in code, so the only way to
 * see them is to build the real activity; the layout alone is an empty list.
 *
 * It also guards the shape of a row: a label squeezed to a character's width is
 * what a value TextView taking the whole width looks like, and it shows up as a
 * label with a line per character.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsScreenRenderTest {

    private fun render(name: String, scale: Float) {
        val night = name.contains("night")
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(night)
        AppCompatDelegate.setDefaultNightMode(
            if (night) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        if (scale != 1f) {
            val res = app.resources
            val cfg = Configuration(res.configuration)
            cfg.fontScale = scale
            @Suppress("DEPRECATION")
            res.updateConfiguration(cfg, res.displayMetrics)
        }

        val controller = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        val activity = controller.get()
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt() - (2 * 21 * d).toInt() - (2 * 4 * d).toInt()
        val col = activity.findViewById<LinearLayout>(R.id.colSettings)
        col.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        col.layout(0, 0, w, col.measuredHeight)

        val full = Bitmap.createBitmap(w, col.measuredHeight, Bitmap.Config.ARGB_8888)
        val c = Canvas(full)
        c.drawColor(if (night) 0xFF101715.toInt() else 0xFFFBF4E3.toInt())
        col.draw(c)
        File("/tmp/render-test").apply { mkdirs() }
            .resolve("settings-$name.png").outputStream()
            .use { full.compress(Bitmap.CompressFormat.PNG, 100, it) }

        // Every label in a row has to have room for words, not a column of letters.
        val labels = mutableListOf<TextView>()
        collect(col, labels)
        for (t in labels) {
            if (t.text.isNullOrBlank()) continue
            println("ROW ${name} lines=${t.lineCount} w=${t.width} text=${t.text}")
            assertTrue(
                "label squeezed to ${t.width}px over ${t.lineCount} lines at $name: ${t.text}",
                t.lineCount <= 3
            )
        }
        println("SETTINGS $name rows=${col.childCount} h=${col.measuredHeight}")
        controller.pause().stop().destroy()
    }

    private fun collect(root: View, out: MutableList<TextView>) {
        if (root is TextView) out.add(root)
        if (root is ViewGroup) for (i in 0 until root.childCount) collect(root.getChildAt(i), out)
    }

    @Test
    fun dayDefault() = render("day", 1f)

    @Test
    fun dayLargest() = render("day-largest", 1.3f)

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
    fun nightDefault() = render("night", 1f)

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
    fun nightLargest() = render("night-largest", 1.3f)
}
