package com.temoogin.nadi

import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The screens patch18 touches, at night, plus the day shots that go with them.
 *
 * Every capture prints the card text and its colours are measured afterwards from the
 * PNG, not asserted here: the point is the rendered pixel, not the resource value.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NightCardsRenderTest {

    @Before
    fun realClock() {
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis())
    }

    @Test
    fun backupNight() {
        ScreenShot.capture(BackupActivity::class.java, "n18-backup-night", night = true)
    }

    @Test
    fun backupDay() {
        ScreenShot.capture(BackupActivity::class.java, "n18-backup-day")
    }

    @Test
    fun sectionsNight() {
        ScreenShot.capture(SectionsActivity::class.java, "n18-sections-night", night = true) { a ->
            dumpTiles(a)
            wholeList(a, "n18-sections-whole-night", night = true)
        }
    }

    @Test
    fun sectionsDay() {
        ScreenShot.capture(SectionsActivity::class.java, "n18-sections-day") { a ->
            wholeList(a, "n18-sections-whole-day", night = false)
        }
    }

    @Test
    fun prayerNight() {
        ScreenShot.capture(PrayerActivity::class.java, "n18-prayer-night", night = true)
    }

    @Test
    fun prayerDay() {
        ScreenShot.capture(PrayerActivity::class.java, "nav-prayer-tab")
    }

    @Test
    fun topicsNight() {
        val i = Intent(org.robolectric.RuntimeEnvironment.getApplication(), StudyActivity::class.java)
            .putExtra(StudyActivity.EXTRA_MODE, StudyActivity.MODE_TOPICS)
        ScreenShot.captureWith(StudyActivity::class.java, i, "n18-topics-night", night = true)
    }

    @Test
    fun tafsirNight() {
        val i = Intent(org.robolectric.RuntimeEnvironment.getApplication(), StudyActivity::class.java)
            .putExtra(StudyActivity.EXTRA_MODE, StudyActivity.MODE_TOPICS)
        ScreenShot.captureWith(StudyActivity::class.java, i, "n18-tafsir-night", night = true)
    }

    @Test
    fun hijriDay() {
        ScreenShot.capture(HijriCalendarActivity::class.java, "n18-hijri-day")
    }

    private fun dumpTiles(a: android.app.Activity) {
        val list = a.findViewById<LinearLayout>(R.id.listSections)
        for (i in 0 until list.childCount) {
            val v = list.getChildAt(i)
            if (v is TextView) {
                println("GROUP [${v.text}]")
                continue
            }
            if (v is LinearLayout) {
                for (c in 0 until v.childCount) {
                    val tile = v.getChildAt(c)
                    val t = tile.findViewById<TextView>(R.id.tileTitle)?.text
                    val s = tile.findViewById<TextView>(R.id.tileSub)?.text
                    println("  TILE [$t] / [$s]")
                }
            }
        }
    }

    private fun wholeList(a: android.app.Activity, name: String, night: Boolean) {
        val sv = find(a.window.decorView) { it is ScrollView } as ScrollView
        val child = sv.getChildAt(0)
        val w = child.width
        child.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        child.layout(0, 0, w, child.measuredHeight)
        val bmp = android.graphics.Bitmap.createBitmap(w, child.measuredHeight, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        c.drawColor(if (night) ScreenShot.NIGHT_PAPER else ScreenShot.DAY_PAPER)
        child.draw(c)
        val out = File("/tmp/render-test/$name.png")
        out.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${w}x${child.measuredHeight} ${out.absolutePath} ${out.length()} bytes")
    }

    private fun find(v: View, pred: (View) -> Boolean): View? {
        if (pred(v)) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i), pred)?.let { return it }
        return null
    }
}
