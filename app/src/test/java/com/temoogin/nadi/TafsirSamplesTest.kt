package com.temoogin.nadi

import android.content.Intent
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * آيات من أول المصحف وآخره ومن سورة قصيرة وسورة طويلة، في شاشة التفسير كما تفتح
 * من قائمة الآية في المصحف.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TafsirSamplesTest {

    private fun show(surah: Int, ayah: Int, name: String) {
        val intent = Intent(RuntimeEnvironment.getApplication(), TafsirActivity::class.java)
            .putExtra(TafsirActivity.EXTRA_SURAH, surah)
            .putExtra(TafsirActivity.EXTRA_AYAH, ayah)
        ScreenShot.captureWith(TafsirActivity::class.java, intent, name)
    }

    @Test fun firstVerse() = show(1, 1, "tafsir-1-1")
    @Test fun longSurah() = show(2, 255, "tafsir-2-255")
    @Test fun shortSurah() = show(94, 5, "tafsir-94-5")
    @Test fun lastVerse() = show(114, 6, "tafsir-114-6")
}
