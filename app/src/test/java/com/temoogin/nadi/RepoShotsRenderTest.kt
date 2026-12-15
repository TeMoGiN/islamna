package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * One clean shot of each screen the repo page shows, from the real activities at a
 * phone's own size, in Arabic, in the daylight theme, with no device frame around
 * them. Each file is a single screen: nothing composited, nothing drawn by hand.
 *
 * The widget is the one exception to "activity": it is built through the provider's
 * own RemoteViews, exactly as the launcher builds it, and drawn on its own.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RepoShotsRenderTest {

    private val paper = 0xFFFBF4E3.toInt()

    private fun light() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setCity(Cities.nearest(app, 31.20, 29.92)!!)
        prefs.setMethod(CalcMethod.forCountry(prefs.city().code))
        prefs.setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
    }

    private fun shot(name: String, activity: android.app.Activity, after: (View) -> Unit = {}) {
        shadowOf(Looper.getMainLooper()).idle()
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        val root = activity.findViewById<View>(android.R.id.content)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        after(root)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(paper)
        root.draw(canvas)
        write(name, bmp)
    }

    private fun write(name: String, bmp: Bitmap) {
        File("/tmp/render-test").apply { mkdirs() }
            .resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${bmp.width}x${bmp.height}")
    }

    private fun findScroll(root: View): android.widget.ScrollView? {
        if (root is android.widget.ScrollView) return root
        if (root is android.view.ViewGroup) {
            for (i in 0 until root.childCount) findScroll(root.getChildAt(i))?.let { return it }
        }
        return null
    }

    /** Home, scrolled just enough that the countdown and the times sit together. */
    @Test
    fun home() {
        light()
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        // The countdown card carries the five times as well, so the screen as it
        // opens already shows both what he asked for.
        shot("repo-home", activity) { root ->
            val scroll = findScroll(root)
            println("HOME scrollY=" + (scroll?.scrollY ?: -1))
        }
    }

    @Test
    fun mushaf() {
        light()
        // A page from the middle of the mushaf, where the page is full: the opening
        // page of Al-Baqarah is mostly empty paper.
        val page = (System.getProperty("temo.mushafPage") ?: "300").toInt()
        Prefs(RuntimeEnvironment.getApplication()).setLastPage(page)
        println("MUSHAF page=$page")
        val activity = Robolectric.buildActivity(MushafActivity::class.java).setup().get()
        shot("repo-mushaf", activity)
    }

    @Test
    fun adhkar() {
        light()
        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(app, AdhkarActivity::class.java)
            .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING)
        val controller = Robolectric.buildActivity(AdhkarActivity::class.java, intent).setup()
        shot("repo-adhkar", controller.get())
    }

    @Test
    fun qibla() {
        light()
        val activity = Robolectric.buildActivity(QiblaActivity::class.java).setup().get()
        val rose = activity.findViewById<QiblaView>(R.id.qiblaRose)
        rose.hasSensor = true
        rose.azimuth = 0f
        activity.findViewById<android.widget.TextView>(R.id.tvQiblaState).visibility = View.GONE
        shot("repo-qibla", activity)
    }

    @Test
    fun khatma() {
        light()
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("khatma", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        Khatma.setTarget(app, 1)
        for (p in 1..235) Khatma.recordPage(app, p)
        val activity = Robolectric.buildActivity(KhatmaActivity::class.java).setup().get()
        shot("repo-khatma", activity)
    }

    /** The prayer widget, built by the provider itself and drawn on its own. */
    @Test
    fun widget() {
        light()
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        val state = WidgetData.read(app).copy(dark = false)
        val d = app.resources.displayMetrics.density
        val w = (345.8 * d).toInt()
        val h = (148.7 * d).toInt()
        val host = FrameLayout(app)
        val view = PrayerWidgetProvider.build(app, state, (h / d).toInt(), (w / d).toInt())
            .apply(app, host)
        host.layoutDirection = View.LAYOUT_DIRECTION_RTL
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(paper)
        view.draw(canvas)
        write("repo-widget", bmp)
        println("WIDGET next=${state.nextName} countdown=${state.countdown} size=${w}x$h")
    }
}
