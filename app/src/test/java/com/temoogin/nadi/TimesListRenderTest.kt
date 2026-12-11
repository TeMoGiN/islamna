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
 * The real MainActivity, with the real times list and the per-prayer switches,
 * drawn at the default size and at the largest one, day and night. The page is
 * measured taller than a phone so the whole times block lands in one picture.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TimesListRenderTest {

    private fun render(name: String, fontStep: Int) {
        val night = name.endsWith("night")
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setCity(Cities.nearest(app, 31.20, 29.92)!!)
        prefs.setMethod(CalcMethod.forCountry(prefs.city().code))
        prefs.setFontStep(fontStep)
        prefs.setDark(night)
        // NadiApp has already read the preference and fixed the mode by the time the
        // test runs, so the mode is set again here, before the activity is built.
        AppCompatDelegate.setDefaultNightMode(
            if (night) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        prefs.setAlarmOn("fajr", true)
        prefs.setAlarmOn("dhuhr", true)
        prefs.setAlarmOn("asr", false)
        prefs.setAlarmOn("maghrib", true)
        prefs.setAlarmOn("isha", false)

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val decor = activity.window.decorView
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        // tall enough for the whole page, so nothing is cut and nothing is scrolled
        val h = (1500 * d).toInt()
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, w, h)

        val list = decor.findViewById<ViewGroup>(R.id.listTimes)!!
        val card = list.parent as View
        // The page's cards share the height by weight, so a taller page only stretches
        // the sky. The times card is laid out on its own instead, at its natural height.
        val cardW = w - (32 * d).toInt()
        card.measure(
            View.MeasureSpec.makeMeasureSpec(cardW, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        card.layout(0, 0, cardW, card.measuredHeight)

        val full = Bitmap.createBitmap(cardW, card.measuredHeight, Bitmap.Config.ARGB_8888)
        val c = Canvas(full)
        c.drawColor(if (night) 0xFF101715.toInt() else 0xFFFBF4E3.toInt())
        card.draw(c)

        // only the times block: from its heading down to the last row
        val heading = findText(card, activity.getString(R.string.today))!!
        val top = (absoluteTop(heading, card) - (10 * d).toInt()).coerceAtLeast(0)
        val bmp = Bitmap.createBitmap(full, 0, top, cardW, full.height - top)
        File("/tmp/render-test").apply { mkdirs() }.resolve("times-$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println(
            "TIMES $name rows=${list.childCount} h=${card.measuredHeight} " +
                "paper=#${Integer.toHexString(bmp.getPixel(4, 4))} " +
                "night=$night"
        )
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
    fun defaultSize() = render("default", 0)

    @Test
    fun largestSize() = render("largest", 3)

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
    fun defaultSizeNight() = render("default-night", 0)

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
    fun largestSizeNight() = render("largest-night", 3)
}
