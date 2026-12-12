package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Page 7 in every face the picker offers, and at a size where the page overflows. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class P7FacesRenderTest {

    private fun shot(name: String, font: String, step: Int) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranFont(font)
        Prefs(app).setQuranScript(QuranScripts.UTHMANI)
        Prefs(app).setQuranStep(step)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val intent = Intent(app, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, 7)
        val activity = Robolectric.buildActivity(MushafActivity::class.java, intent).setup().get()
        val root = activity.findViewById<View>(android.R.id.content)
        val d = activity.resources.displayMetrics.density
        val w = (360 * d).toInt()
        val h = (800 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val tv = activity.findViewById<TextView>(R.id.tvMushafBody)
        println("SHOT $name padTop=${tv.paddingTop} scrollTop=${activity.findViewById<View>(R.id.scrollPage).top}")
        activity.finish()
    }

    @Test fun scheherazade() = shot("p7-scheherazade", QuranFonts.SCHEHERAZADE, 0)
    @Test fun noto() = shot("p7-noto", QuranFonts.NOTO, 0)
    @Test fun lateef() = shot("p7-lateef", QuranFonts.LATEEF, 0)
    @Test fun kfgqpc() = shot("p7-kfgqpc", QuranFonts.NEW, 0)
    @Test fun kfgqpcBig() = shot("p7-kfgqpc-step5", QuranFonts.NEW, 5)
}
