package com.temoogin.nadi

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Looper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlertDialog
import java.io.File

/**
 * A failed install has to be visible: the reason is kept, the file is kept, and the
 * screen he is on offers the two ways out.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class InstallFailVisibleTest {

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun downloadedFile(): File {
        val app = RuntimeEnvironment.getApplication()
        val f = UpdateService.apkOf(app, "v9.9.9").apply { parentFile?.mkdirs() }
        f.writeBytes(ByteArray(2048))
        Prefs(app).setUpdateFile(f.absolutePath, "v9.9.9")
        return f
    }

    @Test
    fun a_refused_install_keeps_the_file_and_writes_the_reason() {
        val app = RuntimeEnvironment.getApplication()
        val file = downloadedFile()
        Prefs(app).setUpdateLastError(null)
        val intent = Intent(app, InstallPromptActivity::class.java)
            .putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE_BLOCKED)
            .putExtra(PackageInstaller.EXTRA_STATUS_MESSAGE, "blocked by policy")
        Robolectric.buildActivity(InstallPromptActivity::class.java, intent).setup()
        idle()
        val reason = Prefs(app).updateLastError()
        assertNotNull("a refusal must leave a reason behind", reason)
        assertTrue("the reason has to name what happened", reason!!.contains("منع"))
        assertTrue("the downloaded file must not be thrown away", file.exists())
    }

    @Test
    fun a_successful_install_is_the_only_thing_that_drops_the_file() {
        val app = RuntimeEnvironment.getApplication()
        val file = downloadedFile()
        Prefs(app).setUpdateLastError("قديم")
        val intent = Intent(app, InstallPromptActivity::class.java)
            .putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_SUCCESS)
        Robolectric.buildActivity(InstallPromptActivity::class.java, intent).setup()
        idle()
        assertTrue("the file has done its job", !file.exists())
        assertNull(Prefs(app).updateLastError())
    }

    @Test
    fun the_help_dialog_says_why_and_offers_both_ways_out() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setUpdateLastError("شاشة التثبيت ما فتحتش")
        val activity = Robolectric.buildActivity(AboutActivity::class.java).setup().get()
        idle()
        UpdateCheck.installHelp(activity)
        idle()
        val dialog = ShadowAlertDialog.getLatestAlertDialog()
        assertNotNull("the help has to appear, not fail in silence", dialog)
        val body = shadowOf(dialog).message as String
        assertTrue("it has to carry the reason", body.contains("شاشة التثبيت ما فتحتش"))
        assertNotNull(dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE))
        assertNotNull(dialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE))
    }

    @Test
    fun opening_the_file_with_no_file_says_so() {
        val app = RuntimeEnvironment.getApplication()
        UpdateService.apkOf(app, "v9.9.9").delete()
        Prefs(app).setUpdateFile(null, null)
        Prefs(app).setUpdateLastError(null)
        val activity = Robolectric.buildActivity(AboutActivity::class.java).setup().get()
        idle()
        val opened = UpdateCheck.openDownloadedApk(activity)
        assertTrue("nothing to open", !opened)
        assertNotNull(Prefs(app).updateLastError())
    }
}
