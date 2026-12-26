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
 * The nine approved screens in the ordinary mode, day and night, with no theme chosen.
 * Rendered on two trees (before and after a patch) so the two sets can be diffed pixel
 * by pixel: the default theme has to leave every one of them exactly as it was.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Base21RenderTest {

    private val app get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis())
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putBoolean("simple_mode", false).commit()
    }

    private fun morning(): Intent = Intent(app, AdhkarActivity::class.java)
        .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING)

    private fun study(mode: String): Intent = Intent(app, StudyActivity::class.java)
        .putExtra(StudyActivity.EXTRA_MODE, mode)

    private fun shot(cls: Class<out android.app.Activity>, name: String, night: Boolean) {
        val n = if (night) "$name-night" else name
        ScreenShot.capture(cls, "b21-$n", night = night)
    }

    private fun shotWith(cls: Class<out android.app.Activity>, intent: Intent, name: String, night: Boolean) {
        val n = if (night) "$name-night" else name
        ScreenShot.captureWith(cls, intent, "b21-$n", night = night)
    }

    @Test fun homeDay() = shot(MainActivity::class.java, "home", false)
    @Test fun homeNight() = shot(MainActivity::class.java, "home", true)
    @Test fun prayerDay() = shot(PrayerActivity::class.java, "prayer", false)
    @Test fun prayerNight() = shot(PrayerActivity::class.java, "prayer", true)
    @Test fun sectionsDay() = shot(SectionsActivity::class.java, "sections", false)
    @Test fun sectionsNight() = shot(SectionsActivity::class.java, "sections", true)
    @Test fun quranDay() = shot(QuranActivity::class.java, "quran", false)
    @Test fun quranNight() = shot(QuranActivity::class.java, "quran", true)
    @Test fun tasbihDay() = shot(TasbihActivity::class.java, "tasbih", false)
    @Test fun tasbihNight() = shot(TasbihActivity::class.java, "tasbih", true)
    @Test fun backupDay() = shot(BackupActivity::class.java, "backup", false)
    @Test fun backupNight() = shot(BackupActivity::class.java, "backup", true)
    @Test fun hijriDay() = shot(HijriCalendarActivity::class.java, "hijri", false)
    @Test fun hijriNight() = shot(HijriCalendarActivity::class.java, "hijri", true)

    @Test fun adhkarDay() = shotWith(AdhkarActivity::class.java, morning(), "adhkar", false)
    @Test fun adhkarNight() = shotWith(AdhkarActivity::class.java, morning(), "adhkar", true)
    @Test fun topicsDay() = shotWith(StudyActivity::class.java, study(StudyActivity.MODE_TOPICS), "topics", false)
    @Test fun topicsNight() = shotWith(StudyActivity::class.java, study(StudyActivity.MODE_TOPICS), "topics", true)
}
