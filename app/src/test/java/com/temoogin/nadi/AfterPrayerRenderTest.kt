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

/**
 * The أذكار ما بعد الصلاة screen at his phone width, drawn from the real Activity and
 * layout: one card per supplication, the book's note under its card, and the counter.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AfterPrayerRenderTest {

    @Test
    fun theSectionAsItLooks() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranStep(4)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val controller = Robolectric.buildActivity(
            AdhkarActivity::class.java,
            Intent(app, AdhkarActivity::class.java)
                .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_AFTER_PRAYER)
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

        val list = activity.findViewById<ViewGroup>(R.id.listAdhkar)
        val cw = w - (21 * 2 * d).toInt()
        println("LIST children=${list.childCount} measuredHeight=${list.measuredHeight} width=$cw")

        // every card's own bounds and the note under it, so the shot can be read
        var i = 0
        while (i < list.childCount) {
            val child = list.getChildAt(i)
            val text = (child as? TextView)?.text?.toString()
            if (text != null) {
                println("NOTE  top=%d bottom=%d '%s'".format(child.top, child.bottom, text.take(50)))
            } else {
                println("CARD  top=%d bottom=%d h=%d".format(child.top, child.bottom, child.height))
            }
            i++
        }

        fun shot(name: String, fromTop: Int, height: Int) {
            val bmp = Bitmap.createBitmap(cw, height, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawColor(0xFFFBF4E3.toInt())
            c.translate(0f, -fromTop.toFloat())
            list.draw(c)
            File("/tmp/render-test").apply { mkdirs() }
                .resolve(name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            println("SHOT $name ${bmp.width}x${bmp.height} from=$fromTop")
        }

        // the head of the section: the استغفار, the salutation after it, and the ×1 card
        shot("after-prayer-head.png", 0, (620 * d).toInt())
        // the cards that carry a virtue, with the card above each for context
        // card 7 is short, so its shot starts above it; the Ayat al-Kursi card is tall,
        // so its shot starts near its end, where the virtue and the counter sit
        val short7 = list.getChildAt(7)
        shot("after-prayer-fadl.png", (short7.top - (24 * d).toInt()).coerceAtLeast(0), (520 * d).toInt())
        val tall11 = list.getChildAt(11)
        shot(
            "after-prayer-fadl-kursi.png",
            (tall11.bottom - (430 * d).toInt()).coerceAtLeast(0),
            (470 * d).toInt()
        )

        // the tail: the tasbih, the hundred, and the notes under their cards
        val tailH = minOf(list.measuredHeight, (700 * d).toInt())
        shot("after-prayer-tail.png", list.measuredHeight - tailH, tailH)
    }
}
