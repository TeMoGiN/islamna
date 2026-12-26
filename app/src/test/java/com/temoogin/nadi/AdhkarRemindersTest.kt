package com.temoogin.nadi

import android.content.Context
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** شاشة تنبيهات الأذكار: كل التذكيرات شغالة، وصوت هادئ مع اهتزاز. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhkarRemindersTest {

    @Before
    fun setUp() {
        val sp = RuntimeEnvironment.getApplication().getSharedPreferences("nadi", Context.MODE_PRIVATE)
        sp.edit().putInt("accent_theme", 1).putString("adhkar_sound", AdhkarAlarm.SOUND_QUIET)
            .putBoolean("adhkar_vibrate", true).commit()
        for (item in AdhkarAlarm.ITEMS) sp.edit().putBoolean("adhkar_on_${item.key}", true).commit()
    }

    @Test
    fun allOn() {
        ScreenShot.capture(AdhkarRemindersActivity::class.java, "adhkar-reminders")
    }
}
