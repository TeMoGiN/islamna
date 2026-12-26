package com.temoogin.nadi

import android.content.Context
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** الوضع الميسّر: هل المقياس يتغيّر فعلًا على الشاشة اللي فيها المفتاح؟ */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SimpleModeTest {

    private fun set(on: Boolean) {
        RuntimeEnvironment.getApplication().getSharedPreferences("nadi", Context.MODE_PRIVATE)
            .edit().putBoolean("simple_mode", on).commit()
    }

    @Test
    fun measure() {
        set(false)
        val off = Robolectric.buildActivity(SectionsActivity::class.java).setup().get()
        val offScale = off.resources.displayMetrics.scaledDensity
        val density = off.resources.displayMetrics.density
        off.finish()

        set(true)
        val on = Robolectric.buildActivity(SectionsActivity::class.java).setup().get()
        val onScale = on.resources.displayMetrics.scaledDensity
        println("SIMPLE_OFF=" + offScale + " SIMPLE_ON=" + onScale + " DENSITY=" + density)
        on.finish()

        set(false)
    }

    @Test
    fun renders() {
        set(false)
        ScreenShot.capture(SectionsActivity::class.java, "sections-normal")
        set(true)
        ScreenShot.capture(SectionsActivity::class.java, "sections-simple")
        set(false)
    }

    @Test
    fun quranList() {
        set(false)
        ScreenShot.capture(QuranActivity::class.java, "quran-normal")
        set(true)
        ScreenShot.capture(QuranActivity::class.java, "quran-simple")
        set(false)
    }

    @Test
    fun mushaf() {
        val intent = android.content.Intent(RuntimeEnvironment.getApplication(), MushafActivity::class.java)
            .putExtra(MushafActivity.EXTRA_PAGE, 1)
        set(false)
        ScreenShot.captureWith(MushafActivity::class.java, intent, "mushaf-normal")
        set(true)
        ScreenShot.captureWith(MushafActivity::class.java, intent, "mushaf-simple")
        set(false)
    }
}
