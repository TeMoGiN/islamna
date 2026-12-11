package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** أذكار النوم as it draws, so the basmalah at the top of a Quranic entry can be seen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhkarSleepRenderTest {

    @Test
    fun sleep() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val controller = Robolectric.buildActivity(
            AdhkarActivity::class.java,
            Intent(app, AdhkarActivity::class.java)
                .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_SLEEP)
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

        // every text view's paragraph alignment, so the report is not guesswork
        for (i in 0 until list.childCount) {
            val card = list.getChildAt(i) as ViewGroup
            val tv = card.getChildAt(0) as TextView
            val lay = tv.layout
            val firstLine = tv.text.toString().substringBefore("\n").take(30)
            println(
                "ITEM $i lines=${tv.lineCount} w=${tv.width}" +
                    " lineLeft=${lay?.getLineLeft(0)} lineRight=${lay?.getLineRight(0)}" +
                    " first=${firstLine}"
            )
        }

        val bmp = Bitmap.createBitmap(cw, list.measuredHeight, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        list.draw(c)
        File("/tmp/render-test").apply { mkdirs() }
            .resolve("adhkar-sleep.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SLEEP h=" + bmp.height)
        controller.pause().stop().destroy()
    }
}
