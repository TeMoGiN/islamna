package com.temoogin.nadi

import android.content.Context
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * شاشة الصلاة بعد إضافة زرار الأذان/صامت في كل صف: الحالة الافتراضية (كله أذان)،
 * وبعد إيقاف أذان الفجر والعشاء، عشان يتشاف الحالتين في صف واحد.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PrayerRowsTest {

    private val app get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putInt("accent_theme", 1)
            .putBoolean("alarm_fajr", true)
            .putBoolean("alarm_isha", true)
            .commit()
    }

    @Test
    fun allOn() {
        ScreenShot.capture(PrayerActivity::class.java, "prayer-after")
    }

    @Test
    fun twoOff() {
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putBoolean("alarm_fajr", false)
            .putBoolean("alarm_isha", false)
            .commit()
        ScreenShot.capture(PrayerActivity::class.java, "prayer-after-off")
    }
}
