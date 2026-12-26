package com.temoogin.nadi

import android.app.NotificationManager
import android.content.Context
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Swiping the app out of recents must leave nothing of it in the shade. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class TaskRemovedTest {

    @Test fun theListenServiceStopsItselfAndDropsItsCard() {
        val app = RuntimeEnvironment.getApplication()
        val controller = Robolectric.buildService(ListenService::class.java)
        val service = controller.create().get()
        service.onTaskRemoved(null)
        assertTrue("service did not stop itself", shadowOf(service).isStoppedBySelf)
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertTrue("a notification survived", shadowOf(nm).allNotifications.isEmpty())
        controller.destroy()
    }
}
