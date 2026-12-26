package com.temoogin.nadi

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.TextView
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * patch20: the adhkar reset button, in the four states that matter (day/night ×
 * ordinary/الوضع الميسّر). The button used to sit under the bottom bar; the numbers
 * printed here are its own box, the bar's top, and the gap between them.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhkarResetRenderTest {

    private val app get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis())
    }

    private fun morning(): Intent = Intent(app, AdhkarActivity::class.java)
        .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING)

    private fun simple(on: Boolean) {
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putBoolean("simple_mode", on).commit()
    }

    @Test
    fun dayNormal() = render("day-normal", simpleMode = false, night = false)

    @Test
    fun nightNormal() = render("night-normal", simpleMode = false, night = true)

    @Test
    fun daySimple() = render("day-simple", simpleMode = true, night = false)

    @Test
    fun nightSimple() = render("night-simple", simpleMode = true, night = true)

    private fun render(tag: String, simpleMode: Boolean, night: Boolean) {
        simple(simpleMode)
        ScreenShot.captureWith(AdhkarActivity::class.java, morning(), "s20-$tag", night = night) { a ->
            report(a, tag)
            find(a.window.decorView) { it is ScrollView }?.let { sv ->
                val s = sv as ScrollView
                val child = s.getChildAt(0)
                val max = maxOf(0, child.height - (s.height - s.paddingTop - s.paddingBottom))
                s.scrollTo(0, max)
                println("SCROLL [$tag] max=$max childH=${child.height} viewH=${s.height}")
            }
        }
        // A second capture with the list at its end, so the last card is checked too.
        ScreenShot.captureWith(AdhkarActivity::class.java, morning(), "s20-$tag-end", night = night) { a ->
            find(a.window.decorView) { it is ScrollView }?.let { sv ->
                val s = sv as ScrollView
                val child = s.getChildAt(0)
                val max = maxOf(0, child.height - (s.height - s.paddingTop - s.paddingBottom))
                s.scrollTo(0, max)
            }
            report(a, "$tag-end")
        }
    }

    private fun report(a: Activity, tag: String) {
        val btn = a.findViewById<View>(R.id.btnReset)
        val nav = a.findViewById<View>(R.id.bottomNav)
        if (btn != null && nav != null) {
            val b = IntArray(2); btn.getLocationOnScreen(b)
            val n = IntArray(2); nav.getLocationOnScreen(n)
            val gap = n[1] - (b[1] + btn.height)
            val vis = android.graphics.Rect()
            val onScreen = btn.getGlobalVisibleRect(vis)
            println(
                "BTN [$tag] y=${b[1]} h=${btn.height} w=${btn.width} bottom=${b[1] + btn.height} " +
                    "navTop=${n[1]} navH=${nav.height} gap=$gap visible=$onScreen rect=${vis.flattenToString()}"
            )
            if (btn is TextView) {
                val l = btn.layout
                if (l != null) {
                    val avail = btn.height - btn.paddingTop - btn.paddingBottom
                    val ell = (0 until l.lineCount).sumOf { l.getEllipsisCount(it) }
                    println(
                        "BTNTEXT [$tag] need=${l.height} avail=$avail lines=${l.lineCount} ellipsis=$ell " +
                            "padTop=${btn.paddingTop} padBottom=${btn.paddingBottom} text=[${btn.text}]"
                    )
                }
            }
        } else {
            println("BTN [$tag] MISSING btn=$btn nav=$nav")
        }
        // Any other clipped line on the screen.
        var problems = 0
        fun walk(v: View) {
            if (v is TextView && v.visibility == View.VISIBLE && v.text.isNotEmpty()) {
                val l = v.layout
                if (l != null && v.id != R.id.btnReset) {
                    val avail = v.height - v.paddingTop - v.paddingBottom
                    val ell = (0 until l.lineCount).sumOf { l.getEllipsisCount(it) }
                    if (l.height > avail + 1 || ell > 0) {
                        problems++
                        println("CLIP [$tag] ${v.javaClass.simpleName} need=${l.height} avail=$avail ellipsis=$ell text=[${v.text.toString().take(40)}]")
                    }
                }
            }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(a.window.decorView)
        println("CHECK [$tag] otherClipped=$problems")
    }

    private fun find(v: View, pred: (View) -> Boolean): View? {
        if (pred(v)) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i), pred)?.let { return it }
        return null
    }
}
