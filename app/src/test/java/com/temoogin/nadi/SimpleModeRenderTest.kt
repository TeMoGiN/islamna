package com.temoogin.nadi

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * الوضع الميسّر: the nine screens the mode covers, day and night, rendered with the mode on.
 *
 * The point of the dump is clipping, not beauty. For every TextView it prints the laid-out
 * text height against the height the view actually has, and any line the layout had to
 * ellipsise, so a line that is cut or hidden is a number in the log rather than a guess
 * from a picture.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SimpleModeRenderTest {

    private val app get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis())
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putBoolean("simple_mode", true).commit()
    }

    private fun morning(): Intent = Intent(app, AdhkarActivity::class.java)
        .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING)

    private fun study(mode: String): Intent = Intent(app, StudyActivity::class.java)
        .putExtra(StudyActivity.EXTRA_MODE, mode)

    @Test
    fun home() {
        ScreenShot.capture(MainActivity::class.java, "s19-home") { dump(it, "home") }
    }

    @Test
    fun homeNight() {
        ScreenShot.capture(MainActivity::class.java, "s19-home-night", night = true) { dump(it, "home-night") }
    }

    @Test
    fun prayer() {
        ScreenShot.capture(PrayerActivity::class.java, "s19-prayer") { dump(it, "prayer") }
    }

    @Test
    fun prayerNight() {
        ScreenShot.capture(PrayerActivity::class.java, "s19-prayer-night", night = true) { dump(it, "prayer-night") }
    }

    @Test
    fun sections() {
        ScreenShot.capture(SectionsActivity::class.java, "s19-sections") { dump(it, "sections") }
    }

    @Test
    fun sectionsNight() {
        ScreenShot.capture(SectionsActivity::class.java, "s19-sections-night", night = true) { dump(it, "sections-night") }
    }

    @Test
    fun quran() {
        ScreenShot.capture(QuranActivity::class.java, "s19-quran") { a ->
            dump(a, "quran")
            scrollEnd(a)
            dump(a, "quran-end")
        }
    }

    @Test
    fun quranNight() {
        ScreenShot.capture(QuranActivity::class.java, "s19-quran-night", night = true) { a ->
            dump(a, "quran-night")
        }
    }

    @Test
    fun adhkar() {
        ScreenShot.captureWith(AdhkarActivity::class.java, morning(), "s19-adhkar") { dump(it, "adhkar") }
    }

    @Test
    fun adhkarNight() {
        ScreenShot.captureWith(AdhkarActivity::class.java, morning(), "s19-adhkar-night", night = true) { dump(it, "adhkar-night") }
    }

    @Test
    fun tasbih() {
        ScreenShot.capture(TasbihActivity::class.java, "s19-tasbih") { dump(it, "tasbih") }
    }

    @Test
    fun tasbihNight() {
        ScreenShot.capture(TasbihActivity::class.java, "s19-tasbih-night", night = true) { dump(it, "tasbih-night") }
    }

    @Test
    fun topics() {
        ScreenShot.captureWith(StudyActivity::class.java, study(StudyActivity.MODE_TOPICS), "s19-topics") { dump(it, "topics") }
    }

    @Test
    fun topicsNight() {
        ScreenShot.captureWith(StudyActivity::class.java, study(StudyActivity.MODE_TOPICS), "s19-topics-night", night = true) { dump(it, "topics-night") }
    }

    @Test
    fun backup() {
        ScreenShot.capture(BackupActivity::class.java, "s19-backup") { dump(it, "backup") }
    }

    @Test
    fun backupNight() {
        ScreenShot.capture(BackupActivity::class.java, "s19-backup-night", night = true) { dump(it, "backup-night") }
    }

    @Test
    fun hijri() {
        ScreenShot.capture(HijriCalendarActivity::class.java, "s19-hijri") { dump(it, "hijri") }
    }

    @Test
    fun hijriNight() {
        ScreenShot.capture(HijriCalendarActivity::class.java, "s19-hijri-night", night = true) { dump(it, "hijri-night") }
    }

    @Test
    fun homeEnd() {
        ScreenShot.capture(MainActivity::class.java, "s19-home-end") { a ->
            scrollEnd(a)
            dump(a, "home-end")
        }
    }

    @Test
    fun homeEndNight() {
        ScreenShot.capture(MainActivity::class.java, "s19-home-end-night", night = true) { a ->
            scrollEnd(a)
            dump(a, "home-end-night")
        }
    }

    /** Scrolled to the true end: the last card must clear the bottom bar, not hide under it. */
    @Test
    fun adhkarEnd() {
        ScreenShot.captureWith(AdhkarActivity::class.java, morning(), "s19-adhkar-end") { a ->
            scrollEnd(a)
            dump(a, "adhkar-end")
        }
    }

    @Test
    fun adhkarEndNight() {
        ScreenShot.captureWith(AdhkarActivity::class.java, morning(), "s19-adhkar-end-night", night = true) { a ->
            scrollEnd(a)
            dump(a, "adhkar-end-night")
        }
    }

    @Test
    fun sectionsEnd() {
        ScreenShot.capture(SectionsActivity::class.java, "s19-sections-end") { a ->
            scrollEnd(a)
            dump(a, "sections-end")
        }
    }

    @Test
    fun topicsEnd() {
        ScreenShot.captureWith(StudyActivity::class.java, study(StudyActivity.MODE_TOPICS), "s19-topics-end") { a ->
            scrollEnd(a)
            dump(a, "topics-end")
        }
    }

    /** The prayer tab in the ordinary mode, for the byte-identical check. */
    @Test
    fun prayerNormal() {
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putBoolean("simple_mode", false).commit()
        ScreenShot.capture(PrayerActivity::class.java, "nav-prayer-tab")
    }

    private fun scrollEnd(a: Activity) {
        val sv = find(a.window.decorView) { it is ScrollView } as? ScrollView
        if (sv != null) {
            val child = sv.getChildAt(0)
            val max = maxOf(0, child.height - (sv.height - sv.paddingTop - sv.paddingBottom))
            sv.scrollTo(0, max)
            println("SCROLL ${a.javaClass.simpleName} max=$max childH=${child.height} viewH=${sv.height}")
            return
        }
        find(a.window.decorView) { it is ListView }?.let { lv ->
            val l = lv as ListView
            l.setSelection(l.count - 1)
            println("LIST ${a.javaClass.simpleName} count=${l.count}")
        }
    }

    private fun dump(a: Activity, label: String) {
        var problems = 0
        var texts = 0
        fun walk(v: View) {
            if (v is TextView && v.visibility == View.VISIBLE && v.text.isNotEmpty()) {
                texts++
                val layout = v.layout
                if (layout != null) {
                    val avail = v.height - v.paddingTop - v.paddingBottom
                    val need = layout.height
                    val ell = (0 until layout.lineCount).sumOf { layout.getEllipsisCount(it) }
                    if (need > avail + 1 || ell > 0) {
                        problems++
                        val xy = IntArray(2); v.getLocationOnScreen(xy)
                        println(
                            "CLIP [$label] ${v.javaClass.simpleName} need=${need} avail=$avail lines=${layout.lineCount} ellipsis=$ell y=${xy[1]} h=${v.height} w=${v.width} text=[${v.text.toString().take(40)}]"
                        )
                    }
                }
            }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(a.window.decorView)
        println("CHECK [$label] texts=$texts clipped=$problems")
    }

    private fun find(v: View, pred: (View) -> Boolean): View? {
        if (pred(v)) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i), pred)?.let { return it }
        return null
    }
}
