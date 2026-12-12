package com.temoogin.nadi

import android.app.NotificationManager
import android.content.Intent
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The background download, end to end: a real HTTP server on the loopback, the
 * real service, the real APK bytes, and the notification that opens the
 * installer when it finishes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpdateDownloadServiceTest {

    private fun serve(file: File): Pair<ServerSocket, Thread> {
        val socket = ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1"))
        val bytes = file.readBytes()
        val thread = Thread {
            runCatching {
                socket.accept().use { client ->
                    val input = client.getInputStream()
                    val buf = ByteArray(4096)
                    input.read(buf)
                    val head = "HTTP/1.1 200 OK\r\nContent-Length: ${bytes.size}\r\n" +
                        "Content-Type: application/vnd.android.package-archive\r\n\r\n"
                    client.getOutputStream().apply {
                        write(head.toByteArray())
                        write(bytes)
                        flush()
                    }
                }
            }
        }.apply { isDaemon = true; start() }
        return socket to thread
    }

    @Test
    fun downloadsInBackgroundAndOffersTheInstaller() {
        val apk = File("build/outputs/apk/debug/app-debug.apk")
        assertTrue("the built APK must exist for this test", apk.exists())
        val (socket, _) = serve(apk)
        val app = RuntimeEnvironment.getApplication()
        File(app.cacheDir, "updates").mkdirs()
        File(app.cacheDir, "updates/islamna-t.json").delete()

        val intent = Intent(app, UpdateDownloadService::class.java)
            .putExtra("tag", "t")
            .putExtra("url", "http://127.0.0.1:${socket.localPort}/islamna-t.apk")
        val controller = Robolectric.buildService(UpdateDownloadService::class.java, intent)
        controller.create().startCommand(0, 0)

        val manager = app.getSystemService(NotificationManager::class.java)
        val deadline = System.currentTimeMillis() + 20_000
        var ready: android.app.Notification? = null
        while (System.currentTimeMillis() < deadline) {
            shadowOf(manager).allNotifications.forEach { n ->
                val title = n.extras.getCharSequence("android.title")?.toString() ?: ""
                if (title == app.getString(R.string.update_ready_title)) ready = n
            }
            if (ready != null) break
            shadowOf(android.os.Looper.getMainLooper()).idle()
            Thread.sleep(100)
        }

        assertNotNull("a finished notification must be posted", ready)
        assertNotNull("the finished notification must open the installer",
            ready!!.contentIntent)
        val file = File(app.cacheDir, "updates/islamna-t.apk")
        assertTrue("the APK must be on disk", file.exists())
        assertTrue("it must be the whole file", file.length() == apk.length())
        socket.close()
    }

    @Test
    fun aBadUrlFailsQuietlyAndCleansUp() {
        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(app, UpdateDownloadService::class.java)
            .putExtra("tag", "bad")
            .putExtra("url", "http://127.0.0.1:1/none.apk")
        val controller = Robolectric.buildService(UpdateDownloadService::class.java, intent)
        controller.create().startCommand(0, 0)
        val deadline = System.currentTimeMillis() + 15_000
        var failed = false
        val manager = app.getSystemService(NotificationManager::class.java)
        while (System.currentTimeMillis() < deadline && !failed) {
            shadowOf(manager).allNotifications.forEach { n ->
                val text = n.extras.getCharSequence("android.text")?.toString() ?: ""
                if (text == app.getString(R.string.update_download_failed)) failed = true
            }
            shadowOf(android.os.Looper.getMainLooper()).idle()
            Thread.sleep(100)
        }
        assertTrue("a failed download says so in the notification", failed)
        assertTrue("no half file is left behind",
            !File(app.cacheDir, "updates/islamna-bad.apk").exists())
    }
}
