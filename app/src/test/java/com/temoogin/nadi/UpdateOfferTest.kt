package com.temoogin.nadi

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * The offer that was shown once and not again.
 *
 * On 0.29.2 the installer's window came back every time the app was resumed: the file
 * stayed "valid" on disk, so every resume handed it to the installer again. The offer is
 * now recorded when it is made and cleared by the installer's own answer.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpdateOfferTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private fun apkFile(): File {
        val f = File(context.cacheDir, "update-test.apk")
        f.writeBytes(ByteArray(1024))
        return f
    }

    private fun result(status: Int): Intent =
        Intent(context, InstallResultReceiver::class.java)
            .putExtra(PackageInstaller.EXTRA_STATUS, status)

    @Test
    fun nothing_is_offered_until_a_file_is_handed_over() {
        val prefs = Prefs(context)
        prefs.setUpdateOffered(null)
        prefs.setUpdateSessionId(-1)
        assertNull("no offer before the first one", prefs.updateOffered())
        assertEquals(-1, prefs.updateSessionId())
    }

    @Test
    fun a_cancelled_install_spends_the_offer_and_keeps_the_file() {
        val prefs = Prefs(context)
        val file = apkFile()
        prefs.setUpdateFile(file.absolutePath, "0.29.3")
        prefs.setUpdateOffered(file.absolutePath + "#0.29.3")
        prefs.setUpdateSessionId(7)

        InstallResultReceiver().onReceive(
            context, result(PackageInstaller.STATUS_FAILURE_ABORTED)
        )

        assertNull("the offer is spent: the window must not come back by itself", prefs.updateOffered())
        assertEquals(-1, prefs.updateSessionId())
        assertTrue("the file stays for التحديثات to hand over again", file.exists())
    }

    @Test
    fun a_finished_install_clears_the_offer_and_the_file() {
        val prefs = Prefs(context)
        val file = apkFile()
        prefs.setUpdateFile(file.absolutePath, "0.29.3")
        prefs.setUpdateOffered(file.absolutePath + "#0.29.3")
        prefs.setUpdateSessionId(8)

        InstallResultReceiver().onReceive(context, result(PackageInstaller.STATUS_SUCCESS))

        assertNull(prefs.updateOffered())
        assertEquals(-1, prefs.updateSessionId())
        assertNull("nothing is left pointing at a file that is gone", prefs.updateFilePath())
        assertFalse("the installed file is dropped", file.exists())
    }
}
