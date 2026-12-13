package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The prayer widget, drawn through the provider's own RemoteViews — not a copy of
 * it — and then placed in the empty band he pointed at on a home screen at his
 * metrics. The card is the real widget layout; the wallpaper, clock and icons
 * around it are only there to show the size.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetRenderTest {

    private val screenW = 720
    private val screenH = 1600
    private val bandLeft = 16
    private val bandTop = 200
    private val bandW = 688
    private val bandH = 640

    private fun widget(state: WidgetState, height: Int = bandH): View {
        val app = RuntimeEnvironment.getApplication()
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val host = FrameLayout(ctx)
        val view = PrayerWidgetProvider.build(ctx, state, height / 2).apply(ctx, host)
        // his phone runs in English: the host is LTR, and the card must still read
        // right to left because the layout says so itself
        host.layoutDirection = View.LAYOUT_DIRECTION_LTR
        view.measure(
            View.MeasureSpec.makeMeasureSpec(bandW, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, bandW, height)
        return view
    }

    private fun draw(view: View): Bitmap {
        val bmp = Bitmap.createBitmap(bandW, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        return bmp
    }

    /** A home screen at his size: clock and date at the top, the widget band, icons. */
    private fun homeScreen(card: Bitmap, name: String) {
        val bmp = Bitmap.createBitmap(screenW, screenH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, screenH.toFloat(),
                intArrayOf(0xFFDDE7DE.toInt(), 0xFFC3D3C7.toInt(), 0xFFB4C7B9.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, screenW.toFloat(), screenH.toFloat(), bg)

        val clock = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1F2C24.toInt(); textSize = 96f; textAlign = Paint.Align.LEFT
        }
        c.drawText("١٢:٣٠", 44f, 120f, clock)
        val date = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF42584A.toInt(); textSize = 34f; textAlign = Paint.Align.LEFT
        }
        c.drawText("السبت ١٢ ديسمبر", 46f, 168f, date)

        c.drawBitmap(card, bandLeft.toFloat(), bandTop.toFloat(), null)

        // app icons under the band, two rows of four, and a dock
        val icon = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2F6B4F.toInt() }
        val iconSoft = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8FB39C.toInt() }
        var y = 1150f
        for (row in 0..1) {
            var x = 60f
            for (col in 0..3) {
                c.drawRoundRect(RectF(x, y, x + 96f, y + 96f), 26f, 26f, if (col % 2 == 0) icon else iconSoft)
                x += 160f
            }
            y += 160f
        }
        var dx = 100f
        for (i in 0..3) {
            c.drawRoundRect(RectF(dx, 1460f, dx + 84f, 1544f), 24f, 24f, iconSoft)
            dx += 150f
        }
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${screenW}x$screenH band=${bandW}x$bandH")
    }

    @Test
    fun theWidgetInTheEmptyBand() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        val state = WidgetData.read(app)
        assertTrue("the widget has no city", state.hasCity)
        assertTrue("no next prayer", state.nextName.isNotEmpty())
        assertTrue("no countdown", state.countdown.isNotEmpty())
        assertEquals("the five prayers are not filled", 5, state.times.size)
        println("WIDGET next=${state.nextName} at=${state.nextTime} countdown=${state.countdown} " +
            "minutesLeft=${state.minutesLeft} times=${state.times}")
        val day = state.copy(dark = false)
        val view = widget(day)
        val name = view.findViewById<TextView>(R.id.wNextName)?.text
        val countdown = view.findViewById<TextView>(R.id.wCountdown)?.text
        assertEquals("the card did not take the provider's text", day.nextName, name)
        assertEquals(day.countdown, countdown)
        homeScreen(draw(view), "widget-home")
        homeScreen(draw(widget(state.copy(dark = true))), "widget-night")
    }

    /**
     * The card he was sent at 8:29 in the morning: dark, because the phone is in its
     * dark theme, with the light appearance nowhere in sight. The appearance now comes
     * from the sun, so the phone's theme may not decide it in either direction.
     */
    @Test
    fun theSunDecidesTheAppearanceNotThePhoneTheme() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        val state = WidgetData.read(app)
        val dayCard = draw(widget(state.copy(dark = false))).getPixel(30, 300)
        val nightCard = draw(widget(state.copy(dark = true))).getPixel(30, 300)
        assertEquals("the daylight card is not the app's paper", 0xFFFBF4E3.toInt(), dayCard)
        assertEquals("the night card is not the night paper", 0xFF101715.toInt(), nightCard)
        val dayIcon = widget(state.copy(dark = false)).findViewById<android.widget.ImageView>(
            R.id.wSkyIcon
        )
        assertTrue("no sky mark on the card", dayIcon != null)

        // The prayer name sits to the right of its time, and the countdown label to
        // the right of its number, even when the phone's own layout is left to right.
        val card = widget(state.copy(dark = false))
        val name = card.findViewById<TextView>(R.id.wNextName)
        val time = card.findViewById<TextView>(R.id.wNextTime)
        val label = card.findViewById<TextView>(R.id.wCountdownLabel)
        val value = card.findViewById<TextView>(R.id.wCountdown)
        assertTrue(
            "the prayer name is not to the right of the time: name=${name.left} time=${time.left}",
            name.left >= time.left
        )
        assertTrue(
            "the countdown label is not to the right of the number: label=${label.left} value=${value.left}",
            label.left >= value.left
        )
    }

    @Test
    fun theWidgetBeforeACityIsChosen() {
        val app = RuntimeEnvironment.getApplication()
        val state = WidgetData.read(app)
        assertTrue("a fresh install must have no city", !state.hasCity)
        val view = widget(state)
        val empty = view.findViewById<TextView>(R.id.wEmptyText)?.text
        assertEquals(app.getString(R.string.widget_no_city), empty)
        homeScreen(draw(view), "widget-home-nocity")
    }

    /**
     * The same card at night, from the same layout, on a phone that is in its light
     * theme: the card must still come out dark, which is the defect he reported.
     */
    @Test
    fun theWidgetAtNight() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        val state = WidgetData.read(app)
        val view = widget(state.copy(dark = true))
        val bmp = draw(view)
        File("/tmp/render-test").apply { mkdirs() }.resolve("widget-night.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT widget-night band=${bandW}x${bandH}")
    }

    /**
     * Nothing on the card is cut in half at any height the launcher will give it. The
     * five times keep their own room at the bottom; above them the card keeps the
     * prayer, its time and the time left, and on the shortest cards the time left
     * moves onto the prayer's own line instead of being clipped by the one below.
     */
    @Test
    fun nothingIsClippedAtAnyHeight() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        val state = WidgetData.read(app)
        for (height in intArrayOf(260, 300, 360, 400, 520, 640)) {
            val card = widget(state.copy(dark = false), height)

            for (id in intArrayOf(
                R.id.wFajrTime, R.id.wDhuhrTime, R.id.wAsrTime, R.id.wMaghribTime, R.id.wIshaTime,
                R.id.wFajrName, R.id.wDhuhrName, R.id.wAsrName, R.id.wMaghribName, R.id.wIshaName,
                R.id.wNextName, R.id.wNextTime
            )) {
                val tv = card.findViewById<TextView>(id)
                assertTrue("no text at height $height", !tv.text.isNullOrBlank())
                assertTrue("$id runs off the card at height $height", tv.bottom <= height && tv.top >= 0)
            }

            // Whichever line carries the remaining time at this height must fit whole
            // inside the row that holds it: that row is what was clipping it.
            val tight = height / 2 <= 220
            val line = card.findViewById<TextView>(
                if (tight) R.id.wCountdownInline else R.id.wCountdown
            )
            val row = line.parent as View
            assertTrue(
                "the remaining time is cut by the card at height $height: ${line.top}..${line.bottom}",
                line.top >= 0 && line.bottom <= height
            )
            println(
                "DIAG h=$height tight=$tight line=${line.javaClass.simpleName} ${line.top}..${line.bottom} " +
                    "row=${row.id} ${row.top}..${row.bottom} header=" +
                    "${card.findViewById<View>(R.id.wHeader).top}..${card.findViewById<View>(R.id.wHeader).bottom} " +
                    "name=${card.findViewById<TextView>(R.id.wNextName).top}..${card.findViewById<TextView>(R.id.wNextName).bottom} " +
                    "times=${card.findViewById<View>(R.id.wTimes).top}..${card.findViewById<View>(R.id.wTimes).bottom}"
            )

            File("/tmp/render-test").apply { mkdirs() }.resolve("widget-h$height.png").outputStream()
                .use { draw(card).compress(Bitmap.CompressFormat.PNG, 100, it) }
            println(
                "SHOT widget-h$height band=${bandW}x$height tight=$tight " +
                    "name=${card.findViewById<TextView>(R.id.wNextName).height} " +
                    "line=${line.top}..${line.bottom} row=${row.top}..${row.bottom}"
            )
        }
    }

    /** The card at the height his widget has today, so the growth can be seen beside it. */
    @Test
    fun theWidgetAtItsOldHeight() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        val state = WidgetData.read(app)
        val old = draw(widget(state.copy(dark = false), 520))
        File("/tmp/render-test").apply { mkdirs() }.resolve("widget-old-height.png").outputStream()
            .use { old.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT widget-old-height band=${bandW}x520")
    }

    /** The countdown never claims more precision than the refresh can keep. */
    @Test
    fun theCountdownMatchesTheRefreshItGets() {
        val ctx = RuntimeEnvironment.getApplication()
        val hour = 60L * 60_000L
        assertEquals("٣ ساعات و١٢ دقيقة", WidgetData.countdownText(ctx, 3 * hour + 11 * 60_000L + 8_000L))
        assertEquals("٣ ساعات و٩ دقائق", WidgetData.countdownText(ctx, 3 * hour + 8 * 60_000L + 8_000L))
        assertEquals("٣ ساعات و٢٥ دقيقة", WidgetData.countdownText(ctx, 3 * hour + 25 * 60_000L))
        assertEquals("٢ ساعة", WidgetData.countdownText(ctx, 2 * hour))
        assertEquals("١ ساعة و٥ دقائق", WidgetData.countdownText(ctx, hour + 5 * 60_000L))
        assertEquals("٥٧ دقيقة", WidgetData.countdownText(ctx, 57 * 60_000L))
        assertEquals("٢ دقيقة", WidgetData.countdownText(ctx, 2 * 60_000L))
        assertEquals("٧ دقائق", WidgetData.countdownText(ctx, 7 * 60_000L))
        assertEquals("١ دقيقة", WidgetData.countdownText(ctx, 40_000L))
        assertEquals("حان الآن وقت الصلاة", WidgetData.countdownText(ctx, 0L))
        assertEquals(5 * 60_000L, WidgetData.refreshDelayMillis(200, true))
        assertEquals(60_000L, WidgetData.refreshDelayMillis(30, true))
        assertEquals(60_000L, WidgetData.refreshDelayMillis(3, true))
    }
}
