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
 * تخصيص الرئيسية: الشاشة، ثم الرئيسية بعد إخفاء كارت رمضان وترتيب آية اليوم قبل التاريخ.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeCustomiseTest {

    private val sp get() = RuntimeEnvironment.getApplication().getSharedPreferences("nadi", Context.MODE_PRIVATE)

    @Before
    fun setUp() {
        sp.edit().putInt("accent_theme", 1).remove("home_hide_ramadan").remove("home_order").commit()
    }

    @Test
    fun screen() {
        ScreenShot.capture(HomeCustomiseActivity::class.java, "home-customise")
    }

    @Test
    fun homeAfter() {
        sp.edit()
            .putBoolean("home_hide_ramadan", true)
            .putString("home_order", "hero,ayah,hijri,prayerlog,ramadan")
            .commit()
        ScreenShot.capture(MainActivity::class.java, "home-customised")
        sp.edit().remove("home_hide_ramadan").remove("home_order").commit()
    }
}
