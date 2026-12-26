package com.temoogin.nadi

import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class HomeOrderDumpTest {
    @Test
    fun dump() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val root = a.window.decorView
        val d = a.resources.displayMetrics.density
        val w = (411 * d).toInt(); val h = (891 * d).toInt()
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        root.layout(0, 0, w, h)
        val col = a.findViewById<ViewGroup>(R.id.colHome)
        println("DUMP children=" + col.childCount)
        for (i in 0 until col.childCount) {
            val v = col.getChildAt(i)
            println("DUMP " + i + " cls=" + v.javaClass.simpleName + " id=" + (if (v.id == View.NO_ID) "no-id" else a.resources.getResourceEntryName(v.id)) + " vis=" + v.visibility + " top=" + v.top + " bottom=" + v.bottom + " h=" + v.height)
        }
    }
}
