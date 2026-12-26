package com.temoogin.nadi

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

/** The restore confirmation, drawn on the backup screen, day and night. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BackupDialogRenderTest {

    private fun sample(): String = """
        {"app":"islamna","format":1,"saved":1,"prefs":{"prayer":{"fajr":{"t":"b","v":true}}}}
    """.trimIndent()

    private fun shoot(name: String, night: Boolean) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(night)
        val c = Robolectric.buildActivity(BackupActivity::class.java).setup()
        val a = c.get()
        a.askRestore(sample())
        val dialog = ShadowDialog.getLatestDialog()
        assertNotNull("no confirm dialog", dialog)
        assertTrue("dialog not showing", dialog.isShowing)
        val d = a.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        val root = a.window.decorView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(if (night) ScreenShot.NIGHT_PAPER else ScreenShot.DAY_PAPER)
        root.draw(canvas)
        val panel = dialog.window!!.decorView
        panel.measure(
            View.MeasureSpec.makeMeasureSpec((w * 0.92f).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST)
        )
        panel.layout(0, 0, panel.measuredWidth, panel.measuredHeight)
        val dx = ((w - panel.measuredWidth) / 2).toFloat()
        val dy = ((h - panel.measuredHeight) / 2).toFloat()
        canvas.save()
        canvas.translate(dx, dy)
        panel.draw(canvas)
        canvas.restore()
        File("/tmp/render-test").apply { mkdirs() }
            .resolve("$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        dialog.dismiss()
        c.pause().stop().destroy()
    }

    @Test fun day() = shoot("backup-confirm-day", false)
    @Test fun night() = shoot("backup-confirm-night", true)
}
