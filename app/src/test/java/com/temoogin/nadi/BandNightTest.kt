package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The surah band at night: as it is, and with a darker ground, same crop. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BandNightTest {

    @Test
    fun bandVariants() {
        val ctx = android.view.ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.Theme_Nadi)
        val d = ctx.resources.displayMetrics.density
        val w = (369 * d).toInt()          // the band's real width inside the page
        val h = (w * 150f / 1000f).toInt() // the vector's own aspect
        val gap = (14 * d).toInt()

        val bmp = Bitmap.createBitmap(w, h * 2 + gap, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF101715.toInt())

        val current = ContextCompat.getDrawable(ctx, R.drawable.tezhip_surah_band)!!
        current.setBounds(0, 0, w, h)
        current.draw(c)

        val soft = ContextCompat.getDrawable(ctx, R.drawable.tezhip_surah_band_soft)!!
        soft.setBounds(0, h + gap, w, h * 2 + gap)
        soft.draw(c)

        // the title as it sits on the band, so the choice is made on the real thing
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = ContextCompat.getColor(ctx, R.color.tezhip_ink_on_panel)
            textSize = 15f * d
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        c.drawText("الفاتحة", w / 2f, h / 2f - (paint.descent() + paint.ascent()) / 2f, paint)
        c.drawText("الفاتحة", w / 2f, h + gap + h / 2f - (paint.descent() + paint.ascent()) / 2f, paint)

        File("/tmp/render-test").apply { mkdirs() }.resolve("band-night-compare.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("BAND rendered ${w}x$h each")
    }
}
