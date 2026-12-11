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

/** Inflates the real About layout and draws it, to check the three lines fit. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AboutRenderTest {

    private fun draw(name: String) {
        val ctx = RuntimeEnvironment.getApplication()
        val view = LayoutInflater.from(ctx).inflate(R.layout.activity_about, null)
        // the same source the screen itself uses: the installed package's version
        val version = runCatching {
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
        }.getOrNull().orEmpty()
        view.findViewById<TextView>(R.id.tvVersion).text = ctx.getString(R.string.about_version, version)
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
        c.drawColor(if (name.endsWith("night")) 0xFF101715.toInt() else 0xFFFBF4E3.toInt())
        view.draw(c)
        val dir = File("/tmp/render-test").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        for (id in listOf(R.id.tvDedication, R.id.tvCredit, R.id.tvSignature, R.id.tvVersion)) {
            val tv = view.findViewById<TextView>(id)
            println("VIEW $name ${ctx.resources.getResourceEntryName(id)} y=${tv.top}..${tv.bottom} text=${tv.text}")
        }
    }

    @Test
    fun aboutDay() = draw("about-day")

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
    fun aboutNight() = draw("about-night")
}
