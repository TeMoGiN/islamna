package com.temoogin.nadi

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
import java.util.Calendar
import java.util.TimeZone

/**
 * The Friday strip for سورة الكهف, drawn by MainActivity itself: up on a Friday
 * morning, and gone on the same clock time on a Saturday.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FridayKahfRenderTest {

    private val cairo = TimeZone.getTimeZone("Africa/Cairo")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        val c = Calendar.getInstance(cairo)
        c.set(year, month - 1, day, hour, minute, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    private fun shoot(name: String, now: Long): Int {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val w = activity.resources.displayMetrics.widthPixels
        val h = activity.resources.displayMetrics.heightPixels
        // The clock is handed to the app's own decision, so the render shows the real
        // view for that moment rather than a view made up for the picture.
        activity.refreshFridayBanner(now)
        val root = activity.findViewById<View>(android.R.id.content)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val strip = activity.findViewById<View>(R.id.kahfBanner)
        println("SHOT $name strip=${strip.visibility == View.VISIBLE} y=${strip.top}..${strip.bottom}")
        return strip.visibility
    }

    @Test
    fun fridayMorning() {
        shoot("kahf-friday", at(2026, 12, 18, 9, 30))
    }

    @Test
    fun fridayAfterMaghrib() {
        shoot("kahf-friday-night", at(2026, 12, 18, 20, 0))
    }

    @Test
    fun saturday() {
        shoot("kahf-saturday", at(2026, 12, 19, 9, 30))
    }
}
