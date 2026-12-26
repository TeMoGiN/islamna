package com.temoogin.nadi

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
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
    internal var session: MediaSession? = null
    /** The media volume before the adhan lifted it, put back when it ends. */
    private var savedVolume: Int? = null
    /** What was handed to the session, kept so a test can read it back: the binder
     *  controller does not reflect it in the test runtime. */
    internal var sessionTitle: String? = null
    internal var sessionActions: Long = 0L
    private var legacyFocus: AudioManager.OnAudioFocusChangeListener? = null

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * The channel exists before anything is posted, and the service goes into the
     * foreground here, in onCreate, with the smallest notification it will ever
     * show. Android kills the app when a service started with
     * startForegroundService has not called startForeground inside its window. The
     * claim moved to onStartCommand, after the call check, so a prayer that lands
     * during a call does not announce "the adhan is playing" first and cancel it a
     * moment later: the channel is the only thing built here, and the service stops
     * itself before the window can expire.
     */
    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    /**
     * True once the platform accepted the foreground claim. When it refuses — a
     * background start the OEM does not allow, a missing permission, a channel the
     * user blocked — the adhan still plays and the card still says so; what is
     * lost is only the guarantee that the process is kept alive.
     */
    private var foreground = false

    private var notifId = NOTIF_ID

    private fun goForeground() {
        if (foreground) return
        foreground = try {
            ServiceCompat.startForeground(
                this, notifId, notification(),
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
                    ?.notify(notifId, notification())
            } catch (inner: Throwable) {
                Log.w(TAG, "adhan card could not be posted: " + inner.javaClass.simpleName)
            }
            false
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.let { if (it.hasExtra(EXTRA_NOTIF_ID)) notifId = it.getIntExtra(EXTRA_NOTIF_ID, NOTIF_ID) }
        if (intent?.action == ACTION_STOP) {
            stopEverything()
            return START_NOT_STICKY
        }
        // A call is up: the alarm stream is exempt from the call's ducking, so the adhan
        // would play into the earpiece over the caller. The prayer's card is already in
        // the shade from PrayerAlarm; the sound simply does not start, and it is not
        // played late when the call ends.
        if (inCallMode()) {
            stopSelf()
            return START_NOT_STICKY
        }
        // Past the call check: now the card may say the adhan is playing. The
        // notification carries the prayer card's own id, so the shade holds one card
        // for the prayer instead of two.
        goForeground()
        if (player == null) start(intent?.getStringExtra(EXTRA_SOUND) ?: Prefs(this).adhanSound())
        return START_NOT_STICKY
    }

    /**
     * الصوت: the adhan is media now, not an alarm. It follows the media volume and it
     * steps aside for a call or another player, which is what he chose after being
     * told that the alarm stream would ring through silent and do-not-disturb.
     */
    internal fun attrs() = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private fun start(soundId: String) {
        starts += 1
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
                // A bundled recording (the default one, or one of the named muezzins).
                // If the build does not carry the chosen one, the default plays: prayer
                // time is never silent.
                val chosen = if (soundId == AdhanSounds.BUNDLED) {
                    R.raw.adhan
                } else {
                    AdhanSounds.rawOf(this, soundId).takeIf { it != 0 } ?: R.raw.adhan
                }
                resources.openRawResourceFd(chosen)?.use { afd ->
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
            // Anything that is not a gain is a reason to stop: a phone call, another
            // player, or the system taking the stream away. The adhan never resumes by
            // itself — AUDIOFOCUS_LOSS (-1) is the permanent one and it is included here
            // on purpose, where the old comparison let it through.
            if (change != AudioManager.AUDIOFOCUS_GAIN) stopEverything()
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

        watchCallMode()
        startSession()
        liftMediaVolume()
        p.start()
        playing = true
        watchMediaVolume()
    }

    /**
     * المكالمة: while a call is up the phone switches the audio mode to ringing or
     * in-call, and the adhan — which plays on the alarm stream — keeps going and comes
     * out of the earpiece. Watching the mode needs no permission: on Android 12 and up
     * it is a listener, below that a short poll while the adhan plays.
     */
    private var modeListener: android.media.AudioManager.OnModeChangedListener? = null
    private var modePoll: android.os.Handler? = null
    private var modePollTask: Runnable? = null

    private fun inCall(): Boolean = inCallMode()

    private fun inCallMode(): Boolean {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return am.mode == AudioManager.MODE_IN_CALL || am.mode == AudioManager.MODE_RINGTONE
    }

    private fun watchCallMode() {
        val am = audio ?: return
        if (Build.VERSION.SDK_INT >= 31) {
            val listener = android.media.AudioManager.OnModeChangedListener { if (inCall()) stopEverything() }
            modeListener = listener
            am.addOnModeChangedListener(mainExecutor, listener)
        } else {
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            val task = object : Runnable {
                override fun run() {
                    if (inCall()) {
                        stopEverything()
                    } else {
                        handler.postDelayed(this, 400)
                    }
                }
            }
            modePoll = handler
            modePollTask = task
            handler.postDelayed(task, 400)
        }
    }

    private fun stopWatchingCallMode() {
        val am = audio
        modeListener?.let { if (am != null && Build.VERSION.SDK_INT >= 31) am.removeOnModeChangedListener(it) }
        modeListener = null
        modePollTask?.let { modePoll?.removeCallbacks(it) }
        modePollTask = null
        modePoll = null
    }

    private var mediaWatch: android.database.ContentObserver? = null
    private var mediaBefore = -1

    /**
     * The adhan plays on the alarm stream, which the volume keys do not touch. He
     * wanted the keys to silence it anyway, so the media level is watched while it
     * plays: the moment it moves at all, up or down, the adhan stops and the media
     * level is put back exactly where it was, so his music and videos are untouched.
     *
     * This reads the stored media volume through a content observer because Android
     * has no public callback for "the media level changed". It is the same route
     * every app doing this takes and it works on stock Android; on a heavily
     * modified build it is the one piece I cannot promise.
     */
    private fun watchMediaVolume() {
        val am = audio ?: return
        if (mediaWatch != null) return
        mediaBefore = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(-1)
        if (mediaBefore < 0) return
        val watcher = object : android.database.ContentObserver(
            android.os.Handler(android.os.Looper.getMainLooper())
        ) {
            override fun onChange(selfChange: Boolean) {
                val now = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(-1)
                if (now < 0 || now == mediaBefore) return
                val restore = mediaBefore
                mediaBefore = -1
                stopEverything()
                runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, restore, 0) }
            }
        }
        val ok = runCatching {
            contentResolver.registerContentObserver(
                android.provider.Settings.System.CONTENT_URI, true, watcher
            )
        }.isSuccess
        if (ok) mediaWatch = watcher else mediaBefore = -1
    }

    private fun stopWatchingMediaVolume() {
        mediaWatch?.let { runCatching { contentResolver.unregisterContentObserver(it) } }
        mediaWatch = null
        mediaBefore = -1
    }

    private fun stopIntent(): PendingIntent = PendingIntent.getService(
        this, 1,
        Intent(this, AdhanService::class.java).setAction(ACTION_STOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun notification() = NotificationCompat.Builder(this, CH_PLAY)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(AppText.s(this, R.string.adhan_playing_title))
        .setContentText(AppText.s(this, R.string.adhan_playing_text))
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setCategory(NotificationCompat.CATEGORY_SERVICE)
        .setSilent(true)
        .setOngoing(false)
        .setAutoCancel(true)
        // Tapping the card anywhere stops the adhan, not opens the app: stopping has to
        // be the easy thing to do at 4am, and the app is one tap away in the shade.
        .setContentIntent(stopIntent())
        .addAction(0, AppText.s(this, R.string.adhan_stop), stopIntent())
        .setDeleteIntent(stopIntent())
        .build()

    /**
     * الجلسة: a media session, so the adhan behaves like any other playback — the
     * phone's media controls, the lock screen and a Bluetooth car kit show it and can
     * stop it. The stop action lands here and takes the card down with it.
     */
    internal fun startSession() {
        val s = MediaSession(this, "islamna-adhan")
        s.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS)
        s.setCallback(object : MediaSession.Callback() {
            override fun onStop() = stopEverything()
            override fun onPause() = stopEverything()
        })
        sessionTitle = AppText.s(this, R.string.adhan_playing_title)
        s.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, sessionTitle)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, AppText.s(this, R.string.adhan_playing_text))
                .build()
        )
        sessionActions = PlaybackState.ACTION_STOP or PlaybackState.ACTION_PAUSE
        s.setPlaybackState(
            PlaybackState.Builder()
                .setActions(sessionActions)
                .setState(PlaybackState.STATE_PLAYING, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f)
                .build()
        )
        s.isActive = true
        session = s
    }

    /**
     * الصوت: media means his media volume, which can be almost off. If it is very low
     * when the adhan starts, it is raised to a level that can be heard and put back
     * exactly as it was when the adhan ends — nothing of his is left changed.
     */
    private fun liftMediaVolume() {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val now = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val floor = (max * 0.6f).toInt().coerceAtLeast(1)
        if (now in 1 until floor) {
            savedVolume = now
            runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, floor, 0) }
        }
    }

    private fun restoreMediaVolume() {
        val was = savedVolume ?: return
        savedVolume = null
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, was, 0) }
    }

    private fun stopEverything() {
        playing = false
        stopWatchingCallMode()
        stopWatchingMediaVolume()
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
        session?.isActive = false
        runCatching { session?.release() }
        session = null
        restoreMediaVolume()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        (getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.cancel(notifId)
        stopSelf()
    }

    /** Swiped out of recents: the adhan stops and its card leaves the shade with it. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        stopEverything()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        playing = false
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
        run {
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

        /** True while the adhan is sounding, so a screen can offer its own stop. */
        @Volatile var playing = false

        /** How many times the audio was actually started; a test reads this. */
        @Volatile var starts = 0
        private const val TAG = "AdhanService"
        const val CH_PLAY = "prayer_adhan_play"
        const val NOTIF_ID = 7711

        const val EXTRA_SOUND = "sound_id"

        /** The prayer card's id, so the service replaces that card instead of adding one. */
        const val EXTRA_NOTIF_ID = "notif_id"

        fun start(context: Context, soundId: String? = null, notifId: Int = NOTIF_ID) {
            val intent = Intent(context, AdhanService::class.java)
            if (soundId != null) intent.putExtra(EXTRA_SOUND, soundId)
            intent.putExtra(EXTRA_NOTIF_ID, notifId)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
