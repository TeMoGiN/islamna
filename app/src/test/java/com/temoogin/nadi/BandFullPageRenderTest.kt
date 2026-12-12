package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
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

/**
 * The four surah-name treatments on the whole page, not a crop, so the basmala
 * question can be answered from the page itself: page 2 (البقرة, which carries a
 * basmala), page 187 (التوبة, the one surah without one) and page 602 (قريش at the
 * top, then الماعون and الكوثر starting mid-page). The activity decides the basmala
 * box; this test only prints what it decided.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BandFullPageRenderTest {

    private fun shoot(tag: String, layout: Int, labelId: Int, surah: Int, ayah: Int) {
        val app = RuntimeEnvironment.getApplication()
        val page = Mushaf.pageOf(app, surah, ayah)
        val intent = Intent(app, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, page)
        val controller = Robolectric.buildActivity(MushafActivity::class.java, intent).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()

        val box = activity.findViewById<LinearLayout>(R.id.boxSurahBand)
        val name = activity.findViewById<TextView>(R.id.tvSurahBand).text.toString()
        if (layout != 0 && labelId != 0) {
            box.removeAllViews()
            val variant = LayoutInflater.from(activity).inflate(layout, box, false)
            box.addView(variant)
            box.layoutParams = box.layoutParams.apply {
                height = LinearLayout.LayoutParams.WRAP_CONTENT
            }
            box.visibility = View.VISIBLE
            variant.findViewById<TextView>(labelId).text = name
        }

        val w = activity.resources.displayMetrics.widthPixels
        val h = activity.resources.displayMetrics.heightPixels
        val root = activity.findViewById<View>(android.R.id.content)
        repeat(2) {
            root.measure(
                View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
            )
            root.layout(0, 0, w, h)
            if (layout != 0 && labelId != 0) {
                box.getChildAt(0)?.findViewById<TextView>(labelId)?.text = name
            }
        }
        val basmalaBox = activity.findViewById<View>(R.id.boxBasmalah)
        val basmalaText = activity.findViewById<TextView>(R.id.tvBasmalah).text.toString()
        println(
            "PAGE $tag page=$page surah=$surah band=$name " +
                "basmalaBox=" + (if (basmalaBox.visibility == View.VISIBLE) "VISIBLE" else "GONE") +
                " basmalaLen=" + basmalaText.length
        )

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$tag.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        controller.pause().stop().destroy()
    }

    @Test
    fun allPages() {
        // A is the shipped band: no swap, the activity's own drawing
        val a = 0
        shoot("full-p2-A", a, 0, 2, 1)
        shoot("full-p2-B", R.layout.view_surah_band_b, R.id.bandNameB, 2, 1)
        shoot("full-p2-C", R.layout.view_surah_band_c, R.id.bandNameC, 2, 1)
        shoot("full-p2-D", R.layout.view_surah_band_d, R.id.bandNameD, 2, 1)
        shoot("full-p187-A", a, 0, 9, 1)
        shoot("full-p187-B", R.layout.view_surah_band_b, R.id.bandNameB, 9, 1)
        shoot("full-p187-C", R.layout.view_surah_band_c, R.id.bandNameC, 9, 1)
        shoot("full-p187-D", R.layout.view_surah_band_d, R.id.bandNameD, 9, 1)
        shoot("full-p602-A", a, 0, 108, 1)
        shoot("full-p602-B", R.layout.view_surah_band_b, R.id.bandNameB, 108, 1)
        shoot("full-p602-C", R.layout.view_surah_band_c, R.id.bandNameC, 108, 1)
        shoot("full-p602-D", R.layout.view_surah_band_d, R.id.bandNameD, 108, 1)
    }
}
