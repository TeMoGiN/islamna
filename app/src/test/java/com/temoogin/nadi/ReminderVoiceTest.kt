package com.temoogin.nadi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import android.app.AlarmManager
import java.util.Calendar
import java.util.TimeZone

/**
 * The spoken pre-prayer reminder: the moment it is due, the clip it looks for, and the
 * rule that keeps it quiet when the phone is.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-440dpi")
class ReminderVoiceTest {

    @Test
    fun theReminderIsTenMinutesBeforeEveryPrayer() {
        val app = RuntimeEnvironment.getApplication()
        val city = Cities.default(app)
        val tz = TimeZone.getTimeZone(city.timeZone)
        val cal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 14, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offset = tz.getOffset(cal.timeInMillis) / 3_600_000.0
        val times = PrayerMath.forDate(
            2026, 12, 14, city.latitude, city.longitude, offset, PrayerMath.Settings()
        )
        val midnight = cal.timeInMillis
        val hours = listOf(times.fajr, times.dhuhr, times.asr, times.maghrib, times.isha)
        assertEquals("the app schedules five prayers", 5, hours.size)
        assertEquals(PrayerAlarm.PRAYER_KEYS.size, hours.size)
        for (i in PrayerAlarm.PRAYER_KEYS.indices) {
            val at = midnight + Math.round(hours[i] * 3_600_000.0)
            val remindAt = PrayerAlarm.reminderAt(at, 10)
            assertEquals(
                "the reminder for ${PrayerAlarm.PRAYER_KEYS[i]} is not ten minutes before it",
                10 * 60_000L,
                at - remindAt
            )
            println("REMIND ${PrayerAlarm.PRAYER_KEYS[i]} prayer=$at reminder=$remindAt")
        }
        // the lead the app ships with is the ten minutes he asked for
        assertEquals("the default lead is not ten minutes", 10, Prefs(app).reminderMinutes())
    }

    @Test
    fun everyPrayerHasItsOwnClipInTheBuild() {
        val app = RuntimeEnvironment.getApplication()
        assertEquals(
            listOf("fajr", "dhuhr", "asr", "maghrib", "isha"),
            PrayerAlarm.PRAYER_KEYS
        )
        val bundled = app.assets.list(ReminderVoice.FOLDER)?.toSet() ?: emptySet()
        for (key in PrayerAlarm.PRAYER_KEYS) {
            assertTrue("$key.ogg is not in the build", bundled.contains("$key.ogg"))
            val size = app.assets.open("${ReminderVoice.FOLDER}/$key.ogg").use { it.readBytes().size }
            assertTrue("the clip for $key is empty", size > 10_000)
            println("CLIP $key bytes=$size")
        }
        assertEquals("reminders", ReminderVoice.FOLDER)
        // a key that is not a prayer has no clip, and nothing is invented for it
        assertFalse(ReminderVoice.hasClip(app, "tahajjud"))
    }

    @Test
    fun theCardComesAtTenMinutesAndTheVoiceAtFive() {
        val app = RuntimeEnvironment.getApplication()
        PrayerAlarm.scheduleAll(app)
        val am = app.getSystemService(AlarmManager::class.java)
        val booked = shadowOf(am).scheduledAlarms.mapNotNull { alarm ->
            val intent = shadowOf(alarm.operation).savedIntent ?: return@mapNotNull null
            Triple(intent, alarm.triggerAtTime, intent.getIntExtra("remind", 0))
        }
        var checked = 0
        for (key in PrayerAlarm.PRAYER_KEYS) {
            val mine = booked.filter { it.first.getStringExtra("key") == key }
            val prayer = mine.firstOrNull { it.third == 0 } ?: continue
            val prayerAt = prayer.second
            // Only the reminders that belong to this prayer: the schedule books today
            // and tomorrow, so filtering by the key alone picks up both pairs.
            val reminders = mine.filter { it.third > 0 && prayerAt - it.second in 1..700_000L }
            val times = reminders.map { it.second }.toSet()
            assertEquals(
                "the reminders for $key are not at ten and five minutes: $times vs $prayerAt",
                setOf(prayerAt - 600_000L, prayerAt - 300_000L),
                times
            )
            for ((intent, at, lead) in reminders) {
                val speaks = intent.getBooleanExtra("voice", false)
                assertEquals("the wrong reminder speaks for $key at $lead min", lead == 5, speaks)
                println("BOOKED $key lead=$lead at=$at voice=$speaks")
            }
            checked++
        }
        assertTrue("no prayer was booked ahead of the test clock", checked > 0)
    }

    @Test
    fun silentAndDoNotDisturbHoldTheVoiceBack() {
        val app = RuntimeEnvironment.getApplication()
        val audio = app.getSystemService(android.media.AudioManager::class.java)
        audio.ringerMode = android.media.AudioManager.RINGER_MODE_NORMAL
        val loud = ReminderVoice.heldBack(app)
        audio.ringerMode = android.media.AudioManager.RINGER_MODE_SILENT
        val silent = ReminderVoice.heldBack(app)
        audio.ringerMode = android.media.AudioManager.RINGER_MODE_VIBRATE
        val vibrate = ReminderVoice.heldBack(app)
        println("HELD normal=$loud silent=$silent vibrate=$vibrate")
        assertFalse("a phone on normal must not hold the voice back", loud)
        assertTrue("silent must hold the voice back", silent)
        assertTrue("vibrate must hold the voice back", vibrate)
    }
}
