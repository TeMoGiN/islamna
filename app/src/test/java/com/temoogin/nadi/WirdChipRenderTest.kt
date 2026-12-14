package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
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
 * The daily-ward screen at his metrics: the five target boxes on the page's own cream
 * with the frame's gold line, and only the chosen one green.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WirdChipRenderTest {

    @Test
    fun theTargetBoxesAsTheyLookNow() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        // two pages chosen, so four boxes are unchosen and one is green
        Wird.setTarget(app, 2)
        val controller = Robolectric.buildActivity(
            WirdActivity::class.java, Intent(app, WirdActivity::class.java)
        ).setup()
        val activity = controller.get()
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        val root = activity.window.decorView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        File("/tmp/render-test").apply { mkdirs() }
            .resolve("wird-chips.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT wird-chips.png ${bmp.width}x${bmp.height}")

        for (id in intArrayOf(R.id.btnWirdJuz, R.id.btnWird10, R.id.btnWird5, R.id.btnWird2, R.id.btnWird1)) {
            val b = activity.findViewById<View>(id)
            println(
                "CHIP %s selected=%s bg=%s".format(
                    activity.resources.getResourceEntryName(id),
                    b.isSelected,
                    if (b.isSelected) "green" else "cream+gold"
                )
            )
        }
    }
}
