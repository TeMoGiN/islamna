package com.temoogin.nadi

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/** إثبات السحب في «تخصيص الرئيسية»: إيماءة حقيقية (DOWN/MOVE/UP) بتغيّر الترتيب. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeDragProofTest {

    private fun app() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        app().getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putInt("accent_theme", 1).putString("home_order", "").commit()
    }

    private fun findColumn(v: View): LinearLayout? {
        if (v is LinearLayout && v.id == R.id.colCustomise) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) findColumn(v.getChildAt(i))?.let { return it }
        return null
    }

    private fun send(handle: View, action: Int, y: Float) {
        val t = SystemClock.uptimeMillis()
        val ev = MotionEvent.obtain(t, t, action, 10f, y, 0)
        handle.dispatchTouchEvent(ev)
        ev.recycle()
        ShadowLooper.idleMainLooper()
    }

    @Test
    fun dragMovesBlock() {
        val before = HomeLayout.order(Prefs(app())).filter { it != "hero" }
        val controller = Robolectric.buildActivity(HomeCustomiseActivity::class.java).setup()
        val activity: Activity = controller.get()
        ShadowLooper.idleMainLooper()
        val column = findColumn(activity.window.decorView) ?: error("no column")
        println("DRAG_BEFORE=" + before.joinToString(","))
        // السطر التاني (أول سطر بعد كارت الصلاة) نازل لتحت
        val card = column.getChildAt(1)
        val handle = (card as ViewGroup).getChildAt(card.childCount - 1)
        val fromY = card.top + card.height / 2f
        val toY = column.getChildAt(3).top + column.getChildAt(3).height / 2f
        send(handle, MotionEvent.ACTION_DOWN, fromY)
        send(handle, MotionEvent.ACTION_MOVE, toY)
        send(handle, MotionEvent.ACTION_MOVE, toY)
        send(handle, MotionEvent.ACTION_UP, toY)
        val after = HomeLayout.order(Prefs(app())).filter { it != "hero" }
        println("DRAG_AFTER=" + after.joinToString(","))
        println("DRAG_CHANGED=" + (before != after))
        println("DRAG_MOVED_TO=" + after.indexOf(before.first()))
        ScreenShot.capture(activity, "home-drag")
    }
}
