package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.text.Spanned
import android.view.View
import android.widget.TextView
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
 * The real mushaf page, drawn by the screen itself: the ayah numbers are drawn by
 * AyahSpan inside the rosette, so this render is the proof that a digit sits in its
 * circle at any size the reader picks.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MushafPageRenderTest {

    private fun render(name: String, surah: Int, ayah: Int, step: Int) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setQuranStep(step)
        val page = Mushaf.pageOf(app, surah, ayah)
        val intent = Intent(app, MushafActivity::class.java)
            .putExtra(MushafActivity.EXTRA_PAGE, page)
        val controller = Robolectric.buildActivity(MushafActivity::class.java, intent).setup()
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

        val body = activity.findViewById<TextView>(R.id.tvMushafBody)
        val text = body.text
        var spans = 0
        var widest = 0f
        if (text is Spanned) {
            for (s in text.getSpans(0, text.length, AyahSpan::class.java)) {
                spans++
                widest = maxOf(widest, body.paint.textSize)
            }
        }
        println("PAGE $name page=$page spans=$spans textSize=${body.paint.textSize} lines=${body.lineCount}")

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${w}x$h")
    }

    @Test
    fun thePageSmallAyahNumbers() = render("mushaf-page", 1, 1, 0)

    @Test
    fun thePageThreeDigitNumbers() = render("mushaf-page-3digit", 2, 100, 0)

    @Test
    fun thePageAtTheLargestSize() = render("mushaf-page-large", 2, 100, 8)
}
