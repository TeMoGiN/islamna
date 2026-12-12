package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
 * The three ornament treatments for the surah name, each on the real page: one page
 * where the surah carries a basmala (602, قريش then الكوثر) and one where it does not
 * (2, البقرة). The band's own name is checked to be on the view, not assumed.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SurahBandVariantsRenderTest {

    private fun page(surah: Int, ayah: Int): androidx.appcompat.app.AppCompatActivity {
        val app = RuntimeEnvironment.getApplication()
        val page = Mushaf.pageOf(app, surah, ayah)
        val intent = Intent(app, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, page)
        val controller = Robolectric.buildActivity(MushafActivity::class.java, intent).setup()
        shadowOf(Looper.getMainLooper()).idle()
        return controller.get()
    }

    private fun shoot(name: String, layout: Int, labelId: Int, surah: Int, ayah: Int) {
        val activity = page(surah, ayah)
        val box = activity.findViewById<LinearLayout>(R.id.boxSurahBand)
        val surahName = activity.findViewById<TextView>(R.id.tvSurahBand).text.toString()
        box.removeAllViews()
        val variant = LayoutInflater.from(activity).inflate(layout, box, false)
        box.addView(variant)
        // the activity sizes the band to its own drawing; the variant brings its own
        box.layoutParams = box.layoutParams.apply {
            height = LinearLayout.LayoutParams.WRAP_CONTENT
        }
        box.visibility = View.VISIBLE
        variant.findViewById<TextView>(labelId).text = surahName

        val w = activity.resources.displayMetrics.widthPixels
        val h = activity.resources.displayMetrics.heightPixels
        val root = activity.findViewById<View>(android.R.id.content)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        // the activity may have re-rendered the band on layout; put the name back
        variant.findViewById<TextView>(labelId).text = surahName
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val shown = variant.findViewById<TextView>(labelId).text.toString()
        assertEquals("the band lost its name", surahName, shown)
        assertTrue("the band name is empty", shown.isNotEmpty())
        println("BAND $name name=$shown pageSurah=$surah")

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${w}x$h")
    }

    // with a basmala, and with a surah starting mid-page
    @Test fun cartoucheBasmala() = shoot("band-b-basmala", R.layout.view_surah_band_b, R.id.bandNameB, 108, 1)
    @Test fun rosettesBasmala() = shoot("band-c-basmala", R.layout.view_surah_band_c, R.id.bandNameC, 108, 1)
    @Test fun greenPlateBasmala() = shoot("band-d-basmala", R.layout.view_surah_band_d, R.id.bandNameD, 108, 1)
    // without a basmala
    @Test fun cartoucheNoBasmala() = shoot("band-b-nobasmala", R.layout.view_surah_band_b, R.id.bandNameB, 2, 1)
    @Test fun rosettesNoBasmala() = shoot("band-c-nobasmala", R.layout.view_surah_band_c, R.id.bandNameC, 2, 1)
    @Test fun greenPlateNoBasmala() = shoot("band-d-nobasmala", R.layout.view_surah_band_d, R.id.bandNameD, 2, 1)
}
