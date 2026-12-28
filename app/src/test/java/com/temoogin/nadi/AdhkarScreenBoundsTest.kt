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
 * The whole أذكار الصباح screen at his phone width, with the bounds of the views under
 * the list printed, so the empty band under the counter can be named rather than guessed.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhkarScreenBoundsTest {

    private var cwPx = 0

    private fun cw(): Int = cwPx

    @Test
    fun theWholeScreenWithTheBoundsUnderTheList() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        Prefs(app).setQuranStep(4)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val controller = Robolectric.buildActivity(
            AdhkarActivity::class.java,
            Intent(app, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING)
        ).setup()
        val activity = controller.get()
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        cwPx = w - (32 * d).toInt()
        val root = activity.window.decorView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)

        // The progress line left this page with the size buttons; the block that
        // remains at the end of the page is checked here.
        for (id in intArrayOf(R.id.tvDone, R.id.btnReset, R.id.listAdhkar)) {
            val v = activity.findViewById<View>(id)
            val text = (v as? TextView)?.text?.toString().orEmpty()
            println(
                "VIEW %s vis=%d top=%d bottom=%d h=%d text=%s".format(
                    activity.resources.getResourceEntryName(id),
                    v.visibility, v.top, v.bottom, v.height, text.take(40)
                )
            )
        }
        // the counters inside the cards, so the bold treatment can be seen and measured
        val list = activity.findViewById<ViewGroup>(R.id.listAdhkar)
        if (list.childCount > 0) {
            val card = list.getChildAt(0) as ViewGroup
            for (i in 0 until card.childCount) {
                val child = card.getChildAt(i)
                if (child is TextView) {
                    println(
                        "CARD0 child%d %s top=%d bottom=%d textSize=%s style=%s".format(
                            i, child.javaClass.simpleName, child.top, child.bottom,
                            child.textSize, child.typeface?.style
                        )
                    )
                } else if (child is ViewGroup) {
                    for (j in 0 until child.childCount) {
                        val inner = child.getChildAt(j)
                        if (inner is TextView) {
                            println(
                                "COUNTER text=%s textSize=%s style=%s bold=%s".format(
                                    inner.text, inner.textSize, inner.typeface?.style,
                                    (inner.typeface?.style ?: 0) and android.graphics.Typeface.BOLD != 0
                                )
                            )
                        }
                    }
                }
            }
        }

        // the tail of the list, where a short dhikr's card sits just above the reset
        // button: this is the band he pointed at
        val tailH = minOf(list.measuredHeight, (560 * d).toInt())
        val tail = Bitmap.createBitmap(cw(), tailH, Bitmap.Config.ARGB_8888)
        val tc = Canvas(tail)
        tc.drawColor(0xFFFBF4E3.toInt())
        tc.translate(0f, -(list.measuredHeight - tailH).toFloat())
        list.draw(tc)
        File("/tmp/render-test").apply { mkdirs() }
            .resolve("adhkar-list-tail.png").outputStream()
            .use { tail.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("TAIL " + tail.width + "x" + tail.height)

        // does the longest string the counter can hold still fit its box?
        if (list.childCount > 0) {
            val card = list.getChildAt(0) as ViewGroup
            for (i in 0 until card.childCount) {
                val child = card.getChildAt(i)
                if (child is ViewGroup) {
                    val btn = child.getChildAt(0) as? TextView
                    if (btn != null) {
                        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                        paint.typeface = btn.typeface
                        paint.textSize = btn.textSize
                        val need = paint.measureText("٢٥ من ٢٥")
                        val have = btn.width - btn.paddingLeft - btn.paddingRight
                        println(
                            "FIT counter textSize=%s need=%d have=%d slack=%d h=%d"
                                .format(btn.textSize, need.toInt(), have, (have - need).toInt(), btn.height)
                        )
                    }
                }
            }
        }

        // the pair that used to share one box: records 9 and 10 after the split
        if (list.childCount > 11) {
            val from = list.getChildAt(9).top
            val to = list.getChildAt(11).bottom
            val regionH = to - from
            val pair = Bitmap.createBitmap(cw(), regionH, Bitmap.Config.ARGB_8888)
            val pc = Canvas(pair)
            pc.drawColor(0xFFFBF4E3.toInt())
            pc.translate(0f, -from.toFloat())
            list.draw(pc)
            File("/tmp/render-test").apply { mkdirs() }
                .resolve("adhkar-split-pair.png").outputStream()
                .use { pair.compress(Bitmap.CompressFormat.PNG, 100, it) }
            println("PAIR " + pair.width + "x" + pair.height + " cards 9..11")
            for (i in 9..11) {
                val card = list.getChildAt(i)
                println("PAIRCARD %d top=%d h=%d".format(i, card.top, card.height))
            }
        }

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }
            .resolve("adhkar-screen-411dp.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SCREEN ${bmp.width}x${bmp.height}")
        controller.pause().stop().destroy()
    }
}
