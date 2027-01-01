package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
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
 * The build that goes to him: the old mushaf screen, whole, with the zoom buttons in
 * the bar where they always were. Rendered at 411dp (his phone's width class) so the
 * pictures are the screen he will see, and measured so the numbers are not a guess.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RollbackShotsTest {

    private fun shot(activity: android.app.Activity, name: String) {
        val w = activity.resources.displayMetrics.widthPixels
        val h = activity.resources.displayMetrics.heightPixels
        val root = activity.findViewById<View>(android.R.id.content)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${w}x$h")
    }

    @Test
    fun theMushafScreenAndItsZoomButtons() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        val page = Mushaf.pageOf(app, 2, 255)
        val intent = Intent(app, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, page)
        val controller = Robolectric.buildActivity(MushafActivity::class.java, intent).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        shot(activity, "mushaf-old")

        val h = activity.resources.displayMetrics.heightPixels
        val w = activity.resources.displayMetrics.widthPixels
        val density = activity.resources.displayMetrics.density
        val box = activity.findViewById<View>(R.id.boxPage)
        val up = activity.findViewById<View>(R.id.btnFontUp)
        val down = activity.findViewById<View>(R.id.btnFontDown)
        println("MEASURE screen ${w}x$h px (${(w / density).toInt()}x${(h / density).toInt()} dp)")
        println("MEASURE boxPage height=${box.height}px = ${(100f * box.height / h).toInt()}% of the screen")
        println("MEASURE btnFontUp visible=${up.visibility == View.VISIBLE} size=${up.width}x${up.height} text='${(up as android.widget.TextView).text}'")
        println("MEASURE btnFontDown visible=${down.visibility == View.VISIBLE} size=${down.width}x${down.height} text='${(down as android.widget.TextView).text}'")
        println("MEASURE page on screen = ${activity.pageOnScreen()}")
    }

    @Test
    fun theAdhkarScreen() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        val controller = Robolectric.buildActivity(AdhkarActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        shot(controller.get(), "adhkar-old")
    }

    @Test
    fun theHomeScreen() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        shot(controller.get(), "home-old")
    }
}
