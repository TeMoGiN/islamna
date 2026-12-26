package com.temoogin.nadi

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/** 0.28.24: the tafsir screen reading real text, the adhan sounds screen, and settings. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FinalRenderTest {

    private val app get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis())
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putBoolean("simple_mode", false).putInt("accent_theme", 0).commit()
    }

    @Test fun tafsirDay() = tafsir(false)
    @Test fun tafsirNight() = tafsir(true)

    private fun tafsir(night: Boolean) {
        val intent = Intent(app, TafsirActivity::class.java)
            .putExtra(TafsirActivity.EXTRA_SURAH, 2)
            .putExtra(TafsirActivity.EXTRA_AYAH, 255)
        ScreenShot.captureWith(TafsirActivity::class.java, intent, "final-tafsir${if (night) "-night" else ""}", night = night) { a ->
            var waited = 0
            var body = a.findViewById<TextView>(R.id.tvTafsirBody)
            while ((body == null || body.text.isEmpty()) && waited < 120) {
                Thread.sleep(100); ShadowLooper.idleMainLooper(); waited += 100
                body = a.findViewById(R.id.tvTafsirBody)
            }
            println("TAFSIR len=${body?.text?.length} head=${body?.text?.take(70)} waited=${waited}")
        }
    }

    @Test fun adhanDay() { ScreenShot.capture(AdhanSoundActivity::class.java, "final-adhan") }
    @Test fun adhanNight() { ScreenShot.capture(AdhanSoundActivity::class.java, "final-adhan-night", night = true) }
    @Test fun settingsDay() { ScreenShot.capture(SettingsActivity::class.java, "final-settings") }
    @Test fun settingsNight() { ScreenShot.capture(SettingsActivity::class.java, "final-settings-night", night = true) }
}
