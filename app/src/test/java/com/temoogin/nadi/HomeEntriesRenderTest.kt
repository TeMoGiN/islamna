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

/** The main screen with the wird and the qibla on it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeEntriesRenderTest {

    @Test
    fun theHomeScreenCarriesTheWirdAndTheQibla() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val view = LayoutInflater.from(ctx).inflate(R.layout.activity_main, null)
        view.findViewById<TextView>(R.id.tvNextLabel).text = ctx.getString(R.string.next_prayer)
        view.findViewById<TextView>(R.id.tvNextName).text = "العشاء"
        view.findViewById<TextView>(R.id.tvNextTime).text = "٦:٢٢ م"
        view.findViewById<TextView>(R.id.tvCountdown).text = "١ ساعة ١٠ دقيقة"
        // the label the screen sets for a five page wird with three read
        view.findViewById<TextView>(R.id.btnHomeWird).text =
            ctx.getString(R.string.wird_home, TimeFormat.arabic(3), TimeFormat.arabic(5))
        val d = ctx.resources.displayMetrics.density
        val w = (411 * d).toInt(); val h = (891 * d).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(0xFFFBF4E3.toInt()); view.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("home-entries.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT home-entries")
    }
}
