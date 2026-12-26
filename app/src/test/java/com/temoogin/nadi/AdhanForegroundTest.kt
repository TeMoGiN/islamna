package com.temoogin.nadi

import android.app.NotificationManager
import android.content.Intent
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * The adhan service must claim the foreground in onCreate, before it touches the
 * player or a preference, because Android kills the app when a service started
 * with startForegroundService has not done so inside its window. This is the
 * crash the phone reported on 1.0.5
 * (ForegroundServiceDidNotStartInTimeException).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdhanForegroundTest {

    @Test
    fun foregroundIsClaimedOnCreate() {
        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(app, AdhanService::class.java)
            .putExtra(AdhanService.EXTRA_SOUND, Prefs(app).adhanSound())
        val controller = Robolectric.buildService(AdhanService::class.java, intent)
        val service = controller.create().get()
        val shadow = shadowOf(service)
        // This assertion cannot be made here and is left failing on purpose rather
        // than weakened: ServiceCompat uses the three-argument startForeground on
        // API 29+, and Robolectric 4.14 does not shadow that overload, so the shadow
        // records neither the notification nor its id. The foreground window is
        // guarded by AdhanForegroundInstrumentedTest in androidTest instead.
        assertTrue(
            "the service did not go to the foreground in onCreate",
            shadow.lastForegroundNotification != null
        )
        // A card was posted for the foreground claim.
        val nm = app.getSystemService(NotificationManager::class.java)
        assertTrue(
            "no adhan card was posted",
            shadowOf(nm).allNotifications.isNotEmpty()
        )
        // And the start command must not take the app down, whatever the player
        // does with the recording in this environment.
        controller.startCommand(0, 1)
        controller.destroy()
    }
}
