package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.button.MaterialButton
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhkarIstikharaRenderTest {
    @Test
    fun authorNoteSitsBelowCounterAndDoesNotIncrementIt() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val kind = Adhkar.KIND_PROPHETIC
        val controller = Robolectric.buildActivity(AdhkarActivity::class.java,
            Intent(app, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, kind)).setup()
        val activity = controller.get()
        val list = activity.findViewById<ViewGroup>(R.id.listAdhkar)
        val items = Adhkar.set(activity, kind)
        assertEquals(15, items.size)
        val item = items.last()
        assertEquals(1, item.repeat)
        assertEquals("", item.fadl)
        val card = list.getChildAt(list.childCount - 2) as ViewGroup
        val note = list.getChildAt(list.childCount - 1) as TextView
        val body = card.getChildAt(0) as TextView
        assertTrue(body.text.contains("ثُمَّ لْيَقُلْ:\n«اللَّهُمَّ"))
        assertTrue(body.text.endsWith("ثُمَّ أَرْضِنِي بِهِ»"))
        assertFalse(body.text.contains("نَدِمَ"))
        assertTrue(note.text.startsWith("تعليق مؤلف حصن المسلم:"))
        assertTrue(note.text.contains("﴿وَشَاوِرْهُمْ"))
        val row = card.getChildAt(card.childCount - 1) as ViewGroup
        val button = row.getChildAt(0) as MaterialButton
        assertEquals(activity.getString(R.string.adhkar_counter, "٠", "١"), button.text.toString())
        assertFalse(note.performClick())
        assertEquals(0, Prefs(app).count(kind, 14))
        val d = activity.resources.displayMetrics.density
        val w = (379 * d).toInt()
        list.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        list.layout(0, 0, w, list.measuredHeight)
        assertTrue(note.top >= card.bottom)
        val bmp = Bitmap.createBitmap(w, note.bottom - card.top, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(0xFFFBF4E3.toInt())
        canvas.translate(0f, -card.top.toFloat())
        list.draw(canvas)
        File("/tmp/render-test").apply { mkdirs() }.resolve("adhkar-istikhara.png")
            .outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        controller.pause().stop().destroy()
    }
}
