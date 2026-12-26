package com.temoogin.nadi

import android.content.Intent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** طلب تشغيل جديد أثناء التشغيل لازم يتطبّق: تغيير السورة والقارئ. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class ListenServiceTest {

    @Before
    fun setUp() {
        ListenService.playing = false
        ListenService.surah = 1
        ListenService.ayah = 1
        ListenService.starts = 0
        ListenService.lastError = null
    }

    @After
    fun tearDown() {
        ListenService.playing = false
        ListenService.starts = 0
    }

    private fun send(service: ListenService, surah: Int, ayah: Int) {
        val intent = Intent(RuntimeEnvironment.getApplication(), ListenService::class.java)
            .setAction(ListenService.ACTION_PLAY)
            .putExtra(ListenService.EXTRA_SURAH, surah)
            .putExtra(ListenService.EXTRA_AYAH, ayah)
        service.onStartCommand(intent, 0, 1)
    }

    @Test
    fun aPlayRequestWhilePlayingIsApplied() {
        val service = Robolectric.buildService(ListenService::class.java).create().get()
        // The state the screen leaves behind when the recitation is already running.
        ListenService.playing = true
        ListenService.surah = 1
        ListenService.ayah = 1

        send(service, 5, 2)

        assertEquals(5, ListenService.surah)
        assertEquals(2, ListenService.ayah)
        // Before the fix start() returned on `if (playing) return` and this stayed 0:
        // the next-surah button and the reciter switch did nothing at all.
        assertTrue("start() was not reached", ListenService.starts >= 1)
        println("LISTEN_APPLIED surah=" + ListenService.surah + " ayah=" + ListenService.ayah + " starts=" + ListenService.starts)
    }

    @Test
    fun aPlayRequestWhilePausedStarts() {
        val service = Robolectric.buildService(ListenService::class.java).create().get()
        ListenService.playing = false
        send(service, 3, 7)
        assertEquals(3, ListenService.surah)
        assertEquals(7, ListenService.ayah)
        assertTrue(ListenService.starts >= 1)
        println("LISTEN_PAUSED_START starts=" + ListenService.starts)
    }

    /**
     * The state on his screenshot: a fresh service, nothing played yet, the screen asks
     * for Al-An'am ayah 1. It must reach start() — and it does, which is why the failure
     * was not here but in the address the reciter points at (ReciterSourceTest).
     */
    @Test
    fun theFirstPlayOnAFreshServiceStarts() {
        val service = Robolectric.buildService(ListenService::class.java).create().get()
        ListenService.playing = false
        ListenService.surah = 1
        ListenService.ayah = 1

        send(service, 6, 1)

        assertEquals(6, ListenService.surah)
        assertEquals(1, ListenService.ayah)
        assertTrue("the first play never reached start()", ListenService.starts >= 1)
        println("LISTEN_FRESH_START starts=" + ListenService.starts + " surah=" + ListenService.surah)
    }
}
