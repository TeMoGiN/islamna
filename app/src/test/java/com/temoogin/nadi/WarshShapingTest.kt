package com.temoogin.nadi

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.widget.LinearLayout
import android.widget.TextView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** مقارنة تشكيل خط ورش: النص زي ما هو، ونفسه بعد استبدال الحروف الخاصة بـ«ٱ». */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WarshShapingTest {

    private fun plain(s: String) = s
        .replace('\u0870', '\u0671')
        .replace('\u0872', '\u0671')
        .replace('\u0874', '\u0671')

    @Test
    fun compare() {
        val ctx = RuntimeEnvironment.getApplication()
        val warshFace = Warsh.typeface(ctx)
        val hafsFace = Typeface.createFromAsset(ctx.assets, "fonts/kfgqpc_warsh.ttf")
        val ayah = Warsh.ayahs(ctx, 112)?.getOrNull(0) ?: return
        val controller = Robolectric.buildActivity(Activity::class.java).setup()
        val activity = controller.get()
        val column = LinearLayout(activity)
        column.orientation = LinearLayout.VERTICAL
        column.setBackgroundColor(Color.WHITE)
        column.setPadding(30, 30, 30, 30)
        for ((label, text) in listOf(
            "A: النص الأصلي بخط ورش" to ayah,
            "B: بعد الاستبدال بخط ورش" to plain(ayah),
            "C: بعد الاستبدال بخط حفص" to plain(ayah)
        )) {
            val head = TextView(activity)
            head.text = label
            head.textSize = 12f
            head.setTextColor(Color.DKGRAY)
            column.addView(head)
            val tv = TextView(activity)
            tv.text = text
            tv.textSize = 26f
            tv.setTextColor(Color.BLACK)
            tv.setTypeface(if (label.startsWith("C")) hafsFace else warshFace)
            column.addView(tv)
        }
        activity.setContentView(column)
        ScreenShot.capture(activity, "warsh-shaping")
    }
}
