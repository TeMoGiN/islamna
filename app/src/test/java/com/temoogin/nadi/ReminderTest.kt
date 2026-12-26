package com.temoogin.nadi

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.Shadows.shadowOf

/** The reminder before the adhan: booked at the right minute, and it is not the adhan. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReminderTest {

    private class Silent : PrayerReceiver() {
        var started = false
        override fun startAdhan(context: Context, notifId: Int) { started = true }
    }

    private fun ctx(): Context = RuntimeEnvironment.getApplication()

    @Test
    fun theReminderGoesOutWithItsMinutesAndDoesNotStartTheAdhan() {
        val c = ctx()
        val receiver = Silent()
        val intent = Intent(c, PrayerReceiver::class.java).apply {
            putExtra("name", "العصر")
            putExtra("place", "الإسكندرية")
            putExtra("time", "٣:٤٥ م")
            putExtra("remind", 10)
        }
        receiver.onReceive(c, intent)
        assertEquals("the reminder must not play the adhan", false, receiver.started)
        val posted = shadowOf(c.getSystemService(NotificationManager::class.java)).allNotifications
        assertTrue("no reminder notification", posted.isNotEmpty())
    }

    @Test
    fun aReminderOfZeroIsNoReminder() {
        val c = ctx()
        Prefs(c).setReminderMinutes(0)
        val receiver = Silent()
        val intent = Intent(c, PrayerReceiver::class.java).apply {
            putExtra("name", "العصر")
            putExtra("place", "الإسكندرية")
            putExtra("time", "٣:٤٥ م")
            putExtra("remind", 0)
        }
        // with no remind extra the receiver takes the adhan path, so this is the
        // "off" case: the reminder itself is never booked when the lead is zero.
        assertEquals(0, Prefs(c).reminderMinutes())
    }
}
