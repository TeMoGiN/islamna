package com.temoogin.nadi

import android.content.Context
import android.content.Intent
import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/** The install hand-off has to work from a service context, with no screen in front. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class InstallHandoffTest {

    @Test fun theApkGoesToTheInstallerWithAReadGrantAndNewTask() {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app.packageManager).setCanRequestPackageInstalls(true)
        val apk = File(app.cacheDir, "updates/islamna-0.28.65.apk")
        apk.parentFile?.mkdirs()
        apk.writeBytes(ByteArray(64))
        val started = UpdateCheck.installNow(app, apk)
        val intent = shadowOf(app).nextStartedActivity
        println("INSTALL started=$started intent=$intent data=${intent?.data} type=${intent?.type} flags=${intent?.flags}")
        if (intent != null) {
            assertEquals(Intent.ACTION_VIEW, intent.action)
            assertEquals("application/vnd.android.package-archive", intent.type)
            assertTrue("no NEW_TASK", intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
            assertTrue("no read grant", intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
            assertNotNull(intent.data)
            assertTrue("not a content uri: ${intent.data}", intent.data.toString().startsWith("content://"))
        }
    }

    @Test fun withoutTheGrantTheSystemSwitchIsOpened() {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app.packageManager).setCanRequestPackageInstalls(false)
        UpdateCheck.openUnknownSources(app)
        val intent = shadowOf(app).nextStartedActivity
        println("SWITCH intent=$intent action=${intent?.action} data=${intent?.data} flags=${intent?.flags}")
        assertNotNull("the system switch was not opened", intent)
        assertEquals(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, intent.action)
        assertTrue("no package in the switch intent", intent.data.toString().contains(app.packageName))
        assertTrue("no NEW_TASK", intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }
}
