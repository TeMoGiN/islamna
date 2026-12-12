package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.Gravity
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
 * Draws the real VerseBand through a real StaticLayout with the app's own Amiri
 * Quran font, and checks the painted band against the glyph run the layout
 * reports. Writes a PNG of each case so the result can be looked at.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VerseBandRenderTest {

    private val tint = 0x551B7F4B

    private fun render(name: String, text: String, from: Int, to: Int) {
        val ctx = RuntimeEnvironment.getApplication()
        // The same call the app makes, so the harness shapes with the real font.
        val tf = androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.quran_face_new)
        assertTrue("font did not load", tf != null)

        val tv = TextView(ctx)
        tv.typeface = tf
        tv.textSize = 26f
        tv.setTextColor(0xFF15201A.toInt())
        tv.setLineSpacing(0f, 2.0f)
        tv.textDirection = View.TEXT_DIRECTION_RTL
        tv.gravity = Gravity.CENTER
        tv.setPadding(24, 24, 24, 24)

        val sp = android.text.SpannableString(text)
        sp.setSpan(VerseBand(from, to, tint, tv), from, to, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        tv.text = sp

        val w = 720
        tv.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        tv.layout(0, 0, w, tv.measuredHeight)

        val bmp = Bitmap.createBitmap(w, tv.measuredHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(0xFFFBF4E3.toInt())
        tv.draw(canvas)

        val dir = File("/tmp/render-test").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

        // The band's own pixels: the tint over the paper is greener than the paper.
        var minX = Int.MAX_VALUE
        var maxX = Int.MIN_VALUE
        var minY = Int.MAX_VALUE
        var maxY = Int.MIN_VALUE
        for (y in 0 until bmp.height) {
            for (x in 0 until bmp.width) {
                val p = bmp.getPixel(x, y)
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                // The tint over the paper, not the ink: 0x551B7F4B over #FBF4E3.
                if (Math.abs(r - 176) < 14 && Math.abs(g - 205) < 14 && Math.abs(b - 176) < 14) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        val layout = tv.layout
        val firstLine = layout.getLineForOffset(from)
        val lastLine = layout.getLineForOffset(to - 1)
        val a = from
        val b = to
        val xA = layout.getPrimaryHorizontal(a)
        val xB = layout.getSecondaryHorizontal(b - 1)
        println("CASE $name lines=$firstLine..$lastLine layoutHeight=${tv.measuredHeight}")
        println("  run offsets $a..$b  firstLine=${layout.getLineStart(firstLine)}..${layout.getLineEnd(firstLine)}")
        println("  glyph edges: primary(a)=$xA secondary(b-1)=$xB  -> expected x ${minOf(xA, xB)}..${maxOf(xA, xB)}")
        println("  painted band pixels: x $minX..$maxX   y $minY..$maxY")
        println("  line 0 top=${layout.getLineTop(firstLine)} baseline=${layout.getLineBaseline(firstLine)} bottom=${layout.getLineBottom(firstLine)}")
    }

    @Test
    fun shortVerseOnItsOwnLine() {
        render("short", "الم\nذلك الكتاب لا ريب فيه هدى للمتقين", 0, 3)
    }

    @Test
    fun verseSpanningLines() {
        val verse = "يا أيها الناس اعبدوا ربكم الذي خلقكم والذين من قبلكم لعلكم تتقون"
        render("long", verse, 0, verse.length)
    }
}
