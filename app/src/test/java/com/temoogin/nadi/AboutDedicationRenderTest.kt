package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.FileOutputStream

/** صفحة «عن التطبيق» as it will read in the standalone copy. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AboutDedicationRenderTest {

    @Test
    fun aboutWithTheDedication() {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val a = Robolectric.buildActivity(AboutActivity::class.java).setup().get()
        ShadowLooper.idleMainLooper()

        val dedication = a.findViewById<TextView>(R.id.tvDedication)
        println("DEDICATION_TEXT=" + dedication.text.toString().replace("\n", " | "))
        println("DEDICATION_VISIBLE=" + (dedication.visibility == View.VISIBLE))

        val root = a.window.decorView
        val d = root.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        ShadowLooper.idleMainLooper()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        FileOutputStream(File("/downloads/islamna-about-dedication.png")).use {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        println("ABOUT_RENDERED")
    }
}
