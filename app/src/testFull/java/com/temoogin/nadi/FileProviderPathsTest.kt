package com.temoogin.nadi

import androidx.core.content.FileProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The updater hands the downloaded file to Android through the app's FileProvider.
 * That only works when the provider's paths cover the folder the download is
 * actually written to; on 1.0.27 they did not, and the install never started.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FileProviderPathsTest {

    @Test
    fun theDownloadedFileCanBeShared() {
        val context = RuntimeEnvironment.getApplication()
        val folder = UpdateService.folder(context)
        val file = folder.resolve("islamna-1.0.32.apk")
        file.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04))
        val uri = FileProvider.getUriForFile(context, context.packageName + ".updates", file)
        println("SHARED $uri for ${file.absolutePath}")
        assertTrue(uri.toString().isNotEmpty())
    }
}
