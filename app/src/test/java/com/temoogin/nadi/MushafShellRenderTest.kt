package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.widget.ScrollView
import android.widget.TextView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The mushaf in the app's shell, drawn by the real layout at the largest font the
 * app allows, scrolled to the last line, so an inset that is too small would show.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MushafShellRenderTest {

    private fun pageText(): String {
        val ayahs = org.json.JSONArray(File("src/main/assets/quran/002.json").readText())
        val sb = StringBuilder()
        for (i in 0 until ayahs.length()) {
            sb.append(ayahs.getString(i))
            sb.append(" \u06DD")
            sb.append(TimeFormat.arabic(i + 1))
            sb.append(' ')
        }
        return sb.toString()
    }

    private fun draw(name: String, night: Boolean, sizeSp: Float = 24f) {
        val app = RuntimeEnvironment.getApplication()
        // Material components need the app's own theme to inflate.
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val view = LayoutInflater.from(ctx).inflate(R.layout.activity_mushaf, null)
        val body = view.findViewById<TextView>(R.id.tvMushafBody)
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        body.text = pageText()
        view.findViewById<TextView>(R.id.tvHeaderJuz).text = "الجزء ١"
        view.findViewById<TextView>(R.id.tvHeaderPage).text = "صفحة ٢"
        view.findViewById<TextView>(R.id.tvFooterJuz).text = "الجزء ١"
        view.findViewById<TextView>(R.id.tvFooterPage).text = "صفحة ٢"

        val d = ctx.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, w, h)

        val scroll = view.findViewById<ScrollView>(R.id.scrollPage)
        val bodyView = body
        scroll.scrollTo(0, (bodyView.height - scroll.height).coerceAtLeast(0))
        view.layout(0, 0, w, h)

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(if (night) 0xFF101715.toInt() else 0xFFFBF4E3.toInt())
        view.draw(c)
        val dir = File("/tmp/render-test").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

        // Does the text ever reach past its own box, into the frame?
        val box = IntArray(2).also { scroll.getLocationInWindow(it) }
        val bodyTop = IntArray(2).also { bodyView.getLocationInWindow(it) }
        println("SHELL $name scrollBox=${box[1]}..${box[1] + scroll.height} textBox=${bodyTop[1]}..${bodyTop[1] + bodyView.height} body=${bodyView.height} scrollH=${scroll.height}")
    }

    @Test
    fun mushafDay() = draw("mushaf-shell-day", false)

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
    fun mushafNight() = draw("mushaf-shell-night", true)

    /** The top of the new range, so he can judge whether it is big enough. */
    @Test
    fun mushafLargest() = draw("mushaf-largest", false, 44f)
}
