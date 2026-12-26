package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The head of the page, drawn on the pages that start a surah and the ones that do not. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MushafHeadRenderTest {

    private fun render(page: Int, step: Int = 0) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranStep(step)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val intent = Intent(app, MushafActivity::class.java)
            .putExtra(MushafActivity.EXTRA_PAGE, page)
        val activity = Robolectric.buildActivity(MushafActivity::class.java, intent).setup().get()
        val root = activity.findViewById<View>(android.R.id.content)
        val d = activity.resources.displayMetrics.density
        val w = (360 * d).toInt()
        val h = (800 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        File("/tmp/render-test").mkdirs()
        File("/tmp/render-test/head-page-$page-step$step.png").outputStream().use {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        val scroll = activity.findViewById<android.widget.ScrollView>(R.id.scrollPage)
        val body = activity.findViewById<View>(R.id.tvMushafBody)
        println("HEAD page=$page step=$step scrollY=${scroll.scrollY} scrollTop=${scroll.top} bodyTop=${body.top} bodyH=${body.height} scrollH=${scroll.height}")
    }

    @Test
    fun page_two() = render(2)

    @Test
    fun page_three() = render(3)

    @Test
    fun page_three_bigger() = render(3, 4)

    @Test
    fun page_two_bigger() = render(2, 4)
}
