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

/** أذكار الصباح at the reader's size, to see how the sentences sit on their lines. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhkarEveningRenderTest {

    @Test
    fun evening() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranStep(4)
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
        val tops = StringBuilder()
        for (i in 0 until list.childCount) {
            val card = list.getChildAt(i)
            tops.append("CARD $i top=${card.top} h=${card.height}\n")
        }
        File("/tmp/render-test/evening-cards.txt").writeText(tops.toString())
        val bmp = Bitmap.createBitmap(cw, list.measuredHeight, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        list.draw(c)
        File("/tmp/render-test").apply { mkdirs() }
            .resolve("adhkar-evening-full.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("EVENING h=" + bmp.height)
        controller.pause().stop().destroy()
    }
}
