package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.widget.ListView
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
 * The real surah list: the app's band at the top, the mushaf-page rows under it, the
 * last-read surah marked on its own row and the bookmark in the line below the title.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SurahListRenderTest {

    @Test
    fun theListWithTheLastReadRow() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setBookmark(2, 255)
        prefs.setLastPage(Mushaf.pageOf(app, 2, 255))

        val controller = Robolectric.buildActivity(QuranActivity::class.java).setup()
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

        val subtitle = activity.findViewById<TextView>(R.id.tvQuranSubtitle).text.toString()
        val resume = activity.findViewById<TextView>(R.id.rowResume).text.toString()
        println("SUBTITLE $subtitle")
        println("RESUME $resume")
        assertTrue("the count line is wrong: $subtitle", subtitle.contains("١١٤") && subtitle.contains("٦٢٣٦"))
        assertTrue("the bookmark is not on screen: $resume", resume.contains("البقرة"))

        val list = activity.findViewById<ListView>(R.id.listSurahs)
        assertEquals("the list lost its surahs", 114, list.adapter.count)
        // the row of the surah he was last in carries the mark, and only that row
        val marked = ArrayList<String>()
        for (i in 0 until list.adapter.count) {
            val row = list.adapter.getView(i, null, list)
            if (row.findViewById<TextView>(R.id.surahMarkC).visibility == View.VISIBLE) {
                marked.add(row.findViewById<TextView>(R.id.surahNameC).text.toString())
            }
        }
        println("MARKED $marked")
        assertEquals("exactly one row carries the last-read mark: $marked", listOf("البقرة"), marked)

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("surahs-real.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT surahs-real ${w}x$h")
    }
}
