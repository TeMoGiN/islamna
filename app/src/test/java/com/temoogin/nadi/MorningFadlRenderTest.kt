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

/** The morning card that carries a virtue, at his metrics. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MorningFadlRenderTest {

    @Test
    fun theMorningCardWithItsVirtue() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranStep(4)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val controller = Robolectric.buildActivity(
            AdhkarActivity::class.java,
            Intent(app, AdhkarActivity::class.java)
                .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING)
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
        for ((index, name) in listOf(23 to "morning-fadl.png", 24 to "morning-fadl-tahlil.png")) {
            val card = list.getChildAt(index)
            val from = (card.top - (18 * d).toInt()).coerceAtLeast(0)
            val height = (380 * d).toInt()
            val bmp = Bitmap.createBitmap(cw, height, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawColor(0xFFFBF4E3.toInt())
            c.translate(0f, -from.toFloat())
            list.draw(c)
            File("/tmp/render-test").apply { mkdirs() }
                .resolve(name).outputStream()
                .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            println("SHOT $name ${bmp.width}x${bmp.height} from=$from")
        }
    }
}
