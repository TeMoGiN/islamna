package com.temoogin.nadi

import android.app.AlarmManager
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
import java.util.Calendar

/**
 * The five adhkar reminders: two he sets by the clock (sleep and waking) and three
 * that ride on a prayer (morning on fajr, evening on asr, after-prayer on every
 * prayer). One switch each, and a notification that opens the screen it belongs to.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdhkarAlarmTest {

    private fun ctx(): Context = RuntimeEnvironment.getApplication()

    /** Every alarm this app has booked, as (request code, hour, minute). */
    private fun booked(): List<Triple<Int, Int, Int>> {
        val am = ctx().getSystemService(AlarmManager::class.java)
        return shadowOf(am).scheduledAlarms.map { alarm ->
            val cal = Calendar.getInstance()
            cal.timeInMillis = alarm.triggerAtTime
            Triple(
                shadowOf(alarm.operation).requestCode,
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE)
            )
        }
    }

    /** The reminders booked at a clock time of their own: REQ_BASE + index. */
    private fun adhkarAlarms(): List<Triple<Int, Int, Int>> =
        booked().filter { it.first in 6100..6199 }

    private fun untied() = AdhkarAlarm.ITEMS.filter { it.tied == null }

    @Test
    fun allFourAreOnByDefault() {
        val prefs = Prefs(ctx())
        for (item in AdhkarAlarm.ITEMS) {
            assertTrue("${item.key} defaults to on", prefs.adhkarOn(item.key))
        }
    }

    @Test
    fun theSwitchesAndTimesSurviveRestart() {
        val c = ctx()
        Prefs(c).setAdhkarOn("evening", false)
        Prefs(c).setAdhkarTime("morning", 6, 45)
        // a fresh Prefs reads the file again, as a new process would
        val after = Prefs(c)
        assertFalse("evening stays off", after.adhkarOn("evening"))
        assertEquals(6, after.adhkarHour("morning", 7))
        assertEquals(45, after.adhkarMinute("morning", 35))
        assertTrue("morning stays on", after.adhkarOn("morning"))
    }

    @Test
    fun theClockRemindersAreBookedAtTheirOwnTimes() {
        val c = ctx()
        for (item in AdhkarAlarm.ITEMS) Prefs(c).setAdhkarOn(item.key, true)
        AdhkarAlarm.scheduleAll(c)
        val booked = adhkarAlarms()
        // Only the two he sets by the clock: the other three are booked with the
        // prayers by bookTied, so they must not appear on this path at all.
        assertEquals("two clock reminders booked", untied().size, booked.size)
        val defaults = untied().map { it.defaultHour to it.defaultMinute }
        val actual = booked.map { it.second to it.third }
        assertEquals(defaults.sortedBy { it.first }, actual.sortedBy { it.first })
        val morningCode = 6100 + AdhkarAlarm.indexOf("morning")
        assertTrue(
            "the tied morning reminder is not booked by the clock path",
            booked.none { it.first == morningCode }
        )
    }

    @Test
    fun switchingOneOffCancelsOnlyThatOne() {
        val c = ctx()
        for (item in AdhkarAlarm.ITEMS) Prefs(c).setAdhkarOn(item.key, true)
        AdhkarAlarm.scheduleAll(c)
        assertEquals(untied().size, adhkarAlarms().size)

        Prefs(c).setAdhkarOn("sleep", false)
        AdhkarAlarm.scheduleAll(c)
        val left = adhkarAlarms()
        assertEquals("one clock reminder left", untied().size - 1, left.size)
        val sleepCode = 6100 + AdhkarAlarm.indexOf("sleep")
        assertTrue("sleep is gone", left.none { it.first == sleepCode })
        val wakingCode = 6100 + AdhkarAlarm.indexOf("waking")
        assertTrue("waking is still there", left.any { it.first == wakingCode })
    }

    @Test
    fun anAdhkarReminderAndAPrayerInTheSameMinuteBothSurvive() {
        val c = ctx()
        Prefs(c).setCity(Cities.nearest(c, 31.20, 29.92)!!)
        PrayerAlarm.scheduleAll(c)
        val prayersBefore = booked().filter { it.first in 4200..4260 }
        assertTrue("prayer alarms exist", prayersBefore.isNotEmpty())

        // Put a clock reminder on a prayer's own minute. "sleep" is the one to move:
        // morning is tied to fajr now, so its time comes from the prayer itself and
        // setting it by hand would do nothing.
        val prayerMinute = prayersBefore.first()
        Prefs(c).setAdhkarTime("sleep", prayerMinute.second, prayerMinute.third)
        Prefs(c).setAdhkarOn("sleep", true)
        AdhkarAlarm.scheduleAll(c)

        val after = booked()
        val prayersAfter = after.filter { it.first in 4200..4260 }
        assertEquals("no prayer alarm was cancelled", prayersBefore.size, prayersAfter.size)
        assertTrue(
            "the reminder is booked on that same minute",
            after.any {
                it.first == 6100 + AdhkarAlarm.indexOf("sleep") &&
                    it.second == prayerMinute.second && it.third == prayerMinute.third
            }
        )
    }

    @Test
    fun theReminderOpensItsOwnAdhkarScreen() {
        val c = ctx()
        Prefs(c).setAdhkarOn("evening", true)
        val receiver = AdhkarReceiver()
        receiver.onReceive(
            c,
            Intent(c, AdhkarReceiver::class.java).apply {
                putExtra("key", "evening")
                putExtra("kind", Adhkar.KIND_EVENING)
                putExtra("title", c.getString(R.string.evening_adhkar))
            }
        )
        val manager = c.getSystemService(NotificationManager::class.java)
        val shadow = shadowOf(manager)
        assertEquals("one reminder posted", 1, shadow.size())
        val posted = shadow.getNotification(AdhkarAlarm.notificationId("evening"))
        assertNotNull("posted under the evening id", posted)
        val open = shadowOf(posted.contentIntent).savedIntent
        assertEquals(
            "opens the adhkar screen",
            AdhkarActivity::class.java.name,
            open.component?.className
        )
        assertEquals(
            "the evening set, not the front door",
            Adhkar.KIND_EVENING,
            open.getStringExtra(AdhkarActivity.EXTRA_KIND)
        )
        assertEquals(
            "the card carries the adhkar's own name",
            c.getString(R.string.evening_adhkar),
            posted.extras.getCharSequence("android.title")?.toString()
        )
    }

    @Test
    fun aSwitchedOffReminderPostsNothing() {
        val c = ctx()
        Prefs(c).setAdhkarOn("sleep", false)
        AdhkarReceiver().onReceive(
            c,
            Intent(c, AdhkarReceiver::class.java).apply {
                putExtra("key", "sleep")
                putExtra("kind", Adhkar.KIND_SLEEP)
                putExtra("title", c.getString(R.string.sleep_adhkar))
            }
        )
        assertEquals(
            "nothing posted",
            0,
            shadowOf(c.getSystemService(NotificationManager::class.java)).size()
        )
    }

    @Test
    fun aRebootBooksBothThePrayersAndTheReminders() {
        val c = ctx()
        Prefs(c).setCity(Cities.nearest(c, 31.20, 29.92)!!)
        BootReceiver().onReceive(c, Intent(Intent.ACTION_BOOT_COMPLETED))
        val all = booked()
        assertTrue("the prayers are back", all.any { it.first in 4200..4260 })
        assertEquals("the two clock reminders are back", untied().size,
            all.count { it.first in 6100..6199 })
        assertTrue("the reminders that ride on a prayer are back too",
            all.any { it.first in 6300..6399 })
    }

    @Test
    fun acrossMidnightTheReminderMovesToTomorrow() {
        val late = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val at = AdhkarAlarm.nextAt(22, 30, late)
        val shown = Calendar.getInstance().apply { timeInMillis = at }
        assertEquals("still 22:30", 22, shown.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, shown.get(Calendar.MINUTE))
        assertTrue("tomorrow's, not tonight's", at - late > 20L * 3_600_000L)

        val early = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 22)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val soon = AdhkarAlarm.nextAt(22, 30, early)
        assertTrue("half an hour away, tonight", soon - early == 30L * 60_000L)
    }
}
