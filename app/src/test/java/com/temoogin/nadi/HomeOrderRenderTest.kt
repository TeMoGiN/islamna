package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.TextView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The main screen in its new order, and the side menu without the two rows. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeOrderRenderTest {

    private fun save(name: String, v: View, w: Int, h: Int) {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(0xFFFBF4E3.toInt()); v.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${w}x$h")
    }

    @Test
    fun theMainScreenInItsNewOrder() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val view = LayoutInflater.from(ctx).inflate(R.layout.activity_main, null)
        view.findViewById<TextView>(R.id.tvNextLabel).text = ctx.getString(R.string.next_prayer)
        view.findViewById<TextView>(R.id.tvNextName).text = "العشاء"
        view.findViewById<TextView>(R.id.tvNextTime).text = "٦:٢٢ م"
        view.findViewById<TextView>(R.id.tvCountdown).text = "١ ساعة ١٠ دقيقة"
        // Name only on the entry; the progress stays inside the wird screen.
        view.findViewById<TextView>(R.id.btnHomeWird).text = ctx.getString(R.string.wird_title)
        // اليوم's five prayers inside the card, computed for his city today, drawn by
        // the same code the app uses, with العشاء marked as the next one.
        val city = Prefs(app).city()
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(city.timeZone))
        val tzHours = java.util.TimeZone.getTimeZone(city.timeZone)
            .getOffset(cal.timeInMillis) / 3_600_000.0
        val times = PrayerMath.forDate(
            cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH),
            city.latitude, city.longitude, tzHours
        )
        TodayLine.fill(
            view.findViewById(R.id.rowTodayTimes), ctx, times, Prefs(app).hour24(), "isha",
            ctx.getColor(R.color.nadi_accent), ctx.getColor(R.color.nadi_text_secondary),
            { true }, null
        )
        view.findViewById<TextView>(R.id.tvHijri).text = Hijri.today(app, arabicDigits = true)
        val d = ctx.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, w, h)
        // The whole scroll content, so the order of the entries is what he sees.
        val scroll = view.findViewById<ScrollView>(android.R.id.content) ?: findScroll(view)
        val content = (scroll as? ViewGroup)?.getChildAt(0) ?: view
        content.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        content.layout(0, 0, w, content.measuredHeight)
        save("home-order", content, w, content.measuredHeight)
    }

    @Test
    fun theSideMenuWithoutThem() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val view = LayoutInflater.from(ctx).inflate(R.layout.activity_more, null)
        val d = ctx.resources.displayMetrics.density
        val w = (411 * d).toInt(); val h = (891 * d).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, w, h)
        save("more-menu", view, w, h)
    }

    private fun findScroll(v: View): View? {
        if (v is ScrollView) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) findScroll(v.getChildAt(i))?.let { return it }
        return null
    }
}
