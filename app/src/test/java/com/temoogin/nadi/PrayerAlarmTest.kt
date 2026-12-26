package com.temoogin.nadi

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * The per-prayer adhan switch, run against the real receiver, the real prefs and
 * the real notification path. The only thing replaced is the audio start itself,
 * so "no audio" is proven by the start never being attempted.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrayerAlarmTest {

    private val keys = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")

    /** Records whether the audio was started, and what the screen looked like at that moment. */
    private class RecordingReceiver(private val context: Context) : PrayerReceiver() {
        var started = 0
        var notificationAtStart = -1
        var throwOnStart = false
        override fun startAdhan(context: Context, notifId: Int) {
            started++
            notificationAtStart = shadowOf(
                context.getSystemService(NotificationManager::class.java)
            ).size()
            if (throwOnStart) throw RuntimeException("start refused")
        }
    }

    private fun fire(key: String): RecordingReceiver {
        val ctx = RuntimeEnvironment.getApplication()
        val receiver = RecordingReceiver(ctx)
        val intent = Intent(ctx, PrayerReceiver::class.java).apply {
            putExtra("key", key)
            putExtra("name", "prayer-$key")
            putExtra("place", "الإسكندرية")
            putExtra("time", "٦:٢٢ م")
        }
        receiver.onReceive(ctx, intent)
        return receiver
    }

    private fun notifications(ctx: Context) =
        shadowOf(ctx.getSystemService(NotificationManager::class.java)).size()

    @Test
    fun defaultsAreAllOn() {
        val prefs = Prefs(RuntimeEnvironment.getApplication())
        for (k in keys) assertTrue("$k should default to adhan", prefs.alarmOn(k))
    }

    @Test
    fun theChoiceSurvivesRestart() {
        val ctx = RuntimeEnvironment.getApplication()
        Prefs(ctx).setAlarmOn("fajr", false)
        // a fresh Prefs instance reads the file again, as a new process would
        val after = Prefs(ctx)
        assertFalse("fajr stays off", after.alarmOn("fajr"))
        for (k in keys - "fajr") assertTrue("$k stays on", after.alarmOn(k))
    }

    @Test
    fun everyPrayerSilentStartsNoAudioAndStillShowsTheCard() {
        val ctx = RuntimeEnvironment.getApplication()
        for (k in keys) {
            Prefs(ctx).setAlarmOn(k, false)
            val before = notifications(ctx)
            val r = fire(k)
            assertEquals("$k: audio must not be started at all", 0, r.started)
            assertTrue("$k: the card must still be posted", notifications(ctx) > before)
            println("SILENT $k -> started=${r.started} notifications=${notifications(ctx)}")
        }
    }

    @Test
    fun everyPrayerOnStartsAudioAndShowsTheCard() {
        val ctx = RuntimeEnvironment.getApplication()
        for (k in keys) {
            Prefs(ctx).setAlarmOn(k, true)
            val r = fire(k)
            assertEquals("$k: audio started once", 1, r.started)
            assertTrue("$k: the card is posted", notifications(ctx) > 0)
            println("ADHAN $k -> started=${r.started} notifications=${notifications(ctx)}")
        }
    }

    @Test
    fun theCardIsAlreadyPostedWhenTheAudioStarts() {
        val ctx = RuntimeEnvironment.getApplication()
        Prefs(ctx).setAlarmOn("maghrib", true)
        val r = fire("maghrib")
        assertEquals(1, r.started)
        assertTrue(
            "the card must exist before the service is asked to start (was ${r.notificationAtStart})",
            r.notificationAtStart > 0
        )
        println("ORDER maghrib -> notifications at the moment of start=${r.notificationAtStart}")
    }

    @Test
    fun aRefusedStartStillLeavesTheCard() {
        val ctx = RuntimeEnvironment.getApplication()
        Prefs(ctx).setAlarmOn("isha", true)
        val receiver = RecordingReceiver(ctx).apply { throwOnStart = true }
        val intent = Intent(ctx, PrayerReceiver::class.java).apply {
            putExtra("key", "isha")
            putExtra("name", "prayer-isha")
            putExtra("place", "الإسكندرية")
            putExtra("time", "٨:٠٠ م")
        }
        receiver.onReceive(ctx, intent)
        assertEquals(1, receiver.started)
        assertNotNull(shadowOf(ctx.getSystemService(NotificationManager::class.java)).allNotifications)
        assertTrue("the card survives a refused service start", notifications(ctx) > 0)
        println("REFUSED isha -> started=${receiver.started} notifications=${notifications(ctx)}")
    }
}
