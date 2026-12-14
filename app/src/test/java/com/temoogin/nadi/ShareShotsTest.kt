package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.widget.ScrollView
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
 * Full-screen captures of the real screens at Adel's phone metrics (411dp, xxhdpi),
 * drawn by the activities themselves with the app's own data and fonts. These are
 * renders from a running activity in a JVM harness, not photographs of a device.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareShotsTest {

    private val out = File("/tmp/render-test")

    private fun shot(name: String, view: View, w: Int, h: Int) {
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        out.mkdirs()
        File(out, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${bmp.width}x${bmp.height}")
    }

    private fun prepare() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        Prefs(app).setDark(false)
        Prefs(app).setQuranStep(4)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
    }

    @Test
    fun theHomeScreen() {
        prepare()
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val d = activity.resources.displayMetrics.density
        shot("share-home.png", activity.window.decorView, (411 * d).toInt(), (891 * d).toInt())
        controller.pause().stop().destroy()
    }

    @Test
    fun theQuranPage() {
        prepare()
        val app = RuntimeEnvironment.getApplication()
        val page = Mushaf.pageOf(app, 2, 255)
        val intent = Intent(app, MushafActivity::class.java)
            .putExtra(MushafActivity.EXTRA_PAGE, page)
        val controller = Robolectric.buildActivity(MushafActivity::class.java, intent).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val d = activity.resources.displayMetrics.density
        shot("share-quran.png", activity.window.decorView, (411 * d).toInt(), (891 * d).toInt())
        controller.pause().stop().destroy()
    }

    @Test
    fun theAdhkarScreenWithACounter() {
        prepare()
        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(app, AdhkarActivity::class.java)
            .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING)
        val controller = Robolectric.buildActivity(AdhkarActivity::class.java, intent).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        val root = activity.window.decorView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        // scroll to the pair that used to share one box, so a card and its counter show
        val scroll = findScroll(root)
        // align the scroll to a card's own top edge, so no line is cut in half
        val list = activity.findViewById<android.view.ViewGroup>(R.id.listAdhkar)
        val target = if (list.childCount > 9) list.getChildAt(9).top else (1240 * d).toInt()
        scroll?.scrollTo(0, target - (8 * d).toInt())
        shot("share-adhkar.png", root, w, h)
        controller.pause().stop().destroy()
    }

    @Test
    fun theHomeScreenWithoutTheUpdateBanner() {
        prepare()
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val d = activity.resources.displayMetrics.density
        val root = activity.window.decorView
        root.measure(
            View.MeasureSpec.makeMeasureSpec((411 * d).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((891 * d).toInt(), View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, (411 * d).toInt(), (891 * d).toInt())
        activity.findViewById<View>(R.id.updateBanner)?.visibility = View.GONE
        // no scroll indicator anywhere on the shot, and nothing clipped at an edge
        for (v in allViews(root)) {
            if (v is ScrollView) {
                v.isVerticalScrollBarEnabled = false
                v.isHorizontalScrollBarEnabled = false
                v.overScrollMode = View.OVER_SCROLL_NEVER
            }
        }
        shot("share-home-clean.png", root, (411 * d).toInt(), (891 * d).toInt())
        controller.pause().stop().destroy()
    }

    @Test
    fun theEveningAdhkarWithACounterMidway() {
        prepare()
        val app = RuntimeEnvironment.getApplication()
        // the card that the screen is scrolled to is the third one, so its own count is
        // the one that has to read mid-way: two of three said
        Prefs(app).setCount(Adhkar.KIND_EVENING, 2, 2)
        Prefs(app).setCount(Adhkar.KIND_EVENING, 3, 1)
        val intent = Intent(app, AdhkarActivity::class.java)
            .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_EVENING)
        val controller = Robolectric.buildActivity(AdhkarActivity::class.java, intent).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        val root = activity.window.decorView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val scroll = findScroll(root)
        val list = activity.findViewById<android.view.ViewGroup>(R.id.listAdhkar)
        val target = if (list.childCount > 2) list.getChildAt(2).top else 0
        scroll?.scrollTo(0, (target - (8 * d).toInt()).coerceAtLeast(0))
        shot("share-adhkar-evening.png", root, w, h)
        controller.pause().stop().destroy()
    }

    @Test
    fun theQiblaScreen() {
        prepare()
        val controller = Robolectric.buildActivity(QiblaActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val d = activity.resources.displayMetrics.density
        shot("share-qibla.png", activity.window.decorView, (411 * d).toInt(), (891 * d).toInt())
        controller.pause().stop().destroy()
    }

    @Test
    fun theAdhanSoundsScreen() {
        prepare()
        val controller = Robolectric.buildActivity(AdhanSoundActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val d = activity.resources.displayMetrics.density
        shot("share-adhan.png", activity.window.decorView, (411 * d).toInt(), (891 * d).toInt())
        controller.pause().stop().destroy()
    }

    private fun allViews(view: View): List<View> {
        val out = ArrayList<View>()
        out.add(view)
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) out.addAll(allViews(view.getChildAt(i)))
        }
        return out
    }

    private fun findScroll(view: View): ScrollView? {
        if (view is ScrollView) return view
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                findScroll(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }
}
