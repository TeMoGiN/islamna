package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

/** The reminder setting as it is drawn now: the choices, and a field for any number. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReminderDialogRenderTest {

    @Test
    fun theReminderSetting() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        SettingsDialogs.reminder(activity, Prefs(app)) { }
        val dialog = ShadowDialog.getLatestDialog()
        assertNotNull("no reminder dialog", dialog)
        val decor = dialog!!.window!!.decorView
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((891 * d).toInt(), View.MeasureSpec.AT_MOST)
        )
        decor.layout(0, 0, w, decor.measuredHeight)
        val bmp = Bitmap.createBitmap(w, decor.measuredHeight, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(0x66000000); decor.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("reminder-dialog.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT reminder-dialog h=" + decor.measuredHeight)
        activity.finish()
    }
}
