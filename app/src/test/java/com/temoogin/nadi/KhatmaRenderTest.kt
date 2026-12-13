package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * الختمات as it draws: on pace, behind after a missed day with the share re-split, and
 * with one khatma already finished so the log is not empty.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class KhatmaRenderTest {

    private fun seed(target: Int, pages: Int) {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("khatma", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        Khatma.setTarget(app, target)
        for (p in 1..pages) Khatma.recordPage(app, p)
    }

    private fun shoot(name: String) {
        val controller = Robolectric.buildActivity(KhatmaActivity::class.java).setup()
        val activity = controller.get()
        val root = activity.findViewById<View>(android.R.id.content)
        root.measure(
            View.MeasureSpec.makeMeasureSpec((411 * activity.resources.displayMetrics.density).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((891 * activity.resources.displayMetrics.density).toInt(), View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)
        val bmp = Bitmap.createBitmap(root.measuredWidth, root.measuredHeight, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val state = Khatma.state(activity)
        println("SHOT $name read=${state.read} goal=${state.monthGoal} perDay=${state.perDay} ahead=${state.ahead} log=${state.log}")
    }

    @Test
    fun onPace() {
        seed(target = 1, pages = 235)
        shoot("khatma-onpace")
    }

    @Test
    fun behindAfterAMissedDay() {
        seed(target = 1, pages = 180)
        shoot("khatma-behind")
    }

    /** Nothing chosen yet: the screen asks for a number and shows no figures at all. */
    @Test
    fun beforeATargetIsChosen() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("khatma", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        Khatma.setTarget(app, 0)
        shoot("khatma-unset")
    }

    @Test
    fun withAFinishedKhatma() {
        seed(target = 2, pages = 610)
        shoot("khatma-log")
    }
}
