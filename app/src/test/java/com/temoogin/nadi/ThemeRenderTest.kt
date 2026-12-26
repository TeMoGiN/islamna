package com.temoogin.nadi

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * patch21: the two new accents (1 = فيروزي #0F6F73, 2 = ذهبي #8A6A28) on the screens
 * that carry an accent fill — backup's export button, the prayer tab, the hijri today
 * cell and the sections screen — day and night.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThemeRenderTest {

    private val app get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis())
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putBoolean("simple_mode", false).commit()
    }

    private fun accent(a: Int) {
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putInt("accent_theme", a).commit()
    }

    private fun shot(cls: Class<out android.app.Activity>, screen: String, a: Int, night: Boolean) {
        accent(a)
        val tag = (if (a == 1) "teal" else "gold") + "-" + screen + (if (night) "-night" else "")
        ScreenShot.capture(cls, "t21-$tag", night = night)
    }

    @Test fun tealDay() {
        shot(BackupActivity::class.java, "backup", 1, false)
        shot(PrayerActivity::class.java, "prayer", 1, false)
        shot(HijriCalendarActivity::class.java, "hijri", 1, false)
        shot(SectionsActivity::class.java, "sections", 1, false)
        shot(TasbihActivity::class.java, "tasbih", 1, false)
    }

    @Test fun goldDay() {
        shot(BackupActivity::class.java, "backup", 2, false)
        shot(PrayerActivity::class.java, "prayer", 2, false)
        shot(HijriCalendarActivity::class.java, "hijri", 2, false)
        shot(SectionsActivity::class.java, "sections", 2, false)
        shot(TasbihActivity::class.java, "tasbih", 2, false)
    }

    @Test fun tealNight() {
        shot(BackupActivity::class.java, "backup", 1, true)
        shot(PrayerActivity::class.java, "prayer", 1, true)
        shot(HijriCalendarActivity::class.java, "hijri", 1, true)
        shot(SectionsActivity::class.java, "sections", 1, true)
        shot(TasbihActivity::class.java, "tasbih", 1, true)
    }

    @Test fun goldNight() {
        shot(BackupActivity::class.java, "backup", 2, true)
        shot(PrayerActivity::class.java, "prayer", 2, true)
        shot(HijriCalendarActivity::class.java, "hijri", 2, true)
        shot(SectionsActivity::class.java, "sections", 2, true)
        shot(TasbihActivity::class.java, "tasbih", 2, true)
    }
}
