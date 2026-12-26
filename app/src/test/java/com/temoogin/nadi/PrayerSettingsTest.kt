package com.temoogin.nadi

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlertDialog
import java.io.File

/**
 * إعدادات صلاة واحدة كما تُفتح من صفها، والرئيسية بعد إيقاف أذان الفجر:
 * الحالة بتتغيّر في الصف وفي الرئيسية من نفس الحفظ.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PrayerSettingsTest {

    private val app get() = RuntimeEnvironment.getApplication()

    @Test
    fun dialog() {
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putInt("accent_theme", 1)
            .putBoolean("alarm_fajr", false)
            .commit()
        val activity = Robolectric.buildActivity(PrayerActivity::class.java).setup().get()
        SettingsDialogs.prayer(activity, Prefs(activity), "fajr", "الفجر") {}
        val dialog = ShadowAlertDialog.getLatestAlertDialog() ?: throw AssertionError("no dialog")
        val view = dialog.window?.decorView ?: throw AssertionError("no decor")
        val width = (340 * activity.resources.displayMetrics.density).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)
        val bitmap = Bitmap.createBitmap(
            view.measuredWidth.coerceAtLeast(1), view.measuredHeight.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        canvas.drawColor(0xFFFBF4E3.toInt())
        view.draw(canvas)
        val dir = File("/tmp/render-test").apply { mkdirs() }
        File(dir, "prayer-dialog.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        println("DIALOG ${view.measuredWidth}x${view.measuredHeight}")
    }

    @Test
    fun homeWithFajrOff() {
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putInt("accent_theme", 1)
            .putBoolean("alarm_fajr", false)
            .commit()
        ScreenShot.capture(MainActivity::class.java, "home-fajr-off")
    }
}
