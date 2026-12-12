package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The mushaf page in the app's new language: the surah name over the gold rule. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MushafPageRenderTest {

    private fun pageText(): String {
        val ayahs = org.json.JSONArray(File("src/main/assets/quran/002.json").readText())
        val sb = StringBuilder()
        for (i in 0 until ayahs.length()) {
            sb.append(ayahs.getString(i))
            sb.append(" \u06DD")
            sb.append(TimeFormat.arabic(i + 1))
            sb.append(' ')
        }
        return sb.toString()
    }

    @Test
    fun thePage() {
        val app = RuntimeEnvironment.getApplication()
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val view = LayoutInflater.from(ctx).inflate(R.layout.activity_mushaf, null)
        view.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val body = view.findViewById<TextView>(R.id.tvMushafBody)
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
        body.text = pageText().take(1400)
        view.findViewById<TextView>(R.id.tvHeaderJuz).text = "الجزء ١"
        view.findViewById<TextView>(R.id.tvHeaderPage).text = "صفحة ٢"
        val band = view.findViewById<TextView>(R.id.tvSurahBand)
        band.text = "سُورَةُ البَقَرَة"
        view.findViewById<View>(R.id.boxSurahBand).visibility = View.VISIBLE
        // the two mark buttons carry the app's own words, as the screen sets them
        view.findViewById<TextView>(R.id.btnPageMark).text = ctx.getString(R.string.mark_add)
        view.findViewById<TextView>(R.id.btnMarksList).text =
            ctx.getString(R.string.mark_list, TimeFormat.arabic(2))
        view.findViewById<TextView>(R.id.tvFooterJuz).text = "الجزء ١"
        view.findViewById<TextView>(R.id.tvFooterPage).text = "صفحة ٢"

        val w = ctx.resources.displayMetrics.widthPixels
        val h = ctx.resources.displayMetrics.heightPixels
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, w, h)
        println("BAND text=${band.text} h=${band.height}")

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        view.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("mushaf-page.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT mushaf-page ${w}x$h")
    }
}
