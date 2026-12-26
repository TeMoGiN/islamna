package com.temoogin.nadi

import android.os.SystemClock
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Where the two arrows actually sit on screen, and how much of the page the grid uses. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HijriLayoutFactsTest {

    @Before
    fun realClock() {
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis())
    }

    @Test
    fun facts() {
        val a = ScreenShot.launch(HijriCalendarActivity::class.java)
        val d = a.resources.displayMetrics.density
        fun b(id: Int): String {
            val v = a.findViewById<View>(id)
            val loc = IntArray(2)
            v.getLocationInWindow(loc)
            return "${v.javaClass.simpleName} x=${loc[0]}..${loc[0] + v.width} (${(loc[0] / d).toInt()}..${((loc[0] + v.width) / d).toInt()}dp) y=${loc[1]} h=${v.height} text=[${(v as? TextView)?.text}]"
        }
        println("SCREEN w=${a.window.decorView.width} (${(a.window.decorView.width / d).toInt()}dp)")
        println("PREV  ${b(R.id.btnPrevMonth)}")
        println("MONTH ${b(R.id.tvHijriMonth)}")
        println("NEXT  ${b(R.id.btnNextMonth)}")
        println("HEADER ${b(R.id.rowWeekdays)}")
        println("GRID  ${b(R.id.gridHijri)}")
        val header = a.findViewById<LinearLayout>(R.id.rowWeekdays)
        val hLoc = IntArray(2)
        header.getLocationInWindow(hLoc)
        for (i in 0 until header.childCount) {
            val tv = header.getChildAt(i) as TextView
            val l = IntArray(2)
            tv.getLocationInWindow(l)
            println("  HEADER[$i] ${tv.text} centerX=${l[0] + tv.width / 2}")
        }
        val grid = a.findViewById<LinearLayout>(R.id.gridHijri)
        val row2 = grid.getChildAt(2) as LinearLayout
        for (i in 0 until row2.childCount) {
            val cell = row2.getChildAt(i) as android.view.ViewGroup
            val l = IntArray(2)
            cell.getLocationInWindow(l)
            val parts = (0 until cell.childCount).joinToString("/") {
                val t = cell.getChildAt(it) as TextView
                "${t.text}@${t.textSize / d}sp"
            }
            println("  ROW2[$i] [$parts] centerX=${l[0] + cell.width / 2} w=${cell.width} h=${cell.height}")
        }
        val sv = a.window.decorView.findViewById<View>(R.id.gridHijri)
        println("GRID bottom=${sv.bottom} screenH=${a.window.decorView.height}")
        val child = (a.window.decorView as android.view.ViewGroup).getChildAt(0)
        println("ROOT child h=${child.height}")
    }
}
