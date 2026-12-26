package com.temoogin.nadi

import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

/** ☰ opens الإعدادات، التحديثات، عن التطبيق; Settings no longer repeats them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TopMenuTest {

    private fun texts(v: View, out: MutableList<String>) {
        if (v is TextView && v.visibility == View.VISIBLE) out.add(v.text.toString())
        if (v is ViewGroup) for (i in 0 until v.childCount) texts(v.getChildAt(i), out)
    }

    @Test fun theMenuCarriesThreeEntries() {
        val app = RuntimeEnvironment.getApplication()
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        a.findViewById<View>(R.id.btnMenu).performClick()
        val dialog: Dialog? = ShadowDialog.getLatestDialog()
        assertTrue("no menu dialog", dialog != null && dialog.isShowing)
        val found = mutableListOf<String>()
        texts(dialog!!.window!!.decorView, found)
        println("MENU $found")
        for (needle in listOf("الإعدادات", "التحديثات", "عن التطبيق")) {
            assertTrue("menu is missing $needle", found.any { it.contains(needle) })
        }
        val d = a.resources.displayMetrics.density
        val w = (411 * d).toInt(); val h = (891 * d).toInt()
        val root = a.window.decorView
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(ScreenShot.DAY_PAPER)
        root.draw(canvas)
        val panel = dialog.window!!.decorView
        panel.measure(View.MeasureSpec.makeMeasureSpec((w * 0.92f).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST))
        panel.layout(0, 0, panel.measuredWidth, panel.measuredHeight)
        canvas.save()
        canvas.translate((w - panel.measuredWidth) / 2f, (h - panel.measuredHeight) / 2f)
        panel.draw(canvas)
        canvas.restore()
        File("/tmp/render-test").apply { mkdirs() }.resolve("top-menu.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        dialog.dismiss()
        c.pause().stop().destroy()
    }

    @Test fun settingsNoLongerRepeatsThem() {
        val c = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        val a = c.get()
        val found = mutableListOf<String>()
        texts(a.window.decorView, found)
        println("SETTINGS rows containing: about=${found.filter { it.contains("عن التطبيق") }} update=${found.filter { it.contains("تحديث") }}")
        assertTrue("Settings still offers عن التطبيق", found.none { it.contains("عن التطبيق") })
        assertTrue("Settings still offers a update row", found.none { it.contains("تحديث") })
        c.pause().stop().destroy()
    }
}
