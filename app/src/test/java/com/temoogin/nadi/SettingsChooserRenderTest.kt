package com.temoogin.nadi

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
import org.robolectric.shadows.ShadowDialog
import java.io.File

/**
 * The chooser dialogs themselves, as they open over the settings screen: a card
 * per option with a tick on the current one. A dialog is not part of a screen
 * render, so it needs its own.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsChooserRenderTest {

    private fun shoot(name: String, open: (androidx.appcompat.app.AppCompatActivity) -> Unit) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(true)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()

        open(activity)
        // The choosers are drawn by NadiDialog, which builds a plain Dialog rather
        // than an AlertDialog, so the AlertDialog shadow never sees them.
        val dialog = ShadowDialog.getLatestDialog()
            ?: error("no dialog opened for $name")
        val decor: View = dialog.window!!.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST)
        )
        decor.layout(0, 0, decor.measuredWidth, decor.measuredHeight)

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF101715.toInt())
        // the dim the system puts behind a dialog
        c.drawColor(0x99000000.toInt())
        c.save()
        c.translate(((w - decor.measuredWidth) / 2).toFloat(), ((h - decor.measuredHeight) / 2).toFloat())
        decor.draw(c)
        c.restore()

        File("/tmp/render-test").apply { mkdirs() }
            .resolve("chooser-$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("CHOOSER $name w=${decor.measuredWidth} h=${decor.measuredHeight}")
        dialog.dismiss()
        activity.finish()
    }

    @Test
    fun language() = shoot("language") { SettingsDialogs.language(it, false) { _ -> } }

    @Test
    fun clock() = shoot("clock") { SettingsDialogs.clock(it, false) { _ -> } }

    @Test
    fun script() = shoot("script") { SettingsDialogs.script(it, Prefs(it)) { } }

}
