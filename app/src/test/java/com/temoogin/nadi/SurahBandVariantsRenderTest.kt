package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The two alternative ornaments for the surah name, on the real page. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SurahBandVariantsRenderTest {

    private fun shoot(name: String, variant: Int) {
        val app = RuntimeEnvironment.getApplication()
        val page = Mushaf.pageOf(app, 2, 1)
        val intent = Intent(app, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, page)
        val controller = Robolectric.buildActivity(MushafActivity::class.java, intent).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val box = activity.findViewById<LinearLayout>(R.id.boxSurahBand)
        val surahName = activity.findViewById<TextView>(R.id.tvSurahBand).text
        // swap the banner for the variant, keeping the page's own text underneath
        box.removeAllViews()
        val v = LayoutInflater.from(activity).inflate(variant, box, false)
        val label = when (variant) {
            R.layout.view_surah_band_b -> v.findViewById<TextView>(R.id.bandNameB)
            else -> v.findViewById<TextView>(R.id.bandNameC)
        }
        label.text = surahName
        label.setTextColor(activity.getColor(R.color.tezhip_ink))
        box.addView(v)
        box.visibility = View.VISIBLE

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
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${w}x$h")
    }

    @Test
    fun variantCartouche() = shoot("band-variant-b", R.layout.view_surah_band_b)

    @Test
    fun variantRosettes() = shoot("band-variant-c", R.layout.view_surah_band_c)
}
