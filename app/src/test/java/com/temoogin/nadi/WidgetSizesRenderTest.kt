package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * الودجة في الحجمين المعتمدين: ٤×٢ و٤×١، نهارًا وليلًا، من نفس قراءة [WidgetData] التي
 * تقرأها الشاشات — فأرقامها هي أرقام التطبيق لا غير.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetSizesRenderTest {

    private val dir = File("/tmp/widget-sizes").apply { mkdirs() }

    private fun shot(name: String, dark: Boolean, heightDp: Int, widthDp: Int) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(dark)
        Prefs(app).setCity(Cities.default(app))
        AppCompatDelegate.setDefaultNightMode(
            if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        val state = WidgetData.read(app).copy(dark = dark)
        val d = app.resources.displayMetrics.density
        val w = (widthDp * d).toInt()
        val h = (heightDp * d).toInt()
        val host = FrameLayout(app)
        val view = PrayerWidgetProvider.build(app, state, heightDp)
            .apply(app, host)
        host.layoutDirection = View.LAYOUT_DIRECTION_RTL
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(if (dark) ScreenShot.NIGHT_PAPER else ScreenShot.DAY_PAPER)
        view.draw(canvas)
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("WIDGETSIZE $name next=${state.nextName} at=${state.nextTime} cd=${state.countdown} size=${w}x$h")
    }

    @Test fun twoRowsDay() = shot("widget-2x-day", false, 110, 250)
    @Test fun twoRowsNight() = shot("widget-2x-night", true, 110, 250)
    @Test fun oneRowDay() = shot("widget-1x-day", false, 40, 250)
    @Test fun oneRowNight() = shot("widget-1x-night", true, 40, 250)
}
