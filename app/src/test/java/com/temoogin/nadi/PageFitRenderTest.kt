package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.widget.ScrollView
import android.widget.TextView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Does page 2 fit at the reader's own text size, or is a line cut by the viewport? */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PageFitRenderTest {

    @Test
    fun pageTwoAtEveryStep() {
        for (step in intArrayOf(0, 2, 4, 6)) {
            val app = RuntimeEnvironment.getApplication()
            val prefs = Prefs(app)
            prefs.setQuranStep(step)
            val page = Mushaf.pageOf(app, 2, 1)
            val intent = Intent(app, MushafActivity::class.java)
                .putExtra(MushafActivity.EXTRA_PAGE, page)
            val controller = Robolectric.buildActivity(MushafActivity::class.java, intent).setup()
            shadowOf(Looper.getMainLooper()).idle()
            val activity = controller.get()
            val w = activity.resources.displayMetrics.widthPixels
            val h = activity.resources.displayMetrics.heightPixels
            val root = activity.findViewById<View>(android.R.id.content)
            repeat(2) {
                root.measure(
                    View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
                )
                root.layout(0, 0, w, h)
            }
            val scroll = activity.findViewById<ScrollView>(R.id.scrollPage)
            val body = activity.findViewById<TextView>(R.id.tvMushafBody)
            val layout = body.layout
            println(
                "FIT step=$step bodyH=${body.height} layoutH=${layout?.height} " +
                    "viewportH=${scroll.height} lines=${layout?.lineCount} " +
                    "lastLineBottom=${layout?.getLineBottom((layout.lineCount - 1))} " +
                    "textSize=${body.textSize}"
            )
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawColor(0xFFFBF4E3.toInt())
            root.draw(c)
            File("/tmp/render-test").apply { mkdirs() }.resolve("fit-p2-step$step.png").outputStream()
                .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            controller.pause().stop().destroy()
        }
    }
}
