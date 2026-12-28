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

/** أذكار الصباح at his phone's metrics: the page as it is now, and after the change. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhkarLayoutShotTest {

    private fun shoot(out: String, toEnd: Boolean = false, byDp: Int = 0) {
        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(app, AdhkarActivity::class.java)
            .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING)
        val controller = try {
            Robolectric.buildActivity(AdhkarActivity::class.java, intent).setup()
        } catch (t: Throwable) {
            t.printStackTrace()
            throw t
        }
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val w = activity.resources.displayMetrics.widthPixels
        val h = activity.resources.displayMetrics.heightPixels
        val root = activity.findViewById<View>(android.R.id.content)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        if (byDp > 0) {
            val d = activity.resources.displayMetrics.density
            activity.findViewById<android.widget.ScrollView>(R.id.adhkarScroll)
                ?.scrollTo(0, (byDp * d).toInt())
            shadowOf(Looper.getMainLooper()).idle()
            root.measure(
                View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
            )
            root.layout(0, 0, w, h)
            shadowOf(Looper.getMainLooper()).idle()
        }
        if (toEnd) {
            activity.findViewById<android.widget.ScrollView>(R.id.adhkarScroll)
                ?.fullScroll(android.view.View.FOCUS_DOWN)
            shadowOf(Looper.getMainLooper()).idle()
            root.measure(
                View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
            )
            root.layout(0, 0, w, h)
            shadowOf(Looper.getMainLooper()).idle()
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        File("/tmp/render-test").apply { mkdirs() }.resolve("$out.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $out ${w}x$h")
    }

    @Test fun morningTop() = shoot("adhkar-top")
    @Test fun morningEnd() = shoot("adhkar-end", toEnd = true)
    /** Half a screen down: the count has gone with the page. */
    @Test fun morningScrolled() = shoot("adhkar-scrolled", byDp = 220)
}
