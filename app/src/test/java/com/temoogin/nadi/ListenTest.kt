package com.temoogin.nadi

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** الاستماع: عناوين التلاوة والملفات المحلية، ثم رندر الشاشة. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListenTest {

    @Before
    fun setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("nadi", Context.MODE_PRIVATE)
            .edit().putInt("accent_theme", 1).commit()
    }

    @Test
    fun addresses() {
        val ctx = RuntimeEnvironment.getApplication()
        assertEquals(13, Reciters.all.size)
        // The reciter the app offers is the Mujawwad edition; the Teacher_128 one it
        // used before is no longer in the list, so the old expectation was stale.
        val minshawi = Reciters.byId("ar.minshawi.mujawwad")
        assertEquals(
            "https://everyayah.com/data/Minshawy_Mujawwad_192kbps/001001.mp3",
            Reciters.url(ctx, minshawi, 1, 1)
        )
        val warsh = Reciters.byId("warsh.dosary")
        assertEquals(
            "https://everyayah.com/data/warsh/warsh_ibrahim_aldosary_128kbps/002255.mp3",
            Reciters.url(ctx, warsh, 2, 255)
        )
        val afasy = Reciters.byId("ar.alafasy")
        // 7 ayahs of al-Fatihah come before al-Baqarah, so 2:255 is ayah 262 of the mushaf.
        assertEquals(
            "https://cdn.islamic.network/quran/audio/128/ar.alafasy/262.mp3",
            Reciters.url(ctx, afasy, 2, 255)
        )
        val store = AudioStore.file(ctx, afasy, 2, 255)
        assertEquals("255.mp3", store.name)
        assertEquals("002", store.parentFile?.name)
        println("LISTEN_URL_OK")
    }

    @Test
    fun screen() {
        ScreenShot.capture(ListenActivity::class.java, "listen")
    }

    @Test
    fun errorState() {
        // A press that cannot play must say so on the screen, not look like a dead button.
        ListenService.lastError = "تعذّر التشغيل. تحقّق من الاتصال، أو حمّل السورة للاستماع بدون إنترنت."
        ListenService.playing = false
        try {
            ScreenShot.capture(ListenActivity::class.java, "listen-error")
        } finally {
            ListenService.lastError = null
        }
    }

    @Test
    fun night() {
        ScreenShot.capture(ListenActivity::class.java, "listen-night", night = true)
    }
}
