package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.TextView
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * آية كصورة, drawn from the real layout with the real verse text and the real
 * Quran face: the card that would be shared as a picture.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VerseCardRenderTest {

    private fun render(name: String, surah: Int, ayah: Int) {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setDark(false)
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val info = Quran.index(app).first { it.number == surah }
        val text = Quran.ayahs(app, surah)!![ayah - 1]
        val view = android.view.LayoutInflater.from(ctx).inflate(R.layout.view_verse_card, null)
        view.findViewById<TextView>(R.id.tvCardRef).text =
            ctx.getString(R.string.verse_card_ref, info.name, TimeFormat.arabic(ayah))
        val verse = view.findViewById<TextView>(R.id.tvCardVerse)
        verse.text = text
        QuranFonts.faceFor(app, prefs.quranScript(), prefs.quranFont())?.let { verse.typeface = it }
        val d = ctx.resources.displayMetrics.density
        val w = (411 * d).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        view.layout(0, 0, w, view.measuredHeight)
        println("CARD $name h=${view.measuredHeight} lines=${verse.lineCount} len=${text.length}")
        assertTrue("card came out empty", verse.lineCount > 0)
        val bmp = Bitmap.createBitmap(w, view.measuredHeight, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        File("/tmp/render-test").mkdirs()
        File("/tmp/render-test/verse-card-$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun ayatAlKursi() = render("kursi", 2, 255)

    @Test
    fun shortVerse() = render("ikhlas", 112, 1)
}
