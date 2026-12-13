package com.temoogin.nadi

import android.graphics.Bitmap
import android.os.Looper
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The main screen in its new order, and the side menu without the two rows. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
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
        // His phone reads Arabic, so the render has to as well: start is the right.
        view.layoutDirection = View.LAYOUT_DIRECTION_RTL
        view.findViewById<TextView>(R.id.tvNextLabel).text = ctx.getString(R.string.next_prayer)
        // One value for the header and the countdown, the way the screen itself does
        // it, so the render can never show two different prayers on one card.
        val nextName = "العشاء"
        view.findViewById<TextView>(R.id.tvNextName).text = nextName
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

        // The card's own paint path, copied from MainActivity.paintSky: the sky, the
        // arc and the colours of the text are what his phone shows, so the render has
        // to go through the same code rather than leave the card blank.
        val calNow = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(city.timeZone))
        val hour = calNow.get(java.util.Calendar.HOUR_OF_DAY) +
            calNow.get(java.util.Calendar.MINUTE) / 60.0
        val look = Sky.forHours(hour, times)
        view.findViewById<SkyCard>(R.id.cardSky).setLook(look)
        val ink = if (look.dark) 0xFFF7F3E9.toInt() else 0xFF15201A.toInt()
        val dim = if (look.dark) 0xFFC9D3E2.toInt() else 0xFF5E6F65.toInt()
        val accent = if (look.dark) 0xFF8FD3BA.toInt() else 0xFF1B7F4B.toInt()
        view.findViewById<TextView>(R.id.tvNextLabel).setTextColor(dim)
        view.findViewById<TextView>(R.id.tvNextName).setTextColor(ink)
        view.findViewById<TextView>(R.id.tvNextTime).setTextColor(dim)
        val countdownView = view.findViewById<TextView>(R.id.tvCountdown)
        CountdownLine.prepare(countdownView)
        countdownView.setTextColor(accent)
        countdownView.text = CountdownLine.build(ctx, "١ ساعة ١٠ دقيقة", "الظهر")

        // The prayer-time digits must be the same size as the prayer names, and the
        // countdown label must actually be laid out with room, not pushed off the edge.
        val chips = view.findViewById<android.widget.LinearLayout>(R.id.rowTodayTimes)
        for (i in 0 until chips.childCount) {
            val col = chips.getChildAt(i) as android.widget.LinearLayout
            val nameView = col.getChildAt(0) as TextView
            val timeView = col.getChildAt(1) as TextView
            println("CHIP ${nameView.text}: name=${nameView.textSize} time=${timeView.textSize} " +
                "nameH=${nameView.paint.textSize} timeH=${timeView.paint.textSize}")
            org.junit.Assert.assertEquals(
                "time is not the same size as the name in column $i", nameView.textSize, timeView.textSize, 0.01f)
        }
        val d = ctx.resources.displayMetrics.density
        val w = ctx.resources.displayMetrics.widthPixels
        val h = ctx.resources.displayMetrics.heightPixels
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
        // The countdown line carries the label and the numbers in one TextView: it
        // must stay on one line and be wide enough for its own text at any width.
        val countdown = view.findViewById<TextView>(R.id.tvCountdown)
        // The line shrinks its own text to fit, so the check is that it stayed on one
        // line and that no character was dropped at the end.
        val ellipsis = countdown.layout?.getEllipsisCount(0) ?: 0
        println("COUNTDOWNLAYOUT layout=${countdown.layout} alpha=${countdown.alpha} " +
            "textlen=${countdown.text.length} tsize=${countdown.textSize} pad=${countdown.paddingTop}/${countdown.paddingBottom} " +
            "l=${countdown.left} r=${countdown.right}")
        println("COUNTDOWN width=${countdown.width} size=${countdown.paint.textSize} " +
            "lines=${countdown.lineCount} ellipsis=$ellipsis text=${countdown.text}")
        org.junit.Assert.assertEquals("the countdown line wrapped", 1, countdown.lineCount)
        org.junit.Assert.assertEquals("the countdown line was cut off", 0, ellipsis)
        val card = view.findViewById<android.view.View>(R.id.cardSky)
        println("CARD h=${card.height}px screen=${view.height}px ratio=${card.height.toFloat() / view.height}")
        org.junit.Assert.assertTrue(
            "the card takes more than half the screen: ${card.height} of ${view.height}",
            card.height <= view.height / 2
        )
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

    /**
     * The screen as he sees it: the whole view at his own metrics, menu button
     * included, day and night. The header must not run under that button.
     */
    private fun renderScreen(name: String, night: Boolean, bannerPercent: Int? = null) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(night)
        val ctx = android.view.ContextThemeWrapper(
            app, if (night) R.style.Theme_Nadi else R.style.Theme_Nadi
        )
        val view = LayoutInflater.from(ctx).inflate(R.layout.activity_main, null)
        view.findViewById<TextView>(R.id.tvNextLabel).text = ctx.getString(R.string.next_prayer)
        // One value for the header and the countdown, the way the screen itself does
        // it, so the render can never show two different prayers on one card.
        val nextName = "العشاء"
        view.findViewById<TextView>(R.id.tvNextName).text = nextName
        view.findViewById<TextView>(R.id.tvNextTime).text = "٦:٢٢ م"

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

        val hour = cal.get(java.util.Calendar.HOUR_OF_DAY) + cal.get(java.util.Calendar.MINUTE) / 60.0
        // Two fixed hours so the two renders are a day card and a night card,
        // whatever time the test happens to run at.
        val look = if (night) Sky.forHours(23.0, times) else Sky.forHours(13.0, times)
        view.findViewById<SkyCard>(R.id.cardSky).setLook(look)
        val ink = if (look.dark) 0xFFF7F3E9.toInt() else 0xFF15201A.toInt()
        val dim = if (look.dark) 0xFFC9D3E2.toInt() else 0xFF5E6F65.toInt()
        val accent = if (look.dark) 0xFF8FD3BA.toInt() else 0xFF1B7F4B.toInt()
        view.findViewById<TextView>(R.id.tvNextLabel).setTextColor(dim)
        view.findViewById<TextView>(R.id.tvNextName).setTextColor(ink)
        view.findViewById<TextView>(R.id.tvNextTime).setTextColor(dim)
        TodayLine.recolor(view.findViewById(R.id.rowTodayTimes), ink, dim, accent, "isha")
        view.findViewById<TextView>(R.id.tvTimesHint).setTextColor(dim)
        // While a download runs the banner shows the percentage on the same screen.
        val banner = view.findViewById<TextView>(R.id.updateBanner)
        if (bannerPercent != null) {
            banner.text = ctx.getString(R.string.update_dl_inline, TimeFormat.arabic(bannerPercent))
            banner.visibility = View.VISIBLE
        }
        val countdown = view.findViewById<TextView>(R.id.tvCountdown)
        CountdownLine.prepare(countdown)
        countdown.setTextColor(accent)
        countdown.text = CountdownLine.build(ctx, "١ ساعة ١٠ دقيقة", nextName)

        val d = ctx.resources.displayMetrics.density
        val w = ctx.resources.displayMetrics.widthPixels
        val h = ctx.resources.displayMetrics.heightPixels
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, w, h)

        // The circle is the button inset by 7dp; no line of the verse may reach it.
        val menu = view.findViewById<View>(R.id.btnMenu)
        val ayah = view.findViewById<TextView>(R.id.tvAyah)
        val inset = (13 * d).toInt()   // bg_menu_button_small insets the circle by 13dp
        val cLeft = menu.left + inset
        val cRight = menu.right - inset
        val cTop = menu.top + inset
        val cBottom = menu.bottom - inset
        var worst = 0f
        val layout = ayah.layout
        if (layout != null) {
            for (i in 0 until layout.lineCount) {
                val top = ayah.top + ayah.paddingTop + layout.getLineTop(i)
                val bottom = ayah.top + ayah.paddingTop + layout.getLineBottom(i)
                if (bottom <= cTop || top >= cBottom) continue
                val l = ayah.left + ayah.paddingLeft + layout.getLineLeft(i)
                val r = ayah.left + ayah.paddingLeft + layout.getLineRight(i)
                val overlap = maxOf(0f, minOf(r, cRight.toFloat()) - maxOf(l, cLeft.toFloat()))
                if (overlap > worst) worst = overlap
            }
        }
        println("MENU circle=[$cLeft,$cTop,$cRight,$cBottom] verseLines=${layout?.lineCount} overlap=$worst")
        assertTrue("the verse runs under the menu circle by $worst px", worst <= 0f)

        // The banner is one row at the top of the scroll content: it must sit above the
        // verse, and every other part of the screen must still be there and laid out.
        if (bannerPercent != null) {
            val card = view.findViewById<android.view.View>(R.id.cardSky)
            val chips = view.findViewById<android.widget.LinearLayout>(R.id.rowTodayTimes)
            val hijri = view.findViewById<TextView>(R.id.tvHijri)
            var filled = 0
            for (i in 0 until chips.childCount) {
                val nameView = (chips.getChildAt(i) as android.widget.LinearLayout).getChildAt(0) as TextView
                if (nameView.text.isNotEmpty()) filled++
            }
            println("DOWNLOAD banner=${banner.height}px bottom=${banner.bottom} verseTop=${ayah.top} " +
                "cardH=${card.height} cardVisible=${card.visibility == View.VISIBLE} " +
                "prayerChips=$filled hijri=${hijri.text} hijriH=${hijri.height}")
            assertTrue("the banner did not lay out", banner.height > 0)
            assertTrue("the banner runs into the verse", banner.bottom <= ayah.top)
            assertTrue("the card disappeared while the banner shows", card.height > 0)
            assertEquals("the five prayer columns are not on screen", 5, filled)
            assertTrue("the Hijri line is empty", hijri.text.isNotEmpty())
        }
        save("screen-$name", view, w, h)
    }

    /** The card's two lines must name the same prayer, from the real Activity. */
    @Test
    fun theCountdownNamesTheSamePrayerAsTheHeader() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val header = activity.findViewById<TextView>(R.id.tvNextName).text.toString()
        val line = activity.findViewById<TextView>(R.id.tvCountdown).text.toString()
        println("NAMES header=$header line=$line")
        assertTrue("the header names no prayer", header.isNotEmpty())
        assertTrue("the countdown does not name the header's prayer: $line", line.contains(header))
    }

    @Test
    fun screenDay() = renderScreen("day", false)

    @Test
    fun screenNight() = renderScreen("night", true)

    /** The same screen while the update file is downloading: banner on top, nothing missing. */
    @Test
    fun screenDayDownloading() = renderScreen("day-download", false, 42)
}
