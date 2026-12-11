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

/**
 * The times block on home with the Hijri date under its heading, at the default
 * and the largest size, day and night, from the real activity.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeHijriRenderTest {

    private fun render(name: String, fontStep: Int) {
        val night = name.contains("night")
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setCity(Cities.nearest(app, 31.20, 29.92)!!)
        prefs.setMethod(CalcMethod.forCountry(prefs.city().code))
        prefs.setFontStep(fontStep)
        prefs.setDark(night)
        AppCompatDelegate.setDefaultNightMode(
            if (night) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val column = activity.findViewById<ViewGroup>(R.id.listTimes).parent as View
        val cw = w - (32 * d).toInt()
        column.measure(
            View.MeasureSpec.makeMeasureSpec(cw, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        column.layout(0, 0, cw, column.measuredHeight)

        val heading = findText(column, activity.getString(R.string.today))!!
        val top = (absoluteTop(heading, column) - (12 * d).toInt()).coerceAtLeast(0)
        val list = activity.findViewById<ViewGroup>(R.id.listTimes)
        val bottom = (absoluteTop(list, column) + list.height.coerceAtMost((180 * d).toInt()) +
            (10 * d).toInt()).coerceAtMost(column.measuredHeight)

        val full = Bitmap.createBitmap(cw, column.measuredHeight, Bitmap.Config.ARGB_8888)
        val c = Canvas(full)
        c.drawColor(if (night) 0xFF101715.toInt() else 0xFFFBF4E3.toInt())
        column.draw(c)
        val bmp = Bitmap.createBitmap(full, 0, top, cw, bottom - top)

        val hijri = activity.findViewById<android.widget.TextView>(R.id.tvHijri).text
        File("/tmp/render-test").apply { mkdirs() }
            .resolve("home-hijri-$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("HIJRI $name step=$fontStep text=\"$hijri\" h=${bmp.height}")
        controller.pause().stop().destroy()
    }

    private fun findText(root: View, text: String): View? {
        if (root is android.widget.TextView && root.text.toString() == text) return root
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) findText(root.getChildAt(i), text)?.let { return it }
        }
        return null
    }

    private fun absoluteTop(v: View, root: View): Int {
        var y = 0
        var cur: View = v
        while (cur !== root) {
            y += cur.top
            cur = cur.parent as? View ?: break
        }
        return y
    }

    @Test
    fun dayDefault() = render("day", 0)

    @Test
    fun dayLargest() = render("day-largest", 3)

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
    fun nightDefault() = render("night", 0)

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
    fun nightLargest() = render("night-largest", 3)
}
