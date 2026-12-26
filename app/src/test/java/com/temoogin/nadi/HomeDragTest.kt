package com.temoogin.nadi

import android.content.Context
import android.view.MotionEvent
import android.view.ViewGroup
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** السحب في تخصيص الرئيسية: سحب سطر «كارت رمضان» لأول قايمة المحتوى. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeDragTest {

    @Test
    fun dragMovesTheBlock() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putInt("accent_theme", 1).remove("home_order").commit()
        val activity = Robolectric.buildActivity(HomeCustomiseActivity::class.java).setup().get()
        val root = activity.window.decorView
        root.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(1233, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(2673, android.view.View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, 1233, 2673)
        val column = activity.findViewById<ViewGroup>(R.id.colCustomise)
        println("COLUMN h=${column.height} child0.top=${if (column.childCount > 0) column.getChildAt(0).top else -1}")
        println("ORDER before=${HomeLayout.order(Prefs(activity))}")
        // the last row is كارت رمضان; drag its handle up to the second row
        val row = column.getChildAt(column.childCount - 2) as ViewGroup
        val handle = row.getChildAt(row.childCount - 1)
        val loc = IntArray(2)
        column.getLocationOnScreen(loc)
        val down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, handle.left + 4f, handle.top + 4f, 0)
        val move = MotionEvent.obtain(0, 60, MotionEvent.ACTION_MOVE, 10f, loc[1] + 260f, 0)
        val up = MotionEvent.obtain(0, 120, MotionEvent.ACTION_UP, 10f, loc[1] + 260f, 0)
        handle.dispatchTouchEvent(down)
        handle.dispatchTouchEvent(move)
        handle.dispatchTouchEvent(up)
        println("ORDER after=${HomeLayout.order(Prefs(activity))}")
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit().remove("home_order").commit()
    }
}
