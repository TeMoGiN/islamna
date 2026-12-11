package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Every screen the app has, drawn from its real layout, for a side-by-side look. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreensRenderTest {

    private val screens = listOf(
        "settings" to R.layout.activity_settings,
        "quran" to R.layout.activity_quran,
        "sources" to R.layout.activity_sources,
        "more" to R.layout.activity_more,
        "adhkar" to R.layout.activity_adhkar,
        "ruqyah" to R.layout.activity_ruqyah
    )

    private fun drawAll(tag: String, night: Boolean) {
        val app = RuntimeEnvironment.getApplication()
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val d = ctx.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        for ((name, id) in screens) {
            val view = LayoutInflater.from(ctx).inflate(id, null)
            view.measure(
                View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
            )
            view.layout(0, 0, w, h)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawColor(if (night) 0xFF101715.toInt() else 0xFFFBF4E3.toInt())
            view.draw(c)
            File("/tmp/render-test").apply { mkdirs() }.resolve("screen-$name-$tag.png").outputStream()
                .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test
    fun day() = drawAll("day", false)

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
    fun night() = drawAll("night", true)
}
