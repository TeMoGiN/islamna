package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.View
import android.widget.FrameLayout
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The home-screen widget as a launcher shows it: the real card view, inflated the way a
 * launcher inflates it (plain application context, no app theme), on a plain wallpaper.
 * The wallpaper is drawn here; the card is the app's own widget at Adel's card size.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-440dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetShareShotsTest {

    private val out = File("/tmp/render-test")
    private val cardW = 951
    private val cardH = 409

    private fun card(dark: Boolean): Bitmap {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        Prefs(app).setDark(dark)
        val state = WidgetData.read(app).copy(dark = dark)
        val ctx = app
        val d = ctx.resources.displayMetrics.density
        val host = FrameLayout(ctx)
        val view = PrayerWidgetProvider.build(
            ctx, state, (cardH / d).toInt(), (cardW / d).toInt()
        ).apply(ctx, host)
        host.layoutDirection = View.LAYOUT_DIRECTION_LTR
        view.measure(
            View.MeasureSpec.makeMeasureSpec(cardW, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(cardH, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, cardW, cardH)
        val bmp = Bitmap.createBitmap(cardW, cardH, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        return bmp
    }

    private fun wallpaper(c: Canvas, w: Int, h: Int, dark: Boolean) {
        val paint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                if (dark) intArrayOf(0xFF16241E.toInt(), 0xFF0C1512.toInt())
                else intArrayOf(0xFFE4EBE3.toInt(), 0xFFC9D8CD.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
    }

    private fun shot(name: String, w: Int, h: Int, dark: Boolean, cardScale: Float) {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        wallpaper(c, w, h, dark)
        val cardBitmap = card(dark)
        val dw = (cardBitmap.width * cardScale).toInt()
        val dh = (cardBitmap.height * cardScale).toInt()
        val scaled = Bitmap.createScaledBitmap(cardBitmap, dw, dh, true)
        c.drawBitmap(scaled, ((w - dw) / 2).toFloat(), ((h - dh) / 2).toFloat(), null)
        out.mkdirs()
        File(out, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${bmp.width}x${bmp.height} card=${dw}x${dh}")
    }

    @Test
    fun theWidgetOnAPlainWallpaper() {
        // full phone screen, the card at its own size, a little above centre
        for (dark in listOf(false, true)) {
            val suffix = if (dark) "night" else "day"
            val w = 1233
            val h = 2673
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            wallpaper(c, w, h, dark)
            val cardBitmap = card(dark)
            c.drawBitmap(
                cardBitmap,
                ((w - cardW) / 2).toFloat(),
                (h * 0.34f - cardH / 2).toFloat(),
                null
            )
            out.mkdirs()
            File(out, "widget-full-$suffix.png").outputStream()
                .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            println("SHOT widget-full-$suffix.png ${bmp.width}x${bmp.height}")
        }
    }

    @Test
    fun theWidgetAsASquare() {
        shot("widget-square-day.png", 1080, 1080, false, 0.95f)
        shot("widget-square-night.png", 1080, 1080, true, 0.95f)
    }
}
