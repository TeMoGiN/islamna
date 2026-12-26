package com.temoogin.nadi

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Proves the shared capture helper works on a real screen, day and night. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenShotSmokeTest {

    @Test
    fun homeDay() {
        ScreenShot.capture(MainActivity::class.java, "home-day", night = false)
    }

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
    fun homeNight() {
        ScreenShot.capture(MainActivity::class.java, "home-night", night = true)
    }
}
