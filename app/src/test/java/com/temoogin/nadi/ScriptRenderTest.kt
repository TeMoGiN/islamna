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

/** The same mushaf screen in both writing styles, from the real layout. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScriptRenderTest {

    private fun shot(name: String, script: String, page: Int) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranFont(QuranFonts.NEW)
        Prefs(app).setQuranScript(script)
        Prefs(app).setQuranStep(0)

        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val intent = Intent(app, MushafActivity::class.java)
            .putExtra(MushafActivity.EXTRA_PAGE, page)
        val controller = Robolectric.buildActivity(MushafActivity::class.java, intent).setup()
        val activity = controller.get()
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
        controller.pause().stop().destroy()
    }

    @Test fun uthmaniKahf() = shot("script-uthmani-kahf", QuranScripts.UTHMANI, 294)
    @Test fun indopakKahf() = shot("script-indopak-kahf", QuranScripts.INDOPAK, 294)
    @Test fun imlaeiKahf() = shot("script-imlaei-kahf", QuranScripts.IMLAEI, 294)
    @Test fun imlaeiFatiha() = shot("script-imlaei-fatiha", QuranScripts.IMLAEI, 1)
    @Test fun uthmaniFatiha() = shot("script-uthmani-fatiha", QuranScripts.UTHMANI, 1)
    @Test fun indopakFatiha() = shot("script-indopak-fatiha", QuranScripts.INDOPAK, 1)
}
