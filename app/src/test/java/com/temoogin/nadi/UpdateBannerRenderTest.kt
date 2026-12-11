package com.temoogin.nadi

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The update strip as it really draws, in both themes, over the real home layout.
 * Not a mock: the view tree is inflated from activity_main.xml.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UpdateBannerRenderTest {

    private val version = "0.25.31"

    private fun context(night: Boolean): ContextThemeWrapper {
        // The theme comes from the configuration itself. Setting the app-wide
        // night mode here leaves a looper barrier behind that trips the other
        // render classes when they share this JVM.
        val app = RuntimeEnvironment.getApplication()
        val cfg = Configuration(app.resources.configuration)
        cfg.uiMode = (cfg.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
            (if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO)
        return ContextThemeWrapper(app.createConfigurationContext(cfg), R.style.Theme_Nadi)
    }

    private fun home(night: Boolean): Pair<View, ContextThemeWrapper> {
        val ctx = context(night)
        val view = LayoutInflater.from(ctx).inflate(R.layout.activity_main, null)
        view.findViewById<TextView>(R.id.tvNextName).text = "العشاء"
        view.findViewById<TextView>(R.id.tvNextTime).text = "٦:٢٢ م"
        view.findViewById<TextView>(R.id.tvCountdown).text = "١ ساعة ١٠ دقيقة"
        view.findViewById<TextView>(R.id.tvHijri).text = "٢٢ جمادى الآخرة ١٤٤٨ هـ"
        val banner = view.findViewById<LinearLayout>(R.id.updateBanner)
        view.findViewById<TextView>(R.id.tvUpdateVersion).text =
            ctx.getString(R.string.update_banner_body, version)
        banner.visibility = View.VISIBLE
        return view to ctx
    }

    private fun shot(name: String, night: Boolean) {
        val (view, ctx) = home(night)
        val d = ctx.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(if (night) 0xFF101715.toInt() else 0xFFFBF4E3.toInt())
        view.draw(c)
        val dir = File("/tmp/render-test").apply { mkdirs() }
        dir.resolve("$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${bmp.width}x${bmp.height}")
    }

    @Test
    fun day() = shot("update-banner-day", false)

    @Test
    fun night() = shot("update-banner-night", true)

    @Test
    fun hiddenUntilTheQuietCheckFindsOne() {
        val ctx = context(false)
        val view = LayoutInflater.from(ctx).inflate(R.layout.activity_main, null)
        assertEquals(View.GONE, view.findViewById<LinearLayout>(R.id.updateBanner).visibility)
    }
}
