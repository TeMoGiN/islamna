package com.temoogin.nadi

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat

/**
 * Plays the adhan recording, which is the adhan followed by the dua.
 *
 * It is a service and not a notification channel sound on purpose: once the
 * system starts a channel sound there is no way to stop it, and this recording
 * runs for over three minutes. Here the notification carries a Stop action, and
 * dismissing the notification stops it too.
 */
class AdhanService : Service() {

    private var player: MediaPlayer? = null
    private var audio: AudioManager? = null
    private var focus: AudioFocusRequest? = null
    private var legacyFocus: AudioManager.OnAudioFocusChangeListener? = null

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * The channel exists before anything is posted, and the service goes into the
     * foreground here, in onCreate, with the smallest notification it will ever
     * show. Android kills the app when a service started with
     * startForegroundService has not called startForeground inside its window, and
     * on a cold start on ColorOS the window can pass before onStartCommand gets
     * the main thread. Claiming the foreground first makes the window a
     * non-issue; onStartCommand only updates the notification text.
     */
    override fun onCreate() {
        super.onCreate()
        createChannel()
        goForeground()
    }

    /**
     * True once the platform accepted the foreground claim. When it refuses — a
     * background start the OEM does not allow, a missing permission, a channel the
     * user blocked — the adhan still plays and the card still says so; what is
     * lost is only the guarantee that the process is kept alive.
     */
    private var foreground = false

    private fun goForeground() {
        if (foreground) return
        foreground = try {
            ServiceCompat.startForeground(
                this, NOTIF_ID, notification(),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    0
                }
            )
            true
        } catch (t: Throwable) {
            // ForegroundServiceStartNotAllowedException, a bad notification, a
            // missing channel: none of them may take the app down at prayer time.
            Log.w(TAG, "adhan could not go to the foreground: " + t.javaClass.simpleName)
            try {
                (getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
                    ?.notify(NOTIF_ID, notification())
            } catch (inner: Throwable) {
                Log.w(TAG, "adhan card could not be posted: " + inner.javaClass.simpleName)
            }
            false
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopEverything()
            return START_NOT_STICKY
        }
        // The foreground claim was made in onCreate; repeat it here in case the
        // first attempt was refused and the platform will take it now that a
        // start command has arrived.
        createChannel()
        goForeground()
        if (player == null) start(intent?.getStringExtra(EXTRA_SOUND) ?: Prefs(this).adhanSound())
        return START_NOT_STICKY
    }

    private fun attrs() = AudioAttributes.Builder()
        // Media, not alarm: he asked to be able to quiet the adhan with the volume
        // keys, and the rocker only reaches the stream that is playing.
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private fun start(soundId: String) {
        // Not MediaPlayer.create(): that prepares the player, and audio attributes
        // cannot be set on a prepared player. Build it, set the attributes, then
        // hand it the raw resource.
        val p = MediaPlayer()
        p.setAudioAttributes(attrs())
        // A downloaded recording plays from the app's own storage. If it is gone —
        // deleted, or the download never finished — the bundled recording plays
        // instead, so prayer time is never silent.
        val downloaded = AdhanSounds.playable(this, soundId)
        try {
            if (downloaded != null) {
                p.setDataSource(downloaded.absolutePath)
            } else {
                resources.openRawResourceFd(R.raw.adhan)?.use { afd ->
                    p.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                } ?: run {
                    stopEverything()
                    return
                }
            }
            p.prepare()
        } catch (t: Throwable) {
            stopEverything()
            return
        }
        p.setOnCompletionListener { stopEverything() }
        p.setOnErrorListener { _, _, _ ->
            stopEverything()
            true
        }
        player = p

        audio = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val listener = AudioManager.OnAudioFocusChangeListener { change ->
            if (change <= AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) stopEverything()
        }
        audio?.let { am ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(attrs())
                    .setOnAudioFocusChangeListener(listener)
                    .build()
                focus = request
                am.requestAudioFocus(request)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(listener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                legacyFocus = listener
            }
        }

        p.start()    }

    private fun stopIntent(): PendingIntent = PendingIntent.getService(
        this, 1,
        Intent(this, AdhanService::class.java).setAction(ACTION_STOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun notification() = NotificationCompat.Builder(this, CH_PLAY)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(getString(R.string.adhan_playing_title))
        .setContentText(getString(R.string.adhan_playing_text))
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setCategory(NotificationCompat.CATEGORY_SERVICE)
        .setSilent(true)
        .setOngoing(false)
        .setAutoCancel(true)
        .setContentIntent(
            PendingIntent.getActivity(
                this, 2, Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        .addAction(0, getString(R.string.adhan_stop), stopIntent())
        .setDeleteIntent(stopIntent())
        .build()

    private fun stopEverything() {
        player?.let { p ->
            try {
                if (p.isPlaying) p.stop()
            } catch (_: Throwable) {
            }
            p.release()
        }
        player = null
        audio?.let { am ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focus?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                legacyFocus?.let { am.abandonAudioFocus(it) }
            }
        }
        focus = null
        legacyFocus = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        (getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.cancel(NOTIF_ID)
        stopSelf()
    }

    override fun onDestroy() {
        player?.let {
            try {
                if (it.isPlaying) it.stop()
            } catch (_: Throwable) {
            }
            it.release()
        }
        player = null
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CH_PLAY) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CH_PLAY,
                    getString(R.string.channel_adhan_play),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.channel_adhan_play_desc)
                    setSound(null, null)
                    enableVibration(false)
                }
            )
        }
    }

    companion object {
        const val ACTION_STOP = "com.temoogin.nadi.STOP_ADHAN"
        private const val TAG = "AdhanService"
        const val CH_PLAY = "prayer_adhan_play"
        private const val NOTIF_ID = 7711

        const val EXTRA_SOUND = "sound_id"

        fun start(context: Context, soundId: String? = null) {
            val intent = Intent(context, AdhanService::class.java)
            if (soundId != null) intent.putExtra(EXTRA_SOUND, soundId)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
