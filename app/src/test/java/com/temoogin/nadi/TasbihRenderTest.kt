package com.temoogin.nadi

import android.content.Context
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The tasbih screen as it opens, and as it looks mid-count. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TasbihRenderTest {

    private fun prefs() = RuntimeEnvironment.getApplication()
        .getSharedPreferences("tasbih", Context.MODE_PRIVATE)

    @Test
    fun asItOpens() {
        prefs().edit().clear().commit()
        ScreenShot.capture(TasbihActivity::class.java, "tasbih-day")
    }

    @Test
    fun asItOpensNight() {
        prefs().edit().clear().commit()
        ScreenShot.capture(TasbihActivity::class.java, "tasbih-day-night", night = true)
    }

    @Test
    fun countedNight() {
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        prefs().edit()
            .putInt("count", 12).putInt("today", 12).putInt("goal", 33).putString("day", day)
            .commit()
        ScreenShot.capture(TasbihActivity::class.java, "tasbih-counted-night", night = true)
    }

    @Test
    fun goalReached() {
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        prefs().edit()
            .putInt("count", 33).putInt("today", 33).putInt("goal", 33).putString("day", day)
            .commit()
        ScreenShot.capture(TasbihActivity::class.java, "tasbih-done")
    }

    @Test
    fun midCount() {
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        prefs().edit()
            .putInt("count", 12).putInt("today", 12).putInt("goal", 33).putString("day", day)
            .commit()
        ScreenShot.capture(TasbihActivity::class.java, "tasbih-counted")
    }
}
