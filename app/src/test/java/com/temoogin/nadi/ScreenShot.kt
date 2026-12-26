package com.temoogin.nadi

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import org.robolectric.Robolectric
import androidx.appcompat.app.AppCompatDelegate
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowLooper
import java.io.File

/**
 * Full-screen captures of the app's real screens, at the phone metrics the app is
 * designed for, day and night.
 *
 * This is the app's own drawing from a real Activity, not a device screenshot:
 * no status bar, no navigation bar, no system UI, no network, no media decoding.
 * Anything a screen would fetch at runtime has to be stubbed by the test that uses
 * this, and the test must say what it stubbed.
 *
 * A new screen costs one small test:
 *
 *     @Test fun morningAdhkar() = ScreenShot.capture(MainActivity::class.java, "morning-adhkar")
 *
 * or, when the screen needs state first, launch it yourself and call capture(activity, name).
 */
object ScreenShot {

    const val WIDTH_DP = 411
    const val HEIGHT_DP = 891
    const val DAY_PAPER = 0xFFFBF4E3.toInt()
    const val NIGHT_PAPER = 0xFF101715.toInt()

    private val dir = File("/tmp/render-test")

    /**
     * Night is a configuration qualifier, not a runtime switch: put
     * `-night` in the test's @Config qualifiers. Toggling the delegate mid-test
     * makes Robolectric tear the window down under the capture.
     */
    fun launch(cls: Class<out Activity>): Activity {
        val activity = Robolectric.buildActivity(cls).setup().get()
        ShadowLooper.idleMainLooper()
        return activity
    }

    /** Night is the app's own setting plus the delegate it applies it through. */
    private fun applyNight(night: Boolean) {
        runCatching { Prefs(RuntimeEnvironment.getApplication()).setDark(night) }
        AppCompatDelegate.setDefaultNightMode(
            if (night) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    /** Launch with an Intent, for screens that take their mode from the caller. */
    fun captureWith(
        cls: Class<out Activity>,
        intent: android.content.Intent,
        name: String,
        night: Boolean = false,
        before: ((Activity) -> Unit)? = null
    ): File {
        applyNight(night)
        val controller = Robolectric.buildActivity(cls, intent).setup()
        val activity = controller.get()
        ShadowLooper.idleMainLooper()
        val out = capture(activity, name, night, before)
        runCatching { controller.pause().stop().destroy() }
        return out
    }

    fun capture(
        cls: Class<out Activity>,
        name: String,
        night: Boolean = false,
        before: ((Activity) -> Unit)? = null
    ): File {
        applyNight(night)
        val controller = Robolectric.buildActivity(cls).setup()
        val activity = controller.get()
        ShadowLooper.idleMainLooper()
        val out = capture(activity, name, night, before)
        runCatching { controller.pause().stop().destroy() }
        return out
    }

    fun capture(
        activity: Activity,
        name: String,
        night: Boolean = false,
        before: ((Activity) -> Unit)? = null
    ): File {
        val root = activity.window.decorView
        val d = activity.resources.displayMetrics.density
        val w = (WIDTH_DP * d).toInt()
        val h = (HEIGHT_DP * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        ShadowLooper.idleMainLooper()
        before?.invoke(activity)
        ShadowLooper.idleMainLooper()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(if (night) NIGHT_PAPER else DAY_PAPER)
        root.draw(c)
        dir.mkdirs()
        val out = File(dir, "$name.png")
        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${w}x${h} ${out.absolutePath} ${out.length()} bytes")
        return out
    }
}
