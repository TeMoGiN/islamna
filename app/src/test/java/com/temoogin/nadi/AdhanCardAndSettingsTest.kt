package com.temoogin.nadi

import android.content.Context
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** بطاقة الأذان على الرئيسية، والإعدادات بعد نقل المدخلات، والأقسام بعد إزالة البلوكين. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhanCardAndSettingsTest {

    @Before
    fun setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("nadi", Context.MODE_PRIVATE)
            .edit().putInt("accent_theme", 1).commit()
    }

    @Test
    fun homeWithAdhanCard() {
        AdhanService.playing = true
        try {
            ScreenShot.capture(MainActivity::class.java, "home-adhan-card")
        } finally {
            AdhanService.playing = false
        }
    }

    @Test
    fun settings() {
        ScreenShot.capture(SettingsActivity::class.java, "settings-entries")
    }

    @Test
    fun sections() {
        ScreenShot.capture(SectionsActivity::class.java, "sections-clean")
    }
}
