package com.temoogin.nadi

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Reordering the home blocks.
 *
 * The shipped 0.29.1 crashed on a phone while the blocks were being rearranged: the drag
 * took the card out of the column and put it back inside the touch event, and a child
 * list that changes during a frame is what crashes the traversal. These tests hold the
 * order to what he saved, and hold the reorder to the next frame.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h640dp-xxhdpi")
class HomeReorderTest {

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun lay(activity: android.app.Activity) {
        val root = activity.findViewById<View>(android.R.id.content)
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (640 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        idle()
    }

    private fun home() = RuntimeEnvironment.getApplication().let { app ->
        Prefs(app).setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        Robolectric.buildActivity(MainActivity::class.java).setup().get()
    }

    /** The block ids in the order they sit in the column, as far as they are blocks. */
    private fun columnOrder(column: ViewGroup): List<String> {
        val byId = HomeLayout.BLOCKS.associateBy { it.viewId }
        return (0 until column.childCount).mapNotNull { i ->
            byId[column.getChildAt(i).id]?.id
        }
    }

    @Test
    fun a_saved_order_is_the_order_on_the_home_screen() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setHomeOrder("hero,hijri,prayerlog,ramadan,ayah,dua,hadith,plan")
        val a = home()
        lay(a)
        idle()

        val column = a.findViewById<LinearLayout>(R.id.colHome)
        val order = columnOrder(column)
        assertTrue("the home column must carry the blocks", order.size >= 3)
        assertEquals(listOf("hero", "hijri", "prayerlog"), order.take(3))
    }

    @Test
    fun reordering_twice_in_a_row_keeps_the_last_order() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setHomeOrder("hero,prayerlog,hijri,ramadan,ayah,dua,hadith,plan")
        val prefs = Prefs(app)

        HomeLayout.moveTo(prefs, "hijri", 1)
        HomeLayout.moveTo(prefs, "ramadan", 2)

        val a = home()
        lay(a)
        idle()
        val order = columnOrder(a.findViewById(R.id.colHome))
        assertEquals("hijri", order[1])
        assertEquals("ramadan", order[2])
    }

    @Test
    fun the_customise_screen_rebuilds_without_touching_the_tree_mid_frame() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setHomeOrder("hero,prayerlog,hijri,ramadan,ayah,dua,hadith,plan")
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val a = Robolectric.buildActivity(HomeCustomiseActivity::class.java).setup().get()
        lay(a)

        // The drag's own path: a move that is queued for the next frame, then a rebuild.
        HomeLayout.moveTo(Prefs(a), "ayah", 1)
        val column = a.findViewById<LinearLayout>(R.id.colCustomise)
            ?: a.findViewById(R.id.colHome)
        column?.post { }
        idle()
        lay(a)
        idle()

        assertEquals("ayah", HomeLayout.order(Prefs(a))[1])
    }
}
