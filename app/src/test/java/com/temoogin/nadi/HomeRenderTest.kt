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

/** The home layout as it really is, to check where the headings sit. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeRenderTest {

    private fun draw(name: String, night: Boolean) {
        val app = RuntimeEnvironment.getApplication()
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val view = LayoutInflater.from(ctx).inflate(R.layout.activity_main, null)
        view.findViewById<TextView>(R.id.tvNextLabel).text = ctx.getString(R.string.next_prayer)
        view.findViewById<TextView>(R.id.tvNextName).text = "العشاء"
        view.findViewById<TextView>(R.id.tvNextTime).text = "٦:٢٢ م"
        view.findViewById<TextView>(R.id.tvCountdown).text = "١ ساعة ١٠ دقيقة"
        val d = ctx.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, w, h)
        // find the section heading and report where its text actually sits
        val heading = findHeading(view, ctx.getString(R.string.today))
        if (heading != null) {
            val centred = heading.gravity and android.view.Gravity.CENTER_HORIZONTAL != 0
            val textWidth = heading.paint.measureText(heading.text.toString())
            val textCentre = if (centred) heading.left + heading.width / 2f
            else heading.left + heading.paddingLeft + textWidth / 2f
            println("HEADING '${heading.text}' gravity=${heading.gravity} centredAttr=$centred textCentre=$textCentre viewCentre=${heading.left + heading.width / 2f}")
        } else {
            println("HEADING not found")
        }
        // Draw the scrolling content itself, at full length, so the section heading
        // can be seen where it sits rather than below the fold.
        val scroll = findScroll(view)
        val content = (scroll as? android.view.ViewGroup)?.getChildAt(0)
        if (scroll != null && content != null && heading != null) {
            var y = 0
            var v: View = heading
            while (v !== content) {
                y += v.top
                v = v.parent as View
            }
            val tall = Bitmap.createBitmap(w, content.height, Bitmap.Config.ARGB_8888)
            val tc = Canvas(tall)
            tc.drawColor(if (night) 0xFF101715.toInt() else 0xFFFBF4E3.toInt())
            tc.save()
            tc.translate(scroll.left.toFloat(), 0f)
            content.draw(tc)
            tc.restore()
            val top = (y - 220).coerceAtLeast(0)
            val cropH = minOf(760, content.height - top)
            val crop = Bitmap.createBitmap(tall, 0, top, w, cropH)
            File("/tmp/render-test").apply { mkdirs() }.resolve("$name-heading.png").outputStream()
                .use { crop.compress(Bitmap.CompressFormat.PNG, 100, it) }
            println("HEADING content y=$y cropped at $top h=$cropH")
        }

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(if (night) 0xFF101715.toInt() else 0xFFFBF4E3.toInt())
        view.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        // where does the heading actually sit?
        val tv = view.findViewById<TextView>(R.id.tvNextLabel)
        println("HEADING next_label x=${tv.left}..${tv.right} gravity=${tv.gravity}")
    }

    private fun findHeading(v: View, text: String): TextView? {
        if (v is TextView && v.text.toString() == text) return v
        if (v is android.view.ViewGroup) {
            for (i in 0 until v.childCount) findHeading(v.getChildAt(i), text)?.let { return it }
        }
        return null
    }

    /** The scrolling container, whether it is a ScrollView or a NestedScrollView. */
    private fun findScroll(v: View): View? {
        if (v is android.widget.ScrollView) return v
        if (v is androidx.core.widget.NestedScrollView) return v
        if (v is android.view.ViewGroup) {
            for (i in 0 until v.childCount) findScroll(v.getChildAt(i))?.let { return it }
        }
        return null
    }

    private fun scrollBy(scroll: View, y: Int) {
        when (scroll) {
            is android.widget.ScrollView -> scroll.scrollTo(0, y)
            is androidx.core.widget.NestedScrollView -> scroll.scrollTo(0, y)
        }
    }

    @Test
    fun homeDay() = draw("home-day", false)

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
    fun homeNight() = draw("home-night", true)
}
