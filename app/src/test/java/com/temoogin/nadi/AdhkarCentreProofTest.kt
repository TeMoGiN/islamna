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

/** توسيط بطاقة الذكر: قصير وطويل، وأول القائمة، وبحجمين. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhkarCentreProofTest {

    private fun shot(step: Int, cards: Int, name: String) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranStep(step)
        Prefs(app).setFontStep(step)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val controller = Robolectric.buildActivity(
            AdhkarActivity::class.java,
            Intent(app, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING)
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
        // Height of the first [cards] cards plus the gap, so the crop is the cards only.
        var h = 0
        for (i in 0 until minOf(cards, list.childCount)) {
            val c = list.getChildAt(i)
            c.measure(
                View.MeasureSpec.makeMeasureSpec(cw, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            h += c.measuredHeight + (10 * d).toInt()
        }
        list.layout(0, 0, cw, h)
        val bmp = Bitmap.createBitmap(cw, h.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        list.draw(Canvas(bmp))
        val out = File("/tmp/render-test/" + name + ".png")
        out.parentFile?.mkdirs()
        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("CARD_SHOT " + name + " " + bmp.width + "x" + bmp.height)
        controller.pause().stop().destroy()
    }

    @Test
    fun shortCardSmallText() = shot(-2, 2, "card-short-small")

    @Test
    fun shortCardBigText() = shot(4, 2, "card-short-big")

    @Test
    fun longCardBigText() = shot(4, 5, "card-long-big")

    private fun top(step: Int, name: String) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranStep(step)
        Prefs(app).setFontStep(step)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val intent = Intent(app, AdhkarActivity::class.java)
            .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING)
        ScreenShot.captureWith(AdhkarActivity::class.java, intent, name)
    }

    @Test
    fun topSmall() = top(-2, "adhkar-top-small")

    @Test
    fun topBig() = top(4, "adhkar-top-big")

    @Test
    fun eveningCard() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranStep(0)
        Prefs(app).setFontStep(0)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        ScreenShot.captureWith(
            AdhkarActivity::class.java,
            Intent(app, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_EVENING),
            "adhkar-evening"
        )
    }
}
