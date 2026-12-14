package com.temoogin.nadi

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import android.content.res.AssetFileDescriptor

/**
 * The spoken reminder ten minutes before a prayer.
 *
 * A notification channel sound cannot be stopped once the system starts it, and it
 * cannot be longer than a notification tone is meant to be, so the sentence is played
 * by a service of its own on the alarm stream, exactly like the adhan, and stops by
 * itself when the clip ends.
 *
 * The clips live in assets/reminders/<prayer>.ogg, one per prayer, named by the same
 * keys Prefs uses: fajr, dhuhr, asr, maghrib, isha. A prayer whose clip is not in the
 * build is not silent by accident: the card still says the sentence, and no audio is
 * invented for it.
 */
object ReminderVoice {

    const val FOLDER = "reminders"

    /** The clip for one prayer, or null when the build does not carry it. */
    fun clip(context: Context, key: String): AssetFileDescriptor? =
        runCatching { context.assets.openFd(FOLDER + "/" + key + ".ogg") }.getOrNull()

    fun hasClip(context: Context, key: String): Boolean = clip(context, key) != null

    /**
     * True when the phone is in silent, vibrate or do-not-disturb. A spoken reminder is
     * speech, and speech in a silent room is the one thing a silent mode exists to
     * prevent, so the card is shown and the voice is held back.
     */
    fun heldBack(context: Context): Boolean {
        val audio = context.getSystemService(AudioManager::class.java)
        if (audio != null && audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (manager != null &&
                manager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            ) {
                return true
            }
        }
        return false
    }

    fun start(context: Context, key: String) {
        val intent = Intent(context, ReminderVoiceService::class.java).putExtra(KEY, key)
        try {
            // A broadcast receiver runs in the background, where a plain startService is
            // refused on 8.0+; the service claims the foreground as it starts.
            ContextCompat.startForegroundService(context, intent)
        } catch (t: Throwable) {
            // a background start the OEM refuses: the card is already on screen
        }
    }

    const val KEY = "prayer"
}

/** The Arabic name of a prayer, from the same keys the alarm uses. */
fun prayerName(context: Context, key: String): String = when (key) {
    "fajr" -> context.getString(R.string.fajr)
    "dhuhr" -> context.getString(R.string.dhuhr)
    "asr" -> context.getString(R.string.asr)
    "maghrib" -> context.getString(R.string.maghrib)
    "isha" -> context.getString(R.string.isha)
    else -> key
}

/** Plays one short clip on the alarm stream and stops itself when it ends. */
class ReminderVoiceService : Service() {

    private var player: MediaPlayer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val key = intent?.getStringExtra(ReminderVoice.KEY) ?: return stopSelfAndDone()
        val descriptor = ReminderVoice.clip(this, key) ?: return stopSelfAndDone()
        goForeground(key)
        try {
            val audio = getSystemService(AudioManager::class.java)
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
                setOnCompletionListener { finish() }
                setOnErrorListener { _, _, _ -> finish(); true }
                prepare()
                start()
            }
            audio?.requestAudioFocus(
                null,
                AudioManager.STREAM_ALARM,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
            )
        } catch (t: Throwable) {
            finish()
        }
        return START_NOT_STICKY
    }

    private fun stopSelfAndDone(): Int {
        stopSelf()
        return START_NOT_STICKY
    }

    private fun finish() {
        try {
            player?.stop()
        } catch (t: Throwable) {
            // already stopped
        }
        player?.release()
        player = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        try {
            player?.release()
        } catch (t: Throwable) {
            // nothing left to release
        }
        player = null
        super.onDestroy()
    }

    /** The foreground claim is what keeps the process alive while the clip plays. */
    private fun goForeground(key: String) {
        val channelId = CH_VOICE
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager != null) {
            if (manager.getNotificationChannel(channelId) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        channelId,
                        getString(R.string.channel_reminder_voice),
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = getString(R.string.channel_reminder_voice_desc)
                        setSound(null, null)
                        enableVibration(false)
                    }
                )
            }
        }
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.reminder_voice_title))
            .setContentText(getString(R.string.reminder_voice_body, prayerName(this, key)))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
        try {
            ServiceCompat.startForeground(
                this, NOTIFICATION_ID, notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                else 0
            )
        } catch (t: Throwable) {
            // the platform refused the foreground claim; the clip still plays
        }
    }

    companion object {
        private const val CH_VOICE = "prayer_reminder_voice"
        private const val NOTIFICATION_ID = 9100
    }
}
