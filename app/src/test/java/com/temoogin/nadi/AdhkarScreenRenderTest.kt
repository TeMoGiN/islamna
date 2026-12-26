package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** أذكار الصباح in the app's new language, from the real screen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhkarScreenRenderTest {

    /** The evening adhkar, the screen he photographed, for the single-line card. */
    @Test
    fun theEveningAdhkarScreen() = shoot(Adhkar.KIND_EVENING, "adhkar-evening")

    /** The end of the evening list, where the one-line adhkar sit. */
    @Test
    fun theEveningAdhkarEnd() = shoot(Adhkar.KIND_EVENING, "adhkar-evening-end", scrollToEnd = true)

    @Test
    fun theAdhkarScreen() = shoot(Adhkar.KIND_MORNING, "adhkar-screen")

    private fun shoot(kind: String, out: String, scrollToEnd: Boolean = false) {
        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(app, AdhkarActivity::class.java)
            .putExtra(AdhkarActivity.EXTRA_KIND, kind)
        val controller = Robolectric.buildActivity(AdhkarActivity::class.java, intent).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val w = activity.resources.displayMetrics.widthPixels
        val h = activity.resources.displayMetrics.heightPixels
        val root = activity.findViewById<View>(android.R.id.content)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()

        if (scrollToEnd) {
            val listView = activity.findViewById<android.widget.LinearLayout>(R.id.listAdhkar)
            val scroll = listView.parent as android.widget.ScrollView
            scroll.scrollTo(0, listView.height - scroll.height)
            shadowOf(Looper.getMainLooper()).idle()
            root.measure(
                View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
            )
            root.layout(0, 0, w, h)
            shadowOf(Looper.getMainLooper()).idle()
        }

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$out.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $out ${w}x$h")

        // Every card: its height, its dhikr's line count and whether the text is bold.
        // The two defects he photographed are both visible in these numbers: a short
        // dhikr must be the same weight as a long one, and a one-line card must keep
        // room for the counter.
        val list = activity.findViewById<android.widget.LinearLayout>(R.id.listAdhkar)
        var measured = 0
        for (i in 0 until list.childCount) {
            // The list can hold more than cards now (a header among them), so only the
            // card views are measured; anything else is skipped rather than crashing.
            val card = list.getChildAt(i) as? android.widget.LinearLayout ?: continue
            measured += 1
            val text = card.getChildAt(0) as android.widget.TextView
            val bold = text.typeface?.isBold ?: false
            println(
                "CARD $out $i h=${card.height}px lines=${text.layout?.lineCount} " +
                    "size=${text.textSize} bold=$bold text=${text.text}"
            )
        }
        // Skipping non-card children must not turn into measuring nothing at all.
        assertTrue("no adhkar card was measured on the screen", measured > 0)
    }
}
