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

/** Page 11 with his mark and the resume chip, as the phone draws it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ChipsRenderTest {

    private fun shot(name: String, turn: Boolean) {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setDark(false)
        prefs.setQuranFont(QuranFonts.NEW)
        prefs.setQuranScript(QuranScripts.UTHMANI)
        prefs.setQuranStep(0)
        for (m in prefs.pageMarks()) prefs.togglePageMark(m)
        prefs.setLastPage(9)
        prefs.togglePageMark(9)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val intent = Intent(app, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, 11)
        val a = Robolectric.buildActivity(MushafActivity::class.java, intent).setup().get()
        a.findViewById<android.widget.TextView>(R.id.btnPageMark).performClick()
        if (turn) a.findViewById<View>(R.id.btnNextPage).performClick()
        val root = a.findViewById<View>(android.R.id.content)
        val d = a.resources.displayMetrics.density
        val w = (411 * d).toInt(); val h = (891 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(0xFFFBF4E3.toInt()); root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name")
        a.finish()
    }

    @Test fun page11WithChips() = shot("p11-chips", turn = false)
    @Test fun page11AfterTurn() = shot("p11-after-turn", turn = true)
}
