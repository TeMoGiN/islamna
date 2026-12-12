package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The three surah-list concepts, each drawn from its own layout with the real
 * names and the real ayah counts of the first ten surahs, at his metrics and RTL.
 * Nothing here is a mock: every string on the render comes from the app's data.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SurahConceptsRenderTest {

    private val first = 10

    private fun surahs(): List<Quran.SurahInfo> {
        val app = RuntimeEnvironment.getApplication()
        val all = Quran.index(app)
        assertTrue("the surah index is empty: ${Quran.indexError()}", all.isNotEmpty())
        return all.take(first)
    }

    private fun save(name: String, v: View, w: Int, h: Int) {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        v.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${w}x$h")
    }

    private fun page(layout: Int): View {
        val app = RuntimeEnvironment.getApplication()
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val view = LayoutInflater.from(ctx).inflate(layout, null)
        view.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val d = ctx.resources.displayMetrics.density
        val w = (360 * d).toInt()
        val h = (800 * d).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, w, h)
        return view
    }

    private fun inflate(row: Int, parent: LinearLayout): View {
        val ctx = parent.context
        val v = LayoutInflater.from(ctx).inflate(row, parent, false)
        parent.addView(v)
        return v
    }

    private fun total(): String {
        val all = Quran.index(RuntimeEnvironment.getApplication())
        return TimeFormat.arabic(all.size) + " سورة · " +
            TimeFormat.arabic(all.sumOf { it.ayahCount }) + " آية"
    }

    @Test
    fun conceptA() {
        val view = page(R.layout.view_surah_a)
        view.findViewById<TextView>(R.id.subtitleA).text = total()
        val rows = view.findViewById<LinearLayout>(R.id.rowsA)
        for (s in surahs()) {
            val r = inflate(R.layout.row_surah_a, rows)
            r.findViewById<TextView>(R.id.surahNameA).text = s.name
            r.findViewById<TextView>(R.id.surahCountA).text = SurahLabels.ayahs(s.ayahCount)
            r.findViewById<TextView>(R.id.surahNumberA).text = TimeFormat.arabic(s.number)
            println("A ${s.number} ${s.name} ${s.ayahCount}")
        }
        assertEquals("ten rows", first, rows.childCount)
        view.measure(
            View.MeasureSpec.makeMeasureSpec(view.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(view.height, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, view.width, view.height)
        save("surahs-a", view, view.width, view.height)
    }

    @Test
    fun conceptB() {
        val view = page(R.layout.view_surah_b)
        view.findViewById<TextView>(R.id.subtitleB).text = total()
        val rows = view.findViewById<LinearLayout>(R.id.rowsB)
        val d = view.resources.displayMetrics.density
        val gap = (8 * d).toInt()
        val list = surahs()
        var i = 0
        while (i < list.size) {
            val line = LinearLayout(view.context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = gap }
            }
            rows.addView(line)
            for (k in 0..1) {
                val s = list.getOrNull(i + k)
                if (s == null) {
                    // keep the grid even when the last line holds one card
                    line.addView(FrameLayout(view.context), LinearLayout.LayoutParams(0, 1, 1f))
                    continue
                }
                val card = LayoutInflater.from(view.context)
                    .inflate(R.layout.row_surah_b, line, false)
                card.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { marginStart = if (k == 1) gap else 0 }
                line.addView(card)
                card.findViewById<TextView>(R.id.surahNameB).text = s.name
                card.findViewById<TextView>(R.id.surahCountB).text = SurahLabels.ayahs(s.ayahCount)
                card.findViewById<TextView>(R.id.surahNumberB).text = TimeFormat.arabic(s.number)
            }
            i += 2
        }
        assertEquals("five lines of two", 5, rows.childCount)
        view.measure(
            View.MeasureSpec.makeMeasureSpec(view.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(view.height, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, view.width, view.height)
        save("surahs-b", view, view.width, view.height)
    }

    @Test
    fun conceptC() {
        val view = page(R.layout.view_surah_c)
        view.findViewById<TextView>(R.id.subtitleC).text = total()
        val rows = view.findViewById<LinearLayout>(R.id.rowsC)
        for (s in surahs()) {
            val r = inflate(R.layout.row_surah_c, rows)
            r.findViewById<TextView>(R.id.surahNameC).text = s.name
            r.findViewById<TextView>(R.id.surahCountC).text = SurahLabels.ayahs(s.ayahCount)
            r.findViewById<TextView>(R.id.surahNumberC).text = TimeFormat.arabic(s.number)
        }
        assertEquals("ten rows", first, rows.childCount)
        view.measure(
            View.MeasureSpec.makeMeasureSpec(view.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(view.height, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, view.width, view.height)
        save("surahs-c", view, view.width, view.height)
    }
}
