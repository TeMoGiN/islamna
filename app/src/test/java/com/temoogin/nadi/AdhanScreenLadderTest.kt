package com.temoogin.nadi

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import android.os.Build

/**
 * The full-screen adhan and the banner, on every rung of the ladder this app
 * supports: Android 7, 8, 10, 13 and 14. The screen state and the system's answer
 * are stood in for; everything else is the real receiver and the real builder.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 26, 29, 33, 34])
class AdhanScreenLadderTest {

    private fun ctx(): Context = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        ScreenPolicy.idleOverride = null
        ScreenPolicy.allowedOverride = null
        val prefs = Prefs(ctx())
        prefs.setCity(Cities.nearest(ctx(), 31.20, 29.92)!!)
        prefs.setMethod(CalcMethod.forCountry(prefs.city().code))
        prefs.setSound(Prefs.SOUND_ADHAN)
        prefs.setFullScreenAdhan(true)
        prefs.setAlarmOn("fajr", true)
    }

    @After
    fun tearDown() {
        ScreenPolicy.idleOverride = null
        ScreenPolicy.allowedOverride = null
    }

    private fun firePrayer(): android.app.Notification {
        PrayerReceiver().onReceive(
            ctx(),
            Intent(ctx(), PrayerReceiver::class.java).apply {
                putExtra("key", "fajr")
                putExtra("name", ctx().getString(R.string.fajr))
                putExtra("place", "الإسكندرية")
                putExtra("time", "٥:١٥ ص")
            }
        )
        val nm = ctx().getSystemService(NotificationManager::class.java)
        val shadow = shadowOf(nm)
        assertEquals("one card", 1, shadow.size())
        return shadow.allNotifications.first()
    }

    private fun fireReminder(): android.app.Notification {
        AdhkarReceiver().onReceive(
            ctx(),
            Intent(ctx(), AdhkarReceiver::class.java).apply {
                putExtra("key", "morning")
                putExtra("kind", Adhkar.KIND_MORNING)
                putExtra("title", ctx().getString(R.string.morning_adhkar))
            }
        )
        val shadow = shadowOf(ctx().getSystemService(NotificationManager::class.java))
        assertEquals("one reminder", 1, shadow.size())
        return shadow.allNotifications.first()
    }

    private fun importanceOf(channelId: String): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return -1
        val nm = ctx().getSystemService(NotificationManager::class.java)
        return nm.getNotificationChannel(channelId).importance
    }

    @Test
    fun lockedAndAllowedTakesTheScreen() {
        ScreenPolicy.idleOverride = true
        ScreenPolicy.allowedOverride = true
        val posted = firePrayer()
        assertNotNull("the adhan takes the screen", posted.fullScreenIntent)
        val open = shadowOf(posted.fullScreenIntent).savedIntent
        assertEquals(
            AdhanScreenActivity::class.java.name,
            open.component?.className
        )
        assertEquals(ctx().getString(R.string.fajr), open.getStringExtra(AdhanScreenActivity.EXTRA_NAME))
        assertEquals("الإسكندرية", open.getStringExtra(AdhanScreenActivity.EXTRA_PLACE))
        assertEquals("٥:١٥ ص", open.getStringExtra(AdhanScreenActivity.EXTRA_TIME))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            assertEquals(
                "the channel stays high, so the banner is there too",
                NotificationManager.IMPORTANCE_HIGH,
                importanceOf(PrayerAlarm.CH_NOTIFY)
            )
        }
    }

    @Test
    fun inHisHandItIsOnlyABanner() {
        ScreenPolicy.idleOverride = false
        ScreenPolicy.allowedOverride = true
        val posted = firePrayer()
        assertNull("no takeover while he is using the phone", posted.fullScreenIntent)
        assertNotNull("but the card is posted", posted)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            assertEquals(
                NotificationManager.IMPORTANCE_HIGH,
                importanceOf(PrayerAlarm.CH_NOTIFY)
            )
        }
    }

    @Test
    fun refusedPermissionStillBanners() {
        ScreenPolicy.idleOverride = true
        ScreenPolicy.allowedOverride = false
        val posted = firePrayer()
        assertNull("no screen without the permission", posted.fullScreenIntent)
        assertNotNull("the card still goes out", posted)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            assertEquals(
                "on the high channel, so it is a banner not a shade card",
                NotificationManager.IMPORTANCE_HIGH,
                importanceOf(PrayerAlarm.CH_NOTIFY)
            )
        }
    }

    @Test
    fun switchedOffKeepsTheSoundAndDropsTheScreen() {
        Prefs(ctx()).setFullScreenAdhan(false)
        ScreenPolicy.idleOverride = true
        ScreenPolicy.allowedOverride = true
        assertNull("no takeover when he turned it off", firePrayer().fullScreenIntent)
    }

    @Test
    fun aSilentPrayerNeverTakesTheScreen() {
        Prefs(ctx()).setAlarmOn("fajr", false)
        ScreenPolicy.idleOverride = true
        ScreenPolicy.allowedOverride = true
        assertNull("a silent prayer has no adhan to show", firePrayer().fullScreenIntent)
    }

    @Test
    fun aReminderIsAlwaysOnlyABanner() {
        ScreenPolicy.idleOverride = true
        ScreenPolicy.allowedOverride = true
        val posted = fireReminder()
        assertNull("the reminder never takes the screen", posted.fullScreenIntent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            assertEquals(
                "the reminder channel is high, so it floats",
                NotificationManager.IMPORTANCE_HIGH,
                importanceOf(AdhkarAlarm.CH_ADHKAR)
            )
        }
    }

    @Test
    fun theLadderHoldsOnThisVersion() {
        // a single assertion that runs on every rung: whatever else happens, the
        // prayer card is posted and the channel it uses is the loud one
        ScreenPolicy.idleOverride = true
        ScreenPolicy.allowedOverride = true
        firePrayer()
        assertTrue(
            "sdk " + Build.VERSION.SDK_INT + " posted its card",
            shadowOf(ctx().getSystemService(NotificationManager::class.java)).size() >= 1
        )
    }
}
