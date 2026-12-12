package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The face and style chips at the top of both reading screens. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReadingToolsRenderTest {

    private fun shoot(name: String, activity: AppCompatActivity) {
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
    }

    private fun setUp(prefs: Prefs) {
        prefs.setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
    }

    @Test
    fun mushafTop() {
        val app = RuntimeEnvironment.getApplication()
        setUp(Prefs(app))
        // page 300 is a full page: if the new row pushed the page, the last line
        // would fall outside the frame here
        val intent = Intent(app, MushafActivity::class.java)
            .putExtra(MushafActivity.EXTRA_PAGE, 300)
        val activity = Robolectric.buildActivity(MushafActivity::class.java, intent).setup().get()
        shoot("tools-mushaf-300", activity)
        activity.finish()
    }

    @Test
    fun adhkarTop() {
        val app = RuntimeEnvironment.getApplication()
        setUp(Prefs(app))
        val intent = Intent(app, AdhkarActivity::class.java)
            .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING)
        val activity = Robolectric.buildActivity(AdhkarActivity::class.java, intent).setup().get()
        shoot("tools-adhkar", activity)
        activity.finish()
    }

    @Test
    fun aboutWithMio() {
        val app = RuntimeEnvironment.getApplication()
        setUp(Prefs(app))
        val activity = Robolectric.buildActivity(AboutActivity::class.java).setup().get()
        shoot("about-mio-back", activity)
        activity.finish()
    }
}
