package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Every screen at a large system font scale, drawn by its own activity. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BigFontRenderTest {

    private fun shoot(name: String, cls: Class<out AppCompatActivity>, intent: Intent? = null) {
        RuntimeEnvironment.setFontScale(1.5f)
        val controller = if (intent == null) Robolectric.buildActivity(cls).setup()
        else Robolectric.buildActivity(cls, intent).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val w = activity.resources.displayMetrics.widthPixels
        val h = activity.resources.displayMetrics.heightPixels
        val root = activity.findViewById<View>(android.R.id.content)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("BIGFONT $name scale=" + activity.resources.configuration.fontScale)
        controller.pause().stop().destroy()
    }

    @Test
    fun everyScreen() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        shoot("big15-home", MainActivity::class.java)
        val page = Mushaf.pageOf(app, 2, 1)
        shoot("big15-mushaf", MushafActivity::class.java,
            Intent(app, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, page))
        shoot("big15-adhkar", AdhkarActivity::class.java)
        shoot("big15-wird", WirdActivity::class.java)
        shoot("big15-qibla", QiblaActivity::class.java)
        shoot("big15-settings", SettingsActivity::class.java)
        shoot("big15-sources", SourcesActivity::class.java)
        shoot("big15-about", AboutActivity::class.java)
    }
}
