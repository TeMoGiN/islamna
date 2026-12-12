package com.temoogin.nadi

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * تنزيل التحديث في الخلفية.
 *
 * A foreground service of type dataSync: the download carries on when he leaves
 * the screen, when the app goes to the background and when the app is swiped
 * away. The file goes into the phone's own Downloads folder, and the finished
 * notification says where it is.
 *
 * It does not install anything and it does not hand the file to an installer:
 * there is no REQUEST_INSTALL_PACKAGES, no PackageInstaller session and no
 * FileProvider here. He opens the file from Downloads himself, which keeps this
 * app out of the "can install apps" category that security scanners block.
 */
class UpdateDownloadService : Service() {

    companion object {
        const val CH_DOWNLOAD = "update_download"
        private const val ID = 4102
        private const val TIMEOUT = 20000

        private val running = AtomicBoolean(false)

        fun start(context: Context, tag: String, url: String) {
            val intent = Intent(context, UpdateDownloadService::class.java)
                .putExtra("tag", tag)
                .putExtra("url", url)
            ContextCompat.startForegroundService(context, intent)
        }

        fun isRunning(): Boolean = running.get()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val tag = intent?.getStringExtra("tag")
        val url = intent?.getStringExtra("url")
        if (tag.isNullOrEmpty() || url.isNullOrEmpty()) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!running.compareAndSet(false, true)) return START_NOT_STICKY

        createChannel()
        startForegroundCompat(progress(0, null))

        Thread {
            var saved: String? = null
            try {
                saved = download(tag, url)
            } catch (t: Throwable) {
                saved = null
            }
            running.set(false)
            if (saved == null) {
                notify(done(getString(R.string.update_download_failed), null))
            } else {
                notify(done(getString(R.string.update_saved, saved), openDownloads()))
            }
            stopForegroundCompat()
            stopSelf()
        }.start()

        return START_REDELIVER_INTENT
    }

    // ---- the download ----

    /** Saves the APK into the phone's Downloads folder and returns its name. */
    private fun download(tag: String, url: String): String {
        val name = "islamna-$tag.apk"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT
            readTimeout = TIMEOUT
            setRequestProperty("User-Agent", "islamna-update-check")
        }
        try {
            if (conn.responseCode !in 200..299) error("HTTP " + conn.responseCode)
            val total = conn.contentLengthLong
            var read = 0L

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("no downloads collection")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        conn.inputStream.use { input ->
                            read = copy(input, out, total, tag)
                        }
                    } ?: error("no stream")
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (t: Throwable) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw t
                }
            } else {
                // Before Android 10 a plain file in the public Downloads folder is
                // the only route, and it is one this app will not take: it would
                // need broad storage permission. The file stays in the app's own
                // cache and the notification says so.
                val dir = File(getExternalFilesDir(null) ?: filesDir, "updates").apply { mkdirs() }
                val target = File(dir, name)
                conn.inputStream.use { input ->
                    target.outputStream().use { out ->
                        read = copy(input, out, total, tag)
                    }
                }
                return target.absolutePath
            }
            if (total > 0 && read != total) error("short")
            return "Downloads/$name"
        } finally {
            conn.disconnect()
        }
    }

    private fun copy(
        input: java.io.InputStream,
        out: java.io.OutputStream,
        total: Long,
        tag: String
    ): Long {
        val buf = ByteArray(64 * 1024)
        var read = 0L
        var lastShown = -1
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            read += n
            if (total > 0) {
                val pct = (read * 100 / total).toInt()
                if (pct != lastShown) {
                    lastShown = pct
                    notify(progress(pct, tag))
                }
            }
        }
        return read
    }

    /** The Downloads folder in the system file picker. Never the installer. */
    private fun openDownloads(): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    "vnd.android.document/directory"
                )
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }.getOrNull()
    }

    // ---- notifications ----

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CH_DOWNLOAD) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CH_DOWNLOAD,
                getString(R.string.update_channel_title),
                NotificationManager.IMPORTANCE_LOW
            ).apply { setShowBadge(false) }
        )
    }

    private fun progress(pct: Int, tag: String?): Notification {
        val text = if (tag == null) getString(R.string.update_checking)
        else getString(R.string.update_downloading, pct.toString())
        return NotificationCompat.Builder(this, CH_DOWNLOAD)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.update_download_title, tag ?: ""))
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setProgress(100, pct, tag == null)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun done(text: String, open: Intent?): Notification {
        val pending = open?.let {
            PendingIntent.getActivity(
                this, 1, it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        return NotificationCompat.Builder(this, CH_DOWNLOAD)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.update_ready_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .apply { if (pending != null) setContentIntent(pending) }
            .setAutoCancel(true)
            .setOngoing(false)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
    }

    private fun notify(n: Notification) {
        runCatching { NotificationManagerCompat.from(this).notify(ID, n) }
    }

    private fun startForegroundCompat(n: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(ID, n)
        }
    }

    @Suppress("DEPRECATION")
    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_DETACH)
        } else {
            stopForeground(false)
        }
    }
}
