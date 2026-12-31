package com.temoogin.nadi

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * المرحلة الخامسة: القصص والدرس، نهارًا وليلًا.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Stage5ScreensRenderTest {

    private val dir = File("/tmp/stage5").apply { mkdirs() }

    private fun shot(name: String, night: Boolean, cls: Class<out Activity>) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(night)
        AppCompatDelegate.setDefaultNightMode(
            if (night) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        val c = Robolectric.buildActivity(cls).setup()
        val a = c.get()
        val root = a.window.decorView
        val d = a.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(if (night) ScreenShot.NIGHT_PAPER else ScreenShot.DAY_PAPER)
        root.draw(canvas)
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("STAGE5 $name")
        c.pause().stop().destroy()
    }

    @Test fun qasasDay() = shot("qasas-day", false, QasasActivity::class.java)
    @Test fun qasasNight() = shot("qasas-night", true, QasasActivity::class.java)

    @Test fun lessonDay() {
        val i = android.content.Intent(RuntimeEnvironment.getApplication(), QasasLessonActivity::class.java)
            .putExtra(QasasLessonActivity.EXTRA_STORY, "musa")
            .putExtra(QasasLessonActivity.EXTRA_LESSON, 1)
        shotWith("lesson-day", false, i)
    }

    private fun shotWith(name: String, night: Boolean, intent: android.content.Intent) {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(night)
        AppCompatDelegate.setDefaultNightMode(
            if (night) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        val c = Robolectric.buildActivity(QasasLessonActivity::class.java, intent).setup()
        val a = c.get()
        val root = a.window.decorView
        val d = a.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(if (night) ScreenShot.NIGHT_PAPER else ScreenShot.DAY_PAPER)
        root.draw(canvas)
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("STAGE5 $name")
        c.pause().stop().destroy()
    }
}
