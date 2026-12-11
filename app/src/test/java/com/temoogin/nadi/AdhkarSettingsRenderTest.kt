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
 * The adhkar reminder block in الإعدادات, drawn from the real activity: the real
 * rows, the real switch view, the real strings, day and night.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhkarSettingsRenderTest {

    private fun render(name: String) {
        val night = name.endsWith("night")
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setCity(Cities.nearest(app, 31.20, 29.92)!!)
        prefs.setMethod(CalcMethod.forCountry(prefs.city().code))
        prefs.setDark(night)
        AppCompatDelegate.setDefaultNightMode(
            if (night) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        // both states in one picture: the evening reminder is switched off
        prefs.setAdhkarOn("waking", true)
        prefs.setAdhkarOn("morning", true)
        prefs.setAdhkarOn("evening", false)
        prefs.setAdhkarOn("sleep", true)

        val controller = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        val activity = controller.get()
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val column = activity.findViewById<ViewGroup>(R.id.colSettings)
        column.measure(
            View.MeasureSpec.makeMeasureSpec(w - (32 * d).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val cw = w - (32 * d).toInt()
        column.layout(0, 0, cw, column.measuredHeight)

        val header = findText(column, activity.getString(R.string.set_adhkar_head))!!
        val top = (absoluteTop(header, column) - (8 * d).toInt()).coerceAtLeast(0)

        // down to the last adhkar card: hint, four cards, then the foot note
        var bottom = top + header.height + (10 * d).toInt()
        var seenCard = false
        var started = false
        var cards = 0
        for (i in 0 until column.childCount) {
            val child = column.getChildAt(i)
            if (child === header) {
                started = true
                continue
            }
            if (!started) continue
            if (child is android.widget.LinearLayout) {
                if (cards == AdhkarAlarm.ITEMS.size) break
                cards++
                seenCard = true
                bottom += child.height + (child.layoutParams as ViewGroup.MarginLayoutParams).bottomMargin
            } else if (!seenCard) {
                bottom += child.height + (child.layoutParams as ViewGroup.MarginLayoutParams).bottomMargin
            } else {
                break
            }
        }
        bottom = (bottom + (6 * d).toInt()).coerceAtMost(column.measuredHeight)

        val full = Bitmap.createBitmap(cw, column.measuredHeight, Bitmap.Config.ARGB_8888)
        val c = Canvas(full)
        c.drawColor(if (night) 0xFF101715.toInt() else 0xFFFBF4E3.toInt())
        column.draw(c)

        val bmp = Bitmap.createBitmap(full, 0, top, cw, bottom - top)
        File("/tmp/render-test").apply { mkdirs() }
            .resolve("adhkar-settings-$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println(
            "ADHKAR $name crop=${top}..${bottom} paper=#${Integer.toHexString(bmp.getPixel(4, 4))}"
        )
        // how much of the verse actually fits on one collapsed notification line
        val lines = AdhkarAlarm.verseLines(activity)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.textSize = 14f * d
        val avail = (411 - 32) * d
        for ((i, line) in lines.withIndex()) {
            println(
                "FIT line${i + 1} chars=${line.length} width=${paint.measureText(line).toInt()} " +
                    "available=${avail.toInt()} fits=${paint.measureText(line) <= avail}"
            )
        }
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
    fun day() = render("day")

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
    fun night() = render("night")
}
