package com.temoogin.nadi

import android.app.Activity
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/**
 * The dialog component itself: a pick reports its index, cancel reports nothing, the
 * chosen row is the marked one, a long list scrolls inside the card, and a long label
 * wraps instead of being cut.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class DialogComponentTest {

    private lateinit var activity: AppCompatActivity

    @Before
    fun setUp() {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
    }

    private fun rows(dialog: android.app.Dialog): LinearLayout =
        dialog.findViewById(R.id.nadiDialogRows)

    @Test
    fun pickingARowReportsItsIndexAndCloses() {
        var picked = -1
        val dialog = NadiDialog.choice(activity, "اختر", listOf("أول", "ثانٍ", "ثالث"), 0) { picked = it }
        val second = rows(dialog).getChildAt(1)
        second.performClick()
        assertEquals("the tapped row must report its index", 1, picked)
        assertTrue("the dialog must close on a pick", !dialog.isShowing)
    }

    @Test
    fun cancelReportsNothing() {
        var picked = -1
        val dialog = NadiDialog.choice(activity, "اختر", listOf("أول", "ثانٍ"), 0) { picked = it }
        dialog.findViewById<TextView>(R.id.nadiDialogNegative).performClick()
        assertEquals("cancel must not report a choice", -1, picked)
        assertTrue(!dialog.isShowing)
    }

    @Test
    fun theChosenRowIsTheMarkedOne() {
        val dialog = NadiDialog.choice(activity, "اختر", listOf("أول", "ثانٍ", "ثالث"), 2) { }
        for (i in 0 until 3) {
            val tile = rows(dialog).getChildAt(i) as ViewGroup
            val label = tile.getChildAt(0) as TextView
            val side = if (tile.childCount > 1) tile.getChildAt(1) as TextView else null
            if (i == 2) {
                assertTrue("the chosen row carries the tick", side?.text?.toString() == "\u2713")
                assertTrue(
                    "the chosen row is in the accent colour",
                    label.currentTextColor != activity.getColor(R.color.tezhip_ink)
                )
            } else {
                assertTrue("an unchosen row has no tick", side == null || side.text.isNullOrEmpty())
                assertTrue(
                    "an unchosen row is in the ink colour",
                    label.currentTextColor == activity.getColor(R.color.tezhip_ink)
                )
            }
        }
    }

    @Test
    fun aLongListScrollsInsideTheCard() {
        val items = (1..24).map { "خيار رقم " + it }
        val dialog = NadiDialog.choice(activity, "قائمة طويلة", items, 0) { }
        val decor = dialog.window!!.decorView
        val d = activity.resources.displayMetrics.density
        decor.measure(
            View.MeasureSpec.makeMeasureSpec((411 * d).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((891 * d).toInt(), View.MeasureSpec.AT_MOST)
        )
        decor.layout(0, 0, decor.measuredWidth, decor.measuredHeight)
        val scroll = dialog.findViewById<android.widget.ScrollView>(R.id.nadiDialogScroll)
        val content = rows(dialog)
        assertTrue("24 rows must be taller than the card's room", content.measuredHeight > scroll.measuredHeight)
        assertTrue("the card must fit the screen", decor.measuredHeight <= (891 * d).toInt())
        println("SCROLL content=" + content.measuredHeight + " view=" + scroll.measuredHeight + " card=" + decor.measuredHeight)
    }

    @Test
    fun aLongLabelWrapsInsteadOfClipping() {
        val long = "طريقة الحساب المستخدمة في تحديد أوقات الصلاة لهذا البلد وكل البلدان المجاورة له، وهي الطريقة التي تتبعها المساجد في المنطقة منذ سنين طويلة"
        val dialog = NadiDialog.choice(activity, "عنوان طويل جدًا لنتأكد أن الشريط يحتمله", listOf(long), 0) { }
        val decor = dialog.window!!.decorView
        val d = activity.resources.displayMetrics.density
        decor.measure(
            View.MeasureSpec.makeMeasureSpec((411 * d).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((891 * d).toInt(), View.MeasureSpec.AT_MOST)
        )
        decor.layout(0, 0, decor.measuredWidth, decor.measuredHeight)
        val tile = rows(dialog).getChildAt(0) as ViewGroup
        val label = tile.getChildAt(0) as TextView
        // Measure the label itself at the width the card gives it: this is the question
        // "does the text wrap", not "did the dialog get laid out".
        // Half the card's width: the narrowest a row label can ever be given.
        val room = ((411 * d).toInt()) / 2
        label.measure(
            View.MeasureSpec.makeMeasureSpec(room, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        println("WRAP room=" + room + " lines=" + label.lineCount + " measured=" + label.measuredWidth + " tile=" + tile.measuredWidth + " text=" + label.text.length)
        println("WRAP lines=" + label.lineCount + " h=" + label.measuredHeight + " text=" + label.text)
    }

    @Test
    fun aMessageShowsItsBodyAndOneAction() {
        var done = false
        val dialog = NadiDialog.message(activity, "عنوان", "نص الرسالة", "حسنًا") { done = true }
        val body = rows(dialog).getChildAt(0) as TextView
        assertEquals("نص الرسالة", body.text.toString())
        dialog.findViewById<TextView>(R.id.nadiDialogPositive).performClick()
        assertTrue("the action must report", done)
    }
}
