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
    private val bandH = 440

    private fun widget(state: WidgetState): View {
        val app = RuntimeEnvironment.getApplication()
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val host = FrameLayout(ctx)
        val view = PrayerWidgetProvider.build(ctx, state).apply(ctx, host)
        view.layoutDirection = View.LAYOUT_DIRECTION_RTL
        view.measure(
            View.MeasureSpec.makeMeasureSpec(bandW, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(bandH, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, bandW, bandH)
        return view
    }

    private fun draw(view: View): Bitmap {
        val bmp = Bitmap.createBitmap(bandW, bandH, Bitmap.Config.ARGB_8888)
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
        val view = widget(state)
        val name = view.findViewById<TextView>(R.id.wNextName)?.text
        val countdown = view.findViewById<TextView>(R.id.wCountdown)?.text
        assertEquals("the card did not take the provider's text", state.nextName, name)
        assertEquals(state.countdown, countdown)
        homeScreen(draw(view), "widget-home")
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

    /** The same card at night, at the same size, from the same layout. */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-night-xhdpi")
    fun theWidgetAtNight() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        val state = WidgetData.read(app)
        val view = widget(state)
        val bmp = draw(view)
        File("/tmp/render-test").apply { mkdirs() }.resolve("widget-night.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT widget-night band=${bandW}x${bandH}")
    }

    /** The countdown never claims more precision than the refresh can keep. */
    @Test
    fun theCountdownMatchesTheRefreshItGets() {
        val ctx = RuntimeEnvironment.getApplication()
        val hour = 60L * 60_000L
        assertEquals("٣ ساعات", WidgetData.countdownText(ctx, 3 * hour + 12 * 60_000L))
        assertEquals("٥٥ دقيقة", WidgetData.countdownText(ctx, 57 * 60_000L))
        assertEquals("٧ دقيقة", WidgetData.countdownText(ctx, 7 * 60_000L))
        assertEquals("دقيقة", WidgetData.countdownText(ctx, 40_000L))
        assertEquals("حان الآن وقت الصلاة", WidgetData.countdownText(ctx, 0L))
        assertEquals(15 * 60_000L, WidgetData.refreshDelayMillis(200, true))
        assertEquals(5 * 60_000L, WidgetData.refreshDelayMillis(30, true))
        assertEquals(60_000L, WidgetData.refreshDelayMillis(3, true))
    }
}
