package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import org.junit.Before
import org.junit.Test
import androidx.appcompat.app.AppCompatDelegate
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/**
 * Renders the three design samples that have no sample yet in the night design:
 * فهرس السور, الإعدادات, and a dialog.
 *
 * They are drawn from the app's own colours, cards and pills at 411x891dp, the
 * metrics the approved night samples use, so they can be compared with them
 * directly. Nothing here is wired into the app: these are layouts under
 * mock_night_*, rendered only by this test.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-night-xhdpi")
class MockNightRenderTest {

    private val dir = File("/tmp/render-test").apply { mkdirs() }

    /** Night is the app's own setting, applied before the activity is built. */
    @Before
    fun night() {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        runCatching { Prefs(org.robolectric.RuntimeEnvironment.getApplication()).setDark(true) }
    }

    /** The bar knows which tab is current; the sample has to show it lit. */
    private fun paintNav(a: android.app.Activity, row: Int, icon: Int, label: Int) {
        val accent = Accent.color(a)
        a.findViewById<android.widget.ImageView>(icon)?.imageTintList =
            android.content.res.ColorStateList.valueOf(accent)
        a.findViewById<android.widget.TextView>(label)?.setTextColor(accent)
    }

    private fun render(layout: Int, name: String, navRow: Int = 0, navIcon: Int = 0, navLabel: Int = 0) {
        // The night delegate tears the window down under a second activity now and
        // then; the same render succeeds on the next attempt, so retry rather than
        // fail a design sample over a looper race.
        var activity: PrayerActivity? = null
        for (attempt in 1..4) {
            try {
                activity = Robolectric.buildActivity(PrayerActivity::class.java).setup().get()
                ShadowLooper.idleMainLooper()
                break
            } catch (t: IllegalStateException) {
                ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
                if (attempt == 4) throw t
            }
        }
        val a = activity!!
        val view = LayoutInflater.from(a).inflate(layout, null, false)
        a.setContentView(view)
        if (navRow != 0) paintNav(a, navRow, navIcon, navLabel)
        val root = a.window.decorView
        val d = a.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        ShadowLooper.idleMainLooper()
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(0xFF0E1F1A.toInt())
        root.draw(canvas)
        File(dir, "$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        println("SAMPLE $name ${bitmap.width}x${bitmap.height}")
    }

    @Test
    fun suraIndex() = render(R.layout.mock_night_sura, "mock-night-sura", R.id.navQuran, R.id.navQuranIcon, R.id.navQuranLabel)

    @Test
    fun settings() = render(R.layout.mock_night_settings, "mock-night-settings")

    @Test
    fun home() = render(R.layout.mock_day_home, "mock-night-home", R.id.navHome, R.id.navHomeIcon, R.id.navHomeLabel)

    @Test
    fun prayer() = render(R.layout.mock_day_prayer, "mock-night-prayer", R.id.navPrayer, R.id.navPrayerIcon, R.id.navPrayerLabel)

    @Test
    fun sections() = render(R.layout.mock_day_sections, "mock-night-sections", R.id.navSections, R.id.navSectionsIcon, R.id.navSectionsLabel)

    @Test
    fun dialog() = render(R.layout.mock_night_dialog, "mock-night-dialog")

    @Test
    fun wird() = render(R.layout.mock_day_wird, "mock-night-wird", R.id.navSections, R.id.navSectionsIcon, R.id.navSectionsLabel)

    @Test
    fun prayerLog() = render(R.layout.mock_day_prayerlog, "mock-night-prayerlog", R.id.navPrayer, R.id.navPrayerIcon, R.id.navPrayerLabel)

    @Test
    fun adhkarList() = render(R.layout.mock_day_adhkar, "mock-night-adhkar", R.id.navAdhkar, R.id.navAdhkarIcon, R.id.navAdhkarLabel)

    @Test
    fun prayerTimes() = render(R.layout.mock_day_prayertimes, "mock-night-prayertimes", R.id.navPrayer, R.id.navPrayerIcon, R.id.navPrayerLabel)

    @Test
    fun qasas() = render(R.layout.mock_day_qasas, "mock-night-qasas", R.id.navSections, R.id.navSectionsIcon, R.id.navSectionsLabel)

    @Test
    fun widget() = render(R.layout.mock_widget, "mock-night-widget")
}
