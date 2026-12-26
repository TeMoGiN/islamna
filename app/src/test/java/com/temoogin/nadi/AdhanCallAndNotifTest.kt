package com.temoogin.nadi

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/** إشعار واحد للأذان، وإشعار «يشتغل» مايطلعش قبل ما نتأكد إن مفيش مكالمة. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class AdhanCallAndNotifTest {

    private fun app(): Context = RuntimeEnvironment.getApplication()

    @Test
    fun thePrayerCardIdTravelsWithTheService() {
        AdhanService.start(app(), notifId = 1234)
        val started = Shadows.shadowOf(app() as android.app.Application).nextStartedService
        assertTrue("service was not started", started != null)
        assertEquals(1234, started!!.getIntExtra(AdhanService.EXTRA_NOTIF_ID, -1))
        println("NOTIF_ID_IN_INTENT=" + started.getIntExtra(AdhanService.EXTRA_NOTIF_ID, -1))
    }

    @org.junit.Before
    fun reset() { AdhanService.starts = 0; AdhanService.playing = false }

    @Test
    fun noPlayingCardIsAnnouncedDuringACall() {
        val am = app().getSystemService(AudioManager::class.java)
        am.mode = AudioManager.MODE_IN_CALL

        val service = Robolectric.buildService(AdhanService::class.java).create().get()
        val intent = Intent(app(), AdhanService::class.java)
        service.onStartCommand(intent, 0, 1)

        println("STARTS_DURING_CALL=" + AdhanService.starts + " playing=" + AdhanService.playing)
        assertEquals("the audio must never start during a call", 0, AdhanService.starts)
        assertFalse(AdhanService.playing)
    }

    @Test
    fun theCardIsAnnouncedWhenThereIsNoCall() {
        val am = app().getSystemService(AudioManager::class.java)
        am.mode = AudioManager.MODE_NORMAL
        val service = Robolectric.buildService(AdhanService::class.java).create().get()
        service.onStartCommand(Intent(app(), AdhanService::class.java), 0, 1)
        println("STARTS_NO_CALL=" + AdhanService.starts)
        assertTrue("outside a call the audio is started", AdhanService.starts >= 1)
    }
}
