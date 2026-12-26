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
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-440dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetRenderTest {

    // His phone's own card, measured from his screenshot: 951x409 pixels, ratio 2.325.
    // At 440 dpi that is 345.8 x 148.7 dp, which is what the launcher gives the widget.
    private val screenW = 1130
    private val screenH = 2450
    private val bandLeft = 90
    private val bandTop = 300
    private val bandW = 951
    private val bandH = 409

    private fun widget(state: WidgetState, height: Int = bandH): View {
        val app = RuntimeEnvironment.getApplication()
        // The launcher inflates the card, not the app: the render is inflated the same
        // way, with the plain application context, or it borrows the app theme's bold
        // and shadow and shows a card bolder than the one on his phone.
        val ctx = app
        val host = FrameLayout(ctx)
        val d = ctx.resources.displayMetrics.density
        val view = PrayerWidgetProvider.build(
            ctx, state,
            (height / d).toInt(),
            (bandW / d).toInt()
        ).apply(ctx, host)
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
    private fun homeScreen(card: Bitmap, name: String, darkWall: Boolean = false) {
        val bmp = Bitmap.createBitmap(screenW, screenH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, screenH.toFloat(),
                if (darkWall) intArrayOf(0xFF12201A.toInt(), 0xFF0B1410.toInt(), 0xFF17281F.toInt())
                else intArrayOf(0xFFDDE7DE.toInt(), 0xFFC3D3C7.toInt(), 0xFFB4C7B9.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, screenW.toFloat(), screenH.toFloat(), bg)

        val clock = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkWall) 0xFFF2EFE2.toInt() else 0xFF1F2C24.toInt()
            textSize = 96f; textAlign = Paint.Align.LEFT
        }
        c.drawText("١٢:٣٠", 44f, 120f, clock)
        val date = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkWall) 0xFFA9B8AE.toInt() else 0xFF42584A.toInt()
            textSize = 34f; textAlign = Paint.Align.LEFT
        }
        c.drawText("السبت ١٢ ديسمبر", 46f, 168f, date)

        c.drawBitmap(card, bandLeft.toFloat(), bandTop.toFloat(), null)

        // app icons under the band, two rows of four, and a dock
        val icon = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkWall) 0xFF2A5540.toInt() else 0xFF2F6B4F.toInt()
        }
        val iconSoft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkWall) 0xFF3C6350.toInt() else 0xFF8FB39C.toInt()
        }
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
     * He set the app to its daylight theme and the card came up dark after sunset: the
     * card was reading the hour, not his choice. It now wears the app's own theme.
     */
    @Test
    fun theCardWearsTheThemeChosenInTheApp() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        val prefs = Prefs(app)
        prefs.setDark(false)
        val dayState = WidgetData.read(app)
        assertTrue("a daylight app must give a daylight card", !dayState.dark)
        prefs.setDark(true)
        val nightState = WidgetData.read(app)
        assertTrue("a night app must give a night card", nightState.dark)

        val dayShot = draw(widget(dayState))
        val nightShot = draw(widget(nightState))
        for ((shot, name) in listOf(dayShot to "widget-theme-day", nightShot to "widget-theme-night")) {
            File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
                .use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        // the paper inside the frame, left of the bars and below the corner flourish
        val dayCard = dayShot.getPixel(20, 300)
        val nightCard = nightShot.getPixel(20, 300)
        assertEquals("the daylight card is not the app's paper", 0xFFFBF4E3.toInt(), dayCard)
        assertEquals("the night card is not the night ground", 0xFF0E1F1A.toInt(), nightCard)
        prefs.setDark(false)
        val state = WidgetData.read(app)
        val dayIcon = widget(state.copy(dark = false)).findViewById<android.widget.ImageView>(
            R.id.wSkyIcon
        )
        assertTrue("no sky mark on the card", dayIcon != null)

        // The prayer name sits to the right of its time, and the countdown label to
        // the right of its number, even when the phone's own layout is left to right.
        val card = widget(state.copy(dark = false))
        val block = card.findViewById<View>(R.id.wNextBlock)
        val column = card.findViewById<View>(R.id.wTimes)
        assertTrue(
            "the next prayer is not on the right of the column: block=${block.left} column=${column.left}",
            block.left >= column.left
        )
        val rowName = card.findViewById<TextView>(R.id.wFajrName)
        val rowTime = card.findViewById<TextView>(R.id.wFajrTime)
        assertTrue(
            "the prayer name is not to the right of its time: name=${rowName.left} time=${rowTime.left}",
            rowName.left >= rowTime.left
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
    /** The day card and the night card, each on the wallpaper it belongs on. */
    @Test
    fun theDayCardAndTheNightCardSideBySide() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        val state = WidgetData.read(app)
        // his real card: 2x2 cells, 688x274 at his density
        val dayView = widget(state.copy(dark = false), bandH)
        val cd = dayView.findViewById<TextView>(R.id.wCountdown)
        val nm = dayView.findViewById<TextView>(R.id.wNextName)
        val panel = dayView.findViewById<View>(R.id.wNextBlock)
        val body = dayView.findViewById<View>(R.id.wBody)
        val times = dayView.findViewById<View>(R.id.wTimes)
        val row = dayView.findViewById<View>(R.id.wColFajr)
        println("CD digits=${cd.textSize}px lines=${cd.lineCount} name=${nm.textSize}px panelW=${panel.width}")
        val lbl = dayView.findViewById<TextView>(R.id.wLabel)
        val words = dayView.findViewById<TextView>(R.id.wCountdownLabel)
        println("LBL label=${lbl.textSize}px name=${nm.textSize}px words=${words.textSize}px digits=${cd.textSize}px lines=${cd.lineCount}")
        println("BOUNDS card=${dayView.width}x${dayView.height} body=${body.width}x${body.height} times=${times.width}x${times.height} row=${row.width}x${row.height} density=${dayView.resources.displayMetrics.density}")
        // does every line still fit the box it was given?
        val probe = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        fun fit(tag: String, t: TextView, boxW: Int) {
            probe.typeface = t.typeface
            probe.textSize = t.textSize
            val need = probe.measureText(t.text.toString()).toInt()
            val have = boxW - t.paddingLeft - t.paddingRight
            println("FIT $tag need=${need} have=${have} lines=${t.lineCount} slack=${have - need}")
        }
        val col = times as android.view.ViewGroup
        for (i in 0 until col.childCount) {
            val r = col.getChildAt(i) as? android.view.ViewGroup ?: continue
            for (j in 0 until r.childCount) {
                val t = r.getChildAt(j) as? TextView ?: continue
                fit("row$i", t, t.width)
            }
        }
        for ((tag, t) in listOf("words" to words, "digits" to cd, "name" to nm, "caption" to lbl)) {
            println("GAP $tag left=${t.left - panel.left} right=${panel.right - t.right} panel=${panel.left}..${panel.right} view=${t.left}..${t.right}")
        }
        fit("panelLabel", lbl, panel.width)
        fit("panelName", nm, nm.width)
        fit("panelWords", words, words.width)
        fit("panelDigits", cd, cd.width)
        homeScreen(draw(dayView), "widget-pair-day")
        homeScreen(draw(widget(state.copy(dark = true), bandH)), "widget-pair-night", darkWall = true)
    }

    /**
     * The launcher's own night mode must not reach the card: a phone whose launcher
     * runs dark, with the app set to its day theme, still gets the day card.
     */
    @Test
    @Config(qualifiers = "+night")
    fun aDarkLauncherCannotRepaintADayCard() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        Prefs(app).setDark(false)
        val state = WidgetData.read(app)
        assertTrue("the app is set to day, so the card is a day card", !state.dark)
        val view = widget(state, 274)
        val bmp = draw(view)
        File("/tmp/render-test").apply { mkdirs() }.resolve("widget-dark-launcher-daycard.png")
            .outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertEquals(
            "the card took the launcher's night paper instead of the app's day paper",
            0xFFFBF4E3.toInt(), bmp.getPixel(20, bmp.height / 2)
        )
        println("SHOT widget-dark-launcher-daycard")
    }

    /**
     * The two corner treatments for him to choose between, on the day card at his size:
     * A is a concentric arc inside the double frame, B a small diamond with two short
     * lines. The corner views the provider paints are hidden, so only the frame's own
     * corners are in the picture.
     */
    /**
     * The two corner treatments for him to choose between, on the day card at his size:
     * A a quarter arc centred on the corner, B a diamond with two short lines. Only the
     * corner views change; the frame, the rows and the type are the shipped card.
     */
    @Test
    fun theCornerVariants() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        Prefs(app).setDark(false)
        val state = WidgetData.read(app)
        val ids = intArrayOf(
            R.id.wCornerTopStart, R.id.wCornerTopEnd,
            R.id.wCornerBottomStart, R.id.wCornerBottomEnd
        )
        val variants = listOf(
            "widget-corner-a" to intArrayOf(
                R.drawable.ic_frame_arc_tl, R.drawable.ic_frame_arc_tr,
                R.drawable.ic_frame_arc_bl, R.drawable.ic_frame_arc_br
            ),
            "widget-corner-b" to intArrayOf(
                R.drawable.ic_frame_diamond_tl, R.drawable.ic_frame_diamond_tr,
                R.drawable.ic_frame_diamond_bl, R.drawable.ic_frame_diamond_br
            )
        )
        for ((name, art) in variants) {
            val view = widget(state, 274)
            for (i in ids.indices) {
                view.findViewById<android.widget.ImageView>(ids[i]).setImageResource(art[i])
            }
            val bmp = draw(view)
            File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
                .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        println("SHOT widget-corner-a widget-corner-b")
    }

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
     * The caption «الصلاة القادمة» and the countdown stay on the card at every height,
     * at their full size, and are never cut in half. On a short card the prayer name
     * above them is what gets smaller; the five times keep their own row untouched.
     */
    @Test
    fun theCaptionAndTheCountdownSurviveEveryHeight() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        val state = WidgetData.read(app)
        // 130dp is the smallest the launcher will make it, 137dp is the height his
        // widget actually has on his phone, and the rest are the taller sizes.
        for (height in intArrayOf(260, 274, 320, 520, 640)) {
            val card = widget(state.copy(dark = false), height)

            val label = card.findViewById<TextView>(R.id.wLabel)
            assertEquals("the caption is gone at height $height", View.VISIBLE, label.visibility)
            assertTrue("the caption has no text at height $height", !label.text.isNullOrBlank())

            val line = card.findViewById<TextView>(R.id.wCountdown)
            assertEquals("the countdown is gone at height $height", View.VISIBLE, line.visibility)
            assertTrue("the countdown has no text at height $height", !line.text.isNullOrBlank())

            // Nothing may be cut by the card's edge, and the row that holds the caption
            // and the countdown must itself be whole inside the card.
            val row = card.findViewById<View>(R.id.wCountdownRow)
            assertTrue(
                "the countdown row is cut by the card at height $height: row=${row.top}..${row.bottom}",
                row.top >= 0 && row.bottom <= height
            )
            // the five rows themselves must be whole inside the card, pill and all
            for (id in intArrayOf(
                R.id.wColFajr, R.id.wColDhuhr, R.id.wColAsr, R.id.wColMaghrib, R.id.wColIsha
            )) {
                val row = card.findViewById<View>(id)
                assertTrue(
                    "a prayer row is cut by the card at height $height: row=${row.top}..${row.bottom}",
                    row.top >= 0 && row.bottom <= height
                )
            }
            for (id in intArrayOf(
                R.id.wFajrTime, R.id.wDhuhrTime, R.id.wAsrTime, R.id.wMaghribTime, R.id.wIshaTime,
                R.id.wNextName, R.id.wCountdownLabel, R.id.wCountdown
            )) {
                val tv = card.findViewById<TextView>(id)
                assertTrue("no text at height $height", !tv.text.isNullOrBlank())
                assertTrue("$id runs off the card at height $height", tv.bottom <= height && tv.top >= 0)
            }

            // The column is narrow now, so the names have to be checked for clipping
            // rather than only for being inside the card.
            for (id in intArrayOf(
                R.id.wFajrName, R.id.wDhuhrName, R.id.wAsrName, R.id.wMaghribName, R.id.wIshaName
            )) {
                val tv = card.findViewById<TextView>(id)
                val needs = tv.paint.measureText(tv.text.toString())
                assertTrue(
                    "the name $id is clipped at height $height: needs $needs in ${tv.width}",
                    needs <= tv.width + 0.5f
                )
            }

            // The two label lines are the big ones now: neither may wrap, and both
            // have to stay inside the half they belong to.
            val countLabel = card.findViewById<TextView>(R.id.wCountdownLabel)
            assertEquals("the countdown words wrapped at height $height", 1, countLabel.lineCount)
            val caption = card.findViewById<TextView>(R.id.wLabel)
            assertEquals("the caption wrapped at height $height", 1, caption.lineCount)
            val half = card.findViewById<View>(R.id.wNextBlock)
            for (tv in listOf(caption, countLabel)) {
                assertTrue(
                    "a label is wider than the next-prayer half at height $height: " +
                        "label=${tv.width} half=${half.width}",
                    tv.width <= half.width
                )
            }

            // One right edge for the five names and one edge for their times, so the
            // rows line up under each other instead of each row centring on its own.
            val nameEdges = intArrayOf(
                R.id.wFajrName, R.id.wDhuhrName, R.id.wAsrName, R.id.wMaghribName, R.id.wIshaName
            ).map { card.findViewById<TextView>(it).right }.distinct()
            val timeEdges = intArrayOf(
                R.id.wFajrTime, R.id.wDhuhrTime, R.id.wAsrTime, R.id.wMaghribTime, R.id.wIshaTime
            ).map { card.findViewById<TextView>(it).left }.distinct()
            // The digits have to sit one above the other, so the boxes they are drawn
            // in have to be the same width: a box only as wide as its own text lets the
            // trailing ص/م line up and leaves the numbers themselves ragged.
            val timeWidths = intArrayOf(
                R.id.wFajrTime, R.id.wDhuhrTime, R.id.wAsrTime, R.id.wMaghribTime, R.id.wIshaTime
            ).map { card.findViewById<TextView>(it).width }.distinct()
            assertEquals("the time boxes differ in width at height $height: $timeWidths", 1, timeWidths.size)
            assertEquals("the prayer names do not share one edge at height $height: $nameEdges", 1, nameEdges.size)
            assertEquals("the prayer times do not share one edge at height $height: $timeEdges", 1, timeEdges.size)

            File("/tmp/render-test").apply { mkdirs() }.resolve("widget-h$height.png").outputStream()
                .use { draw(card).compress(Bitmap.CompressFormat.PNG, 100, it) }
            val fajrName = card.findViewById<TextView>(R.id.wFajrName)
            val fajrTime = card.findViewById<TextView>(R.id.wFajrTime)
            val ishaName = card.findViewById<TextView>(R.id.wIshaName)
            println(
                "GEOM h$height column=${card.findViewById<View>(R.id.wTimes).width} " +
                    "nameBox=${fajrName.width} ishaNeeds=${ishaName.paint.measureText(ishaName.text.toString())} " +
                    "timeBox=${fajrTime.width} nameLeft=${fajrName.left} timeLeft=${fajrTime.left}"
            )
            println(
                "SHOT widget-h$height band=${bandW}x$height row=${row.top}..${row.bottom} " +
                    "name=${card.findViewById<TextView>(R.id.wNextName).height} " +
                    "line=${line.height}"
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
        // the real remainder, never rounded up into an hour that is not there yet
        assertEquals("٣ ساعات و١١ دقيقة", WidgetData.countdownText(ctx, 3 * hour + 11 * 60_000L + 8_000L))
        assertEquals("٣ ساعات و٨ دقائق", WidgetData.countdownText(ctx, 3 * hour + 8 * 60_000L + 8_000L))
        assertEquals("٥٩ دقيقة", WidgetData.countdownText(ctx, 59 * 60_000L + 20_000L))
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
