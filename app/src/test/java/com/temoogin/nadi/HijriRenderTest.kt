package com.temoogin.nadi

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * التقويم الهجري, نسخة احتياطية and the sections index, day and night.
 *
 * The grid dump is the point of the calendar tests: it prints, row by row, which column
 * each Hijri day lands in, so the grid can be checked against its own weekday header and
 * against the real day of the week instead of judged by eye.
 *
 * The round trip test is the point of the backup tests: a render cannot show whether a
 * file can be read back.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HijriRenderTest {

    /**
     * Robolectric starts the uptime clock at 100ms and the android.icu calendar reads its
     * "now" from that clock, so without this the calendar opens at 1 Jan 1970 and shows
     * Shawwal 1389. Setting the clock to the real time makes the screen show the real
     * month, the same one a phone would show.
     */
    @Before
    fun realClock() {
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis())
    }

    @Test
    fun hijriDay() {
        ScreenShot.capture(HijriCalendarActivity::class.java, "hijri-day") { dumpGrid(it) }
    }

    @Test
    fun hijriNight() {
        ScreenShot.capture(HijriCalendarActivity::class.java, "hijri-night", night = true)
    }

    /** The month after one tap on › — a different lead in front of day one. */
    @Test
    fun nextMonth() {
        ScreenShot.capture(HijriCalendarActivity::class.java, "hijri-next") { a ->
            a.findViewById<View>(R.id.btnNextMonth).performClick()
            dumpGrid(a)
        }
    }

    /** A tapped day: the line under the grid should name the day that was picked. */
    @Test
    fun picked() {
        ScreenShot.capture(HijriCalendarActivity::class.java, "hijri-picked") { a ->
            val grid = a.findViewById<LinearLayout>(R.id.gridHijri)
            val firstRow = grid.getChildAt(1) as LinearLayout
            firstRow.getChildAt(0).performClick()
            val line = a.findViewById<TextView>(R.id.tvHijriPick)
            println("PICK line=[${line.text}]")
        }
    }

    @Test
    fun backupDay() {
        ScreenShot.capture(BackupActivity::class.java, "backup-day")
    }

    @Test
    fun backupNight() {
        ScreenShot.capture(BackupActivity::class.java, "backup-night", night = true)
    }

    /** Import tapped: the warning line that replaces the empty status. */
    @Test
    fun backupImportWarn() {
        ScreenShot.capture(BackupActivity::class.java, "backup-import-warn") { a ->
            a.findViewById<View>(R.id.btnBackupImport).performClick()
            val status = a.findViewById<TextView>(R.id.tvBackupStatus)
            println("STATUS [${status.text}]")
        }
    }

    /** Export and read back, in the app's own code, without any file picker. */
    @Test
    fun backupRoundTrip() {
        val app = RuntimeEnvironment.getApplication()
        val log = app.getSharedPreferences("prayer_log", Context.MODE_PRIVATE)
        log.edit().clear().putBoolean("2026-12-18_fajr", true).putInt("streak", 6).commit()
        val tasbih = app.getSharedPreferences("tasbih", Context.MODE_PRIVATE)
        tasbih.edit().clear().putInt("today", 33).putString("day", "2026-12-19").commit()

        val text = Backup.export(app)
        println("EXPORT bytes=${text.length} hasApp=${text.contains("\"app\"")}")
        println("EXPORT head=${text.take(200).replace("\n", " ")}")

        log.edit().clear().commit()
        tasbih.edit().clear().commit()
        println("AFTER CLEAR fajr=${log.getBoolean("2026-12-18_fajr", false)} today=${tasbih.getInt("today", 0)}")

        val count = Backup.restore(app, text)
        println("RESTORE files=$count fajr=${log.getBoolean("2026-12-18_fajr", false)} streak=${log.getInt("streak", 0)} today=${tasbih.getInt("today", 0)} day=${tasbih.getString("day", null)}")

        println("RESTORE bad=${Backup.restore(app, "{\"app\":\"other\"}")} broken=${runCatching { Backup.restore(app, "not json") }.isFailure}")
    }

    @Test
    fun sectionsTop() {
        ScreenShot.capture(SectionsActivity::class.java, "sections-top") { dumpTiles(it) }
    }

    /** The whole sections list at its own height, so every door is in one image. */
    @Test
    fun sectionsWholeList() {
        ScreenShot.capture(SectionsActivity::class.java, "sections-ignore") { a ->
            val sv = find(a.window.decorView) { it is ScrollView } as ScrollView
            val child = sv.getChildAt(0)
            val w = child.width
            child.measure(
                View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            child.layout(0, 0, w, child.measuredHeight)
            println("WHOLE w=$w h=${child.measuredHeight}")
            shot(child, "sections-whole")
        }
    }

    private fun dumpGrid(a: Activity) {
        val month = a.findViewById<TextView>(R.id.tvHijriMonth).text
        val header = a.findViewById<LinearLayout>(R.id.rowWeekdays)
        val names = (0 until header.childCount).joinToString("|") {
            (header.getChildAt(it) as TextView).text.toString()
        }
        println("MONTH [$month] HEADER [$names]")
        val grid = a.findViewById<LinearLayout>(R.id.gridHijri)
        for (r in 0 until grid.childCount) {
            val row = grid.getChildAt(r) as LinearLayout
            val cells = (0 until row.childCount).joinToString("|") { c ->
                val cell = row.getChildAt(c) as ViewGroup
                val parts = (0 until cell.childCount).joinToString("/") {
                    (cell.getChildAt(it) as TextView).text.toString()
                }
                parts.ifEmpty { "_" }
            }
            println("ROW $r cols=${row.childCount} $cells")
        }
    }

    private fun dumpTiles(a: Activity) {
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
                    val title = tile.findViewById<TextView>(R.id.tileTitle)?.text
                    println("  TILE ${if (title == null) "<spacer>" else "[$title]"}")
                }
            }
        }
    }

    private fun find(v: View, pred: (View) -> Boolean): View? {
        if (pred(v)) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i), pred)?.let { return it }
        return null
    }

    private fun shot(v: View, name: String) {
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(ScreenShot.DAY_PAPER)
        v.draw(c)
        val out = File("/tmp/render-test/$name.png")
        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${v.width}x${v.height} ${out.absolutePath} ${out.length()} bytes")
    }
}
