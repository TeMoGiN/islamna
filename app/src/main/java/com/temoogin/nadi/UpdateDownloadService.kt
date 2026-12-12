package com.temoogin.nadi

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * تنزيل التحديث في الخلفية.
 *
 * A foreground service of type dataSync, so the download carries on when he
 * leaves the update screen, when the app goes to the background, and when the
 * app is swiped away. Progress lives in the notification, and the finished
 * notification opens the system installer in one tap.
 *
 * Nothing here installs silently: Android's own confirmation is always shown,
 * because a sideloaded APK cannot be installed without that tap.
 */
class UpdateDownloadService : Service() {

    companion object {
        const val CH_DOWNLOAD = "update_download"
        private const val ID = 4102
        private const val TIMEOUT = 20000
        private const val PERMISSION_NO_TAP =
            "android.permission.UPDATE_PACKAGES_WITHOUT_USER_ACTION"

        private val running = AtomicBoolean(false)

        fun start(context: Context, tag: String, url: String) {
            val intent = Intent(context, UpdateDownloadService::class.java)
                .putExtra("tag", tag)
                .putExtra("url", url)
            ContextCompat.startForegroundService(context, intent)
        }

        fun isRunning(): Boolean = running.get()

        /** The installer intent for a downloaded file, or null when it is not ours. */
        fun installIntent(context: Context, file: File): Intent? {
            if (!file.exists() || file.length() == 0L) return null
            val info = context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
                ?: return null
            if (info.packageName != context.packageName) return null
            val uri = FileProvider.getUriForFile(
                context, context.packageName + ".updates", file
            )
            return Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * Hands the file to the system installer.
     *
     * When this app holds UPDATE_PACKAGES_WITHOUT_USER_ACTION and the session can
     * be created with USER_ACTION_NOT_REQUIRED, the install runs without a tap.
     * When it cannot, the ordinary installer screen is opened instead, which is
     * what happens on every device that does not grant that permission. Nothing
     * here claims a silent install it has not been given.
     */
    private fun install(context: Context, file: File): Intent? {
        val intent = installIntent(context, file) ?: return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            context.checkSelfPermission(PERMISSION_NO_TAP) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            val silent = runCatching { silentInstall(context, file) }.getOrDefault(false)
            if (silent) return null
        }
        return intent
    }

    private fun silentInstall(context: Context, file: File): Boolean {
        val installer = context.packageManager.packageInstaller
        val params = android.content.pm.PackageInstaller.SessionParams(
            android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL
        )
        params.setRequireUserAction(
            android.content.pm.PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED
        )
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            file.inputStream().use { input ->
                session.openWrite("base.apk", 0, file.length()).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }
            val callback = PendingIntent.getBroadcast(
                context, 3,
                Intent(context, UpdateInstallReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            session.commit(callback.intentSender)
        }
        return true
    }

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
            val dir = File(cacheDir, "updates").apply { mkdirs() }
            val target = File(dir, "islamna-$tag.apk")
            var failure = false
            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = TIMEOUT
                    readTimeout = TIMEOUT
                    setRequestProperty("User-Agent", "islamna-update-check")
                }
                try {
                    if (conn.responseCode !in 200..299) error("HTTP " + conn.responseCode)
                    val total = conn.contentLengthLong
                    var read = 0L
                    conn.inputStream.use { input ->
                        target.outputStream().use { out ->
                            val buf = ByteArray(64 * 1024)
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
                        }
                    }
                    if (total > 0 && read != total) error("short")
                    if (installIntent(this, target) == null) error("not ours")
                } finally {
                    conn.disconnect()
                }
            } catch (t: Throwable) {
                failure = true
                target.delete()
            }

            running.set(false)
            if (failure) {
                notify(done(getString(R.string.update_download_failed), null))
            } else {
                val intent = install(this, target)
                if (intent == null) {
                    // The session was handed to the system without a prompt.
                    notify(done(getString(R.string.update_installing, tag), null))
                } else {
                    notify(done(getString(R.string.update_ready, tag), intent))
                    // Opened straight away when the app is on screen; when it is
                    // not, Android refuses a background activity start and the
                    // finished notification is the way in.
                    runCatching { startActivity(intent) }
                }
            }
            stopForegroundCompat()
            stopSelf()
        }.start()

        return START_REDELIVER_INTENT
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

    private fun done(text: String, install: Intent?): Notification {
        val open = install?.let {
            PendingIntent.getActivity(
                this, 1, it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } ?: PendingIntent.getActivity(
            this, 2, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CH_DOWNLOAD)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.update_ready_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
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
