package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** One mushaf page in every offered face, so a missing glyph shows up as it will on the phone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PageFontRenderTest {

    private fun shot(name: String, font: String, script: String, page: Int) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranFont(font)
        Prefs(app).setQuranScript(script)
        Prefs(app).setQuranStep(0)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val intent = Intent(app, MushafActivity::class.java)
            .putExtra(MushafActivity.EXTRA_PAGE, page)
        val activity = Robolectric.buildActivity(MushafActivity::class.java, intent).setup().get()
        val root = activity.findViewById<View>(android.R.id.content)
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }
            .resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name")
        activity.finish()
    }

    @Test fun page594Amiri() = shot("p594-amiri-quran", QuranFonts.AMIRI, QuranScripts.UTHMANI, 594)
    @Test fun page594Scheherazade() = shot("p594-scheherazade", QuranFonts.SCHEHERAZADE, QuranScripts.UTHMANI, 594)
    @Test fun page594Noto() = shot("p594-noto", QuranFonts.NOTO, QuranScripts.UTHMANI, 594)
    @Test fun page594Lateef() = shot("p594-lateef", QuranFonts.LATEEF, QuranScripts.UTHMANI, 594)
    @Test fun page594Kfgqpc() = shot("p594-kfgqpc", QuranFonts.NEW, QuranScripts.UTHMANI, 594)
}
