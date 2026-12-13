package com.temoogin.nadi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * The updater's own download path, run against the real release asset: a full
 * download, then the case that broke on his phone — a half-finished file that is
 * continued with a Range request. Both files have to be a valid APK at the end.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpdateFetchRealTest {

    private val url = "https://github.com/TeMoGiN/islamna/releases/download/v1.0.30/islamna-1.0.30.apk"

    @Test
    fun aFullDownloadLandsAValidApk() {
        val target = File.createTempFile("islamna-full", ".apk").apply { delete() }
        val bytes = UpdateFetch.download(url, target)
        println("FULL bytes=$bytes length=${target.length()}")
        assertTrue("nothing was written", target.length() > 1_000_000)
        // Robolectric cannot parse a real APK, so the proof here is the bytes: the
        // size GitHub reports, a zip header, and the fingerprint of the published file.
        val sha = java.security.MessageDigest.getInstance("SHA-256")
            .digest(target.readBytes()).joinToString("") { "%02x".format(it) }
        println("FULL sha=$sha")
        assertEquals("the downloaded size is not the published one", 8567202L, target.length())
        assertEquals("PK", String(target.readBytes(), 0, 2))
        assertEquals(
            "b2272ec435918b9637ee9989d551be500e7d08bfeed0686c23f84bf161599695", sha
        )
        target.delete()
    }

    @Test
    fun aResumedDownloadKeepsTheStartOfTheFile() {
        val target = File.createTempFile("islamna-resume", ".apk")
        // the first 900_000 bytes, as an interrupted download would have left it
        val head = File.createTempFile("islamna-head", ".apk")
        UpdateFetch.download(url, head) { _, _ -> }
        val headBytes = head.readBytes()
        target.outputStream().use { out -> out.write(headBytes, 0, 900_000) }
        val before = target.length()
        val bytes = UpdateFetch.download(url, target)
        println("RESUME before=$before after=${target.length()} reported=$bytes")
        assertTrue("the resumed file is shorter than the head", target.length() > before)
        val sha = java.security.MessageDigest.getInstance("SHA-256")
            .digest(target.readBytes()).joinToString("") { "%02x".format(it) }
        println("RESUME sha=$sha length=${target.length()}")
        assertEquals("the resumed file is not the published APK", 8567202L, target.length())
        assertEquals(
            "b2272ec435918b9637ee9989d551be500e7d08bfeed0686c23f84bf161599695", sha
        )
        head.delete(); target.delete()
    }
}
