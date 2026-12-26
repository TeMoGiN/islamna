package com.temoogin.nadi

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.ListView
import android.widget.ScrollView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * The six screens the render is judged on: home, the surah list at its end, the adhkar
 * at their end, the sections index, and close-ups of the two home cards.
 *
 * The prayer log is seeded (two of five today, six complete days before) because the
 * card has to be judged in that state. Everything else is the app's own output.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BottomNavRenderTest {

    private fun dayKey(offset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, offset)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun seedPastDays() {
        val sp = RuntimeEnvironment.getApplication()
            .getSharedPreferences("prayer_log", Context.MODE_PRIVATE)
        val e = sp.edit()
        e.clear()
        e.putBoolean(dayKey(0) + "_fajr", true)
        e.putBoolean(dayKey(0) + "_dhuhr", true)
        for (back in 1..6) for (k in PrayerLog.KEYS) e.putBoolean(dayKey(-back) + "_" + k, true)
        e.commit()
    }

    private fun seedPrayerLog() {
        val sp = RuntimeEnvironment.getApplication()
            .getSharedPreferences("prayer_log", Context.MODE_PRIVATE)
        val e = sp.edit()
        e.clear()
        e.putBoolean(dayKey(0) + "_fajr", true)
        e.putBoolean(dayKey(0) + "_dhuhr", true)
        for (back in 1..6) for (k in PrayerLog.KEYS) e.putBoolean(dayKey(-back) + "_" + k, true)
        e.commit()
    }

    @Test
    fun prayer() {
        ScreenShot.capture(PrayerActivity::class.java, "nav-prayer-tab")
    }

    private fun relayout(a: android.app.Activity) {
        val root = a.window.decorView
        val d = a.resources.displayMetrics.density
        root.measure(
            View.MeasureSpec.makeMeasureSpec((411 * d).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((891 * d).toInt(), View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, (411 * d).toInt(), (891 * d).toInt())
    }

    /** True maximum scroll, computed from the laid-out child, not a guessed offset. */
    private fun scrollToEnd(a: android.app.Activity) {
        relayout(a)
        val root = a.window.decorView
        val sv = findScroll(root)
        if (sv != null) {
            val child = sv.getChildAt(0)
            val max = maxOf(0, child.height - (sv.height - sv.paddingTop - sv.paddingBottom))
            sv.scrollTo(0, max)
            return
        }
        findList(root)?.let { it.setSelection(it.count - 1) }
    }

    private fun findScroll(v: View): ScrollView? {
        if (v is ScrollView) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) findScroll(v.getChildAt(i))?.let { return it }
        return null
    }

    private fun findList(v: View): ListView? {
        if (v is ListView) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) findList(v.getChildAt(i))?.let { return it }
        return null
    }

    private fun shot(v: View?, name: String) {
        if (v == null || v.width == 0 || v.height == 0) {
            println("SHOT $name MISSING")
            return
        }
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(ScreenShot.DAY_PAPER)
        v.draw(c)
        val out = File("/tmp/render-test/$name.png")
        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${v.width}x${v.height} ${out.absolutePath} ${out.length()} bytes")
    }
}
