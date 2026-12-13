package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The home screen with the update notice showing, at the real size. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UpdateBannerRenderTest {

    private fun draw(name: String, withBanner: Boolean, progress: Int? = null, handoff: Boolean = false) {
        val app = RuntimeEnvironment.getApplication()
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val view = LayoutInflater.from(ctx).inflate(R.layout.activity_main, null)
        view.findViewById<TextView>(R.id.tvNextLabel).text = ctx.getString(R.string.next_prayer)
        view.findViewById<TextView>(R.id.tvNextName).text = "العشاء"
        view.findViewById<TextView>(R.id.tvNextTime).text = "٦:٢٢ م"
        view.findViewById<TextView>(R.id.tvCountdown).text = "١ ساعة ١٠ دقيقة"
        val banner = view.findViewById<TextView>(R.id.updateBanner)
        if (withBanner) {
            // The version on the banner is never a constant in the app: it is the tag
            // the release feed answered with. Here it is the installed version, read
            // from the package, so no number on this render is made up.
            val shown = app.packageManager.getPackageInfo(app.packageName, 0).versionName
            banner.text = if (handoff) ctx.getString(R.string.update_handoff)
            else if (progress == null) ctx.getString(R.string.update_banner_body, shown)
            else ctx.getString(R.string.update_dl_inline, com.temoogin.nadi.TimeFormat.arabic(progress))
            banner.visibility = View.VISIBLE
        }
        val d = ctx.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, w, h)
        println("BANNER $name visible=${banner.visibility == View.VISIBLE} height=${banner.height} text=${banner.text}")
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        File("/tmp/render-test").mkdirs()
        File("/tmp/render-test/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun withNotice() = draw("update-notice-home", true)

    @Test
    fun withoutNotice() = draw("update-notice-home-off", false)

    /** The banner while the update file is downloading: same line, with the percentage. */
    @Test
    fun whileDownloading() = draw("update-download-home", true, 42)

    /** The banner once Android's installer takes over. */
    @Test
    fun handedOff() = draw("update-handoff-home", true, null, true)
}
