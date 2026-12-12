package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlertDialog
import java.io.File

/** The moment the tenth page of a ten page wird is reached. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WirdDoneRenderTest {

    private fun save(name: String, v: View, w: Int, h: Int) {
        v.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        v.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(0xFFFBF4E3.toInt()); v.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name")
    }

    @Test
    fun theCompletionMessage() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranFont(QuranFonts.NEW)
        Prefs(app).setQuranScript(QuranScripts.UTHMANI)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        // nine pages already read today, a ten page wird: page ten finishes it
        Wird.setTarget(app, 10)
        for (p in 1..9) Wird.record(app, p)
        val a = Robolectric.buildActivity(
            MushafActivity::class.java,
            Intent(app, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, 10)
        ).setup().get()
        val dialog = ShadowAlertDialog.getLatestAlertDialog()
        assertNotNull("no completion dialog", dialog)
        println("DIALOG " + ShadowAlertDialog.getLatestAlertDialog()?.let { shadowOf(it).title })
        val decor = dialog!!.window!!.decorView
        val d = a.resources.displayMetrics.density
        val w = (411 * d).toInt()
        // A dialog is as tall as its content: measure it that way, not at screen size.
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((891 * d).toInt(), View.MeasureSpec.AT_MOST)
        )
        decor.layout(0, 0, w, decor.measuredHeight)
        val bmp = Bitmap.createBitmap(w, decor.measuredHeight, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(0x66000000); decor.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("wird-done-dialog.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT wird-done-dialog h=" + decor.measuredHeight)
        a.finish()
    }
}
