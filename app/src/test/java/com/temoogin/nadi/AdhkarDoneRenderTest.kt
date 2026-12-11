package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * One dhikr card, drawn from the real screen in both themes: before its
 * repetitions are finished and after. The only difference between the two
 * states is the wash the finished card lays over itself, so the pair shows
 * exactly what the user sees change.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhkarDoneRenderTest {

    private fun render(name: String, finished: Boolean) {
        val night = name.contains("night")
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setDark(night)
        AppCompatDelegate.setDefaultNightMode(
            if (night) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        val items = Adhkar.set(app, Adhkar.KIND_MORNING)
        prefs.setCount(Adhkar.KIND_MORNING, 0, if (finished) items[0].repeat.coerceAtLeast(1) else 0)
        prefs.setCount(Adhkar.KIND_MORNING, 1, 0)

        val controller = Robolectric.buildActivity(
            AdhkarActivity::class.java,
            Intent(app, AdhkarActivity::class.java)
                .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING)
        ).setup()
        val activity = controller.get()
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val list = activity.findViewById<ViewGroup>(R.id.listAdhkar)
        val cw = w - (32 * d).toInt()
        list.measure(
            View.MeasureSpec.makeMeasureSpec(cw, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        list.layout(0, 0, cw, list.measuredHeight)

        val first = list.getChildAt(0)
        val h = first.height

        val full = Bitmap.createBitmap(cw, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(full)
        c.drawColor(if (night) 0xFF101715.toInt() else 0xFFFBF4E3.toInt())
        list.draw(c)

        File("/tmp/render-test").apply { mkdirs() }
            .resolve("done-$name.png").outputStream()
            .use { full.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println(
            "DONE $name card=#${Integer.toHexString(full.getPixel(cw / 2, 40))}" +
                " page=#${Integer.toHexString(full.getPixel(1, 1))} h=$h"
        )
        controller.pause().stop().destroy()
    }

    @Test
    fun dayBefore() = render("day-before", false)

    @Test
    fun dayAfter() = render("day-after", true)

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
    fun nightBefore() = render("night-before", false)

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
    fun nightAfter() = render("night-after", true)
}
