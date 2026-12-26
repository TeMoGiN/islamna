package com.temoogin.nadi

import android.app.NotificationManager
import android.content.Context
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * The phone is in English, the app is set to Arabic: every notification title and
 * every channel name must still come out Arabic. That is the bug he saw.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class NotificationLanguageTest {

    private fun hasArabic(s: String?) = s != null && s.any { it in '\u0600'..'\u06FF' }

    @Test fun titlesAndChannelsFollowTheAppNotThePhone() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setLanguage("ar")

        val titles = listOf(
            R.string.waking_adhkar,
            R.string.adhan_playing_title,
            R.string.adhan_playing_text,
            R.string.kahf_notification_title,
            R.string.khatma_reminder_title,
            R.string.listen_channel,
            R.string.memorise_title,
            R.string.reminder_voice_title,
            R.string.channel_adhkar,
            R.string.channel_reminder,
            R.string.channel_adhan_play,
            R.string.sound_notify
        )
        for (id in titles) {
            val text = AppText.s(app, id)
            println("TITLE ${app.resources.getResourceEntryName(id)} = $text")
            assertTrue("not Arabic: ${app.resources.getResourceEntryName(id)} = $text", hasArabic(text))
        }

        PrayerAlarm.ensureChannels(app)
        AdhkarAlarm.ensureChannel(app)
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = shadowOf(nm).notificationChannels
        println("CHANNELS ${channels.size}")
        for (c in channels) {
            println("CHANNEL ${c.id} = ${c.name}")
            assertTrue("channel not Arabic: ${c.id} = ${c.name}", hasArabic(c.name.toString()))
        }
        assertTrue("no channels were created", channels.isNotEmpty())
    }
}
