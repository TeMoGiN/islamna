package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Every face the picker offers, on the mushaf page and on the adhkar page. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AllFontsSpacingRenderTest {

    private fun save(name: String, bmp: Bitmap) {
        File("/tmp/render-test").mkdirs()
        File("/tmp/render-test/$name.png").outputStream().use {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        println("FONT $name ${bmp.width}x${bmp.height}")
    }

    private fun mushaf(font: String) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranFont(font)
        Prefs(app).setQuranStep(0)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val activity = Robolectric.buildActivity(MushafActivity::class.java).setup().get()
        val root = activity.findViewById<View>(android.R.id.content)
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        save("fonts-mushaf-$font", bmp)
    }

    private fun adhkar(font: String) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranFont(font)
        Prefs(app).setQuranStep(0)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val activity = Robolectric.buildActivity(
            AdhkarActivity::class.java,
            Intent(app, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_EVENING)
        ).setup().get()
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val cw = w - (32 * d).toInt()
        val list = activity.findViewById<ViewGroup>(R.id.listAdhkar)
        list.measure(
            View.MeasureSpec.makeMeasureSpec(cw, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        list.layout(0, 0, cw, list.measuredHeight)
        val height = minOf(list.measuredHeight, 2400)
        val bmp = Bitmap.createBitmap(cw, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(activity.getColor(R.color.tezhip_paper))
        list.draw(c)
        save("fonts-adhkar-$font", bmp)
    }

    @Test fun amiri() { mushaf(QuranFonts.AMIRI); adhkar(QuranFonts.AMIRI) }
    @Test fun scheherazade() { mushaf(QuranFonts.SCHEHERAZADE); adhkar(QuranFonts.SCHEHERAZADE) }
    @Test fun noto() { mushaf(QuranFonts.NOTO); adhkar(QuranFonts.NOTO) }
    @Test fun newFace() { mushaf(QuranFonts.NEW); adhkar(QuranFonts.NEW) }
}
