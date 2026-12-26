package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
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
import java.io.FileOutputStream

/**
 * No counted dhikr opens with a و that only joins it to the one before it:
 * «الْحَمْدُ لِلَّهِ», «اللَّهُ أَكْبَرُ», each standing on its own.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhkarWawTest {

    /** A leading conjunction: a waw, its fatha, and then the dhikr itself. */
    private val leadingWaw = Regex("^\\u0648\\u064e?\\s")

    @Test
    fun noSectionOpensACountedItemWithAConjunction() {
        val app = RuntimeEnvironment.getApplication()
        val kinds = listOf(
            Adhkar.KIND_MORNING, Adhkar.KIND_EVENING, Adhkar.KIND_SLEEP, Adhkar.KIND_WAKING,
            Adhkar.KIND_JAWAMI, Adhkar.KIND_RUQYAH, Adhkar.KIND_PROPHETIC, Adhkar.KIND_AFTER_PRAYER
        )
        var checked = 0
        val offenders = ArrayList<String>()
        for (kind in kinds) {
            for (item in Adhkar.set(app, kind)) {
                checked += 1
                if (leadingWaw.containsMatchIn(item.text)) offenders.add(kind + ": " + item.text.take(30))
            }
        }
        println("CHECKED $checked offenders=$offenders")
        assertTrue("no counted item starts with a joining و: $offenders", offenders.isEmpty())
        assertTrue("every section was read", checked > 100)
    }

    @Test
    fun theAfterPrayerScreenShowsTheThreeOnTheirOwn() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val activity = Robolectric.buildActivity(
            AdhkarActivity::class.java,
            Intent(app, AdhkarActivity::class.java)
                .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_AFTER_PRAYER)
        ).setup().get()
        shadowOf(android.os.Looper.getMainLooper()).idle()

        val root = activity.findViewById<View>(android.R.id.content)
        val w = activity.resources.displayMetrics.widthPixels
        val h = activity.resources.displayMetrics.heightPixels
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        shadowOf(android.os.Looper.getMainLooper()).idle()

        val texts = StringBuilder()
        fun walk(v: View) {
            if (v is TextView) texts.append(v.text?.toString().orEmpty()).append(" | ")
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(activity.findViewById(android.R.id.content))
        val all = texts.toString()
        // The three counted dhikr, exactly as the set holds them, must all be on screen.
        val set = Adhkar.set(app, Adhkar.KIND_AFTER_PRAYER)
        val counted = set.filter { it.repeat == 33 }
        println("COUNTED " + counted.joinToString { it.text })
        assertTrue("the three counted dhikr are in the set", counted.size >= 3)
        for (item in counted) {
            assertTrue("on screen: " + item.text, all.contains(item.text))
        }
        val wawTexts = set.filter { it.text.startsWith("و") }
        println("STILL_WAW " + wawTexts.joinToString { it.text })
        assertTrue("no dhikr in the set opens with a و: " + wawTexts, wawTexts.isEmpty())

        // The cards live in a scroll view: bring the three counted dhikr into the frame.
        val list = activity.findViewById<ViewGroup>(R.id.listAdhkar)
        val scroll = list.parent as? android.widget.ScrollView
        val shown = Adhkar.set(app, Adhkar.KIND_AFTER_PRAYER)
        val countedText = counted.first().text
        val index = shown.indexOfFirst { it.text == countedText }
        println("COUNTED_AT " + index + " of " + shown.size)
        if (scroll != null) {
            // listAdhkar may be the column itself; scroll by the card's own top.
            var target: View? = null
            fun findText(v: View) {
                if (v is TextView && v.text.contains(countedText)) { target = v; return }
                if (v is ViewGroup) for (i in 0 until v.childCount) findText(v.getChildAt(i))
            }
            findText(list)
            var y = 0
            var walkUp: View? = target
            while (walkUp != null && walkUp !== list) {
                y += walkUp.top
                walkUp = walkUp.parent as? View
            }
            println("SCROLL_Y " + y)
            scroll.scrollTo(0, (y - 40).coerceAtLeast(0))
        }
        shadowOf(android.os.Looper.getMainLooper()).idle()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        shadowOf(android.os.Looper.getMainLooper()).idle()

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        val out = File("/downloads/nadi-0.28.21-after-prayer-no-waw.png")
        FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT " + out.name)
    }
}
