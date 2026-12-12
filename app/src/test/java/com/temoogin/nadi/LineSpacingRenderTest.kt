package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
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

/** أذكار المساء at the smallest, the default and the largest reading size. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LineSpacingRenderTest {

    private fun draw(step: Int, name: String) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranStep(step)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val controller = Robolectric.buildActivity(
            AdhkarActivity::class.java,
            Intent(app, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_EVENING)
        ).setup()
        val activity = controller.get()
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val cw = w - (32 * d).toInt()
        val list = activity.findViewById<ViewGroup>(R.id.listAdhkar)
        list.measure(
            View.MeasureSpec.makeMeasureSpec(cw, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        list.layout(0, 0, cw, list.measuredHeight)
        // The first cards, which hold the long Quran passages he photographed.
        val height = minOf(list.measuredHeight, 2600 * d.toInt() / 1)
        val bmp = Bitmap.createBitmap(cw, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(activity.getColor(R.color.tezhip_paper))
        canvas.save()
        list.draw(canvas)
        canvas.restore()
        File("/tmp/render-test").mkdirs()
        File("/tmp/render-test/$name.png").outputStream().use {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        println("SPACING $name step=$step size=${cw}x$height")
    }

    @Test fun smallest() = draw(-4, "spacing-smallest")

    @Test fun normal() = draw(0, "spacing-default")

    @Test fun largest() = draw(10, "spacing-largest")
}
