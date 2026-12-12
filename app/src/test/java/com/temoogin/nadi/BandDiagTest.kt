package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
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

/** Each band on its own, so a missing name is caught before it reaches a page render. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BandDiagTest {

    private fun shoot(name: String, layout: Int, id: Int) {
        val app = RuntimeEnvironment.getApplication()
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val v = LayoutInflater.from(ctx).inflate(layout, null)
        val label = v.findViewById<TextView>(id)
        label.text = "سُورَةُ البَقَرَة"
        val w = ctx.resources.displayMetrics.widthPixels - 84
        v.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        v.layout(0, 0, w, v.measuredHeight)
        println("BAND $name h=${v.measuredHeight} labelH=${label.height} text=${label.text} w=${label.width}")
        val bmp = Bitmap.createBitmap(w, maxOf(v.measuredHeight, 1), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(0xFFFBF4E3.toInt()); v.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun cartouche() = shoot("band-alone-b", R.layout.view_surah_band_b, R.id.bandNameB)
    @Test fun rosettes() = shoot("band-alone-c", R.layout.view_surah_band_c, R.id.bandNameC)
    @Test fun greenPlate() = shoot("band-alone-d", R.layout.view_surah_band_d, R.id.bandNameD)
}
