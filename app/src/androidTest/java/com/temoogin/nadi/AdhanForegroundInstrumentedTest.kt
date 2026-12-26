package com.temoogin.nadi

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The foreground-service window, on a real device.
 *
 * This cannot be a Robolectric test: AdhanService claims the foreground through
 * ServiceCompat, which uses the three-argument startForeground on API 29+, and
 * Robolectric 4.14 does not shadow that overload — it records neither the
 * notification nor its id, so a unit test there can only assert something weaker
 * than the thing that matters.
 *
 * What matters is the system's own rule: a startForegroundService that has not
 * called startForeground within five seconds kills the process with
 * ForegroundServiceDidNotStartInTimeException. Starting the service from the
 * background and surviving the window is therefore the assertion; the card it
 * claimed with is the visible proof.
 *
 * NOT RUN YET: no device has executed this file.
 */
@RunWith(AndroidJUnit4::class)
class AdhanForegroundInstrumentedTest {

    @Test
    fun theServiceClaimsTheForegroundFromABackgroundStart() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(ctx, AdhanService::class.java)
            .putExtra(AdhanService.EXTRA_SOUND, Prefs(ctx).adhanSound())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ctx.startForegroundService(intent)
        } else {
            ctx.startService(intent)
        }

        // Past the five-second window: a miss would have killed the process by now.
        Thread.sleep(7_000L)

        val manager = ctx.getSystemService(NotificationManager::class.java)
        val posted = manager.activeNotifications.any { it.packageName == ctx.packageName }
        assertTrue("the adhan service posted no card", posted)

        ctx.stopService(intent)
    }
}
