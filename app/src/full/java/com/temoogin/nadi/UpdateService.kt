package com.temoogin.nadi

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * The update download, in the app's own hands.
 *
 * The system downloader was tried first and it produced a file that was not the
 * release: GitHub answers the asset with a redirect, and what arrived was not the
 * APK. Here the redirects are followed by this code, the bytes are counted as
 * they arrive, a half-finished file is continued with a Range request instead of
 * starting again, and the file is verified before the app ever offers to install
 * it. The service is a dataSync foreground service, so the download keeps going
 * when the screen is off or he switches apps, and its notification carries cancel.
 */
class UpdateService : Service() {

    companion object {
        const val TAG = "IslamnaUpdate"
        private const val CHANNEL = "update_download"
        private const val NOTIF_PROGRESS = 7101
        private const val NOTIF_DONE = 7102
        private const val ACTION_CANCEL = "com.temoogin.nadi.action.CANCEL_UPDATE"

        @Volatile
        var running = false
            private set

        /** -1 when nothing is downloading, otherwise 0..100. The screen shows this. */
        @Volatile
        var progressPercent: Int = -1
            private set

        /**
         * True from the moment the verified file is handed to Android's installer,
         * so the screen can say so instead of leaving the last percentage sitting
         * there as if the download were still going.
         */
        @Volatile
        var handedOff: Boolean = false
            private set

        fun start(context: Context, tag: String, url: String) {
            val intent = Intent(context, UpdateService::class.java)
                .putExtra("tag", tag)
                .putExtra("url", url)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun cancel(context: Context) {
            context.startService(
                Intent(context, UpdateService::class.java).setAction(ACTION_CANCEL)
            )
        }

        fun folder(context: Context): File =
            File(context.filesDir, "updates").apply { mkdirs() }

        fun apkOf(context: Context, tag: String): File =
            File(folder(context), "islamna-$tag.apk")
    }

    @Volatile
    private var cancelled = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        ServiceCompat.startForeground(
            this, NOTIF_PROGRESS, progressNotification(0, 0, getString(R.string.update_dl_desc)),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else 0
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            cancelled = true
            running = false
            stopSelf()
            return START_NOT_STICKY
        }
        val tag = intent?.getStringExtra("tag") ?: return stopNow()
        val url = intent.getStringExtra("url") ?: return stopNow()
        if (running) return START_NOT_STICKY
        running = true
        handedOff = false
        progressPercent = 0
        Thread { download(tag, url) }.start()
        return START_NOT_STICKY
    }

    private fun stopNow(): Int {
        running = false
        stopSelf()
        return START_NOT_STICKY
    }

    private fun download(tag: String, url: String) {
        val target = apkOf(this, tag)
        try {
            UpdateFetch.download(
                url, target,
                cancelled = { cancelled },
                onProgress = { done, total -> notifyProgress(done, total) }
            )
            val verdict = UpdateVerify.check(this, target, tag)
            if (!verdict.ok) {
                target.delete()
                notifyDone(false)
                Prefs(this).setUpdateFile(null, null)
                return
            }
            Prefs(this).setUpdateFile(target.absolutePath, tag)
            // The file is verified. It goes to Android's installer now, from here,
            // whether or not any screen of ours is in front: he asked for the update
            // to install itself the moment it lands, not to wait for a tap.
            if (!UpdateCheck.canInstallNow(this)) {
                // The one thing that can stop it: Android will not install without the
                // switch. Open that system screen once and say why, in the app's own
                // language; the next download installs on its own.
                clearNotifications()
                notifyNeedsPermission()
                UpdateCheck.openUnknownSources(this)
                Log.i(TAG, "install blocked: unknown sources not granted, opened the switch")
            } else if (UpdateCheck.installNow(this, target)) {
                handedOff = true
                clearNotifications()
                Log.i(TAG, "install handed to Android from the download, no screen involved")
            } else {
                notifyDone(true)
            }
        } catch (t: Throwable) {
            Log.i(TAG, "download stopped: ${t.javaClass.simpleName}: ${t.message}")
            notifyDone(false)
        } finally {
            running = false
            progressPercent = -1
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    /** Nothing of ours stays in the shade once the installer has the file. */
    private fun clearNotifications() {
        (getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
            ?.cancel(NOTIF_PROGRESS)
        (getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
            ?.cancel(NOTIF_DONE)
    }

    /** The one case that cannot be automatic, said in Arabic and only once. */
    private fun notifyNeedsPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = "update_download"
        manager.createNotificationChannel(
            NotificationChannel(
                channel,
                AppText.s(this, R.string.update_channel),
                NotificationManager.IMPORTANCE_LOW
            )
        )
        val open = PendingIntent.getActivity(
            this, 7103, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(AppText.s(this, R.string.update_need_install_title))
            .setContentText(AppText.s(this, R.string.update_need_install_body))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(AppText.s(this, R.string.update_need_install_body))
            )
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIF_DONE, n)
    }

    /** Follows GitHub's redirects by hand, keeping the Range header on each hop. */
    private fun openFollowing(url: String, already: Long): HttpURLConnection {
        var current = url
        var hops = 0
        while (true) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20000
                readTimeout = 20000
                setRequestProperty("User-Agent", "islamna-update")
                setRequestProperty("Accept", "application/octet-stream")
                if (already > 0) setRequestProperty("Range", "bytes=$already-")
            }
            val code = conn.responseCode
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                if (next.isNullOrEmpty() || hops++ > 6) {
                    throw IllegalStateException("redirect without a target from $current")
                }
                current = if (next.startsWith("http")) next else URL(URL(current), next).toString()
                continue
            }
            return conn
        }
    }

    private fun notifyProgress(done: Long, total: Long) {
        val percent = if (total > 0) ((done * 100) / total).toInt() else 0
        progressPercent = percent
        val text = if (total > 0) "$percent٪" else "${done / (1024 * 1024)}MB"
        runCatching {
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .notify(NOTIF_PROGRESS, progressNotification(percent, done, text))
        }
    }

    private fun progressNotification(percent: Int, done: Long, text: String): Notification {
        val cancel = PendingIntent.getService(
            this, 1,
            Intent(this, UpdateService::class.java).setAction(ACTION_CANCEL),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // One short line, silent, no vibration, never expanded: the progress and the
        // percentage are also on the app's own screen, so the notification only has
        // to exist because Android requires one for a download that outlives the app.
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(getString(R.string.update_dl_short))
            .setContentText(text)
            .setProgress(100, percent, percent == 0)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .addAction(0, getString(R.string.update_cancel), cancel)
            .build()
    }

    private fun notifyDone(ok: Boolean) {
        val open = PendingIntent.getActivity(
            this, 2, Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(if (ok) android.R.drawable.stat_sys_download_done else android.R.drawable.stat_notify_error)
            .setContentTitle(getString(if (ok) R.string.update_ready_title else R.string.update_bad_file_title))
            .setContentText(getString(if (ok) R.string.update_ready_body_short else R.string.update_bad_file_short))
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        runCatching {
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(NOTIF_DONE, n)
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL) != null) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.update_channel_title), NotificationManager.IMPORTANCE_LOW).apply {
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
            }
        )
    }
}
