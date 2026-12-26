package com.temoogin.nadi

import android.media.AudioAttributes
import android.media.MediaMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The adhan is media now: media attributes and a real media session. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class AdhanMediaTest {

    @Test fun theStreamIsMediaNotAlarm() {
        val service = Robolectric.buildService(AdhanService::class.java).create().get()
        val a = service.attrs()
        println("ATTRS usage=${a.usage} contentType=${a.contentType}")
        assertEquals(AudioAttributes.USAGE_MEDIA, a.usage)
        assertEquals(AudioAttributes.CONTENT_TYPE_MUSIC, a.contentType)
    }

    @Test fun theSessionCarriesArabicMetadataAndStop() {
        val service = Robolectric.buildService(AdhanService::class.java).create().get()
        service.startSession()
        val s = service.session
        assertNotNull("no media session", s)
        assertTrue("session not active", s!!.isActive)
        val title = service.sessionTitle
        val actions = service.sessionActions
        println("SESSION active=${s.isActive} title=$title actions=$actions")
        assertTrue("title not Arabic: $title", title != null && title.any { it in '\u0600'..'\u06FF' })
        assertTrue("no stop action", actions and android.media.session.PlaybackState.ACTION_STOP != 0L)
    }
}
