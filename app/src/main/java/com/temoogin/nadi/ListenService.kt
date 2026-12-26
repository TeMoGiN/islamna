package com.temoogin.nadi

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat

/**
 * الاستماع للقرآن: plays one ayah at a time, ayah by ayah, and keeps going with the
 * screen off because it is a media foreground service with a MediaSession.
 *
 * A file already downloaded plays from the device; otherwise it streams the address for
 * that ayah. Nothing is preloaded and nothing ships in the APK.
 */
class ListenService : Service() {

    companion object {
        const val ACTION_PLAY = "com.temoogin.nadi.LISTEN_PLAY"
        const val ACTION_TOGGLE = "com.temoogin.nadi.LISTEN_TOGGLE"
        const val ACTION_NEXT_SURAH = "com.temoogin.nadi.LISTEN_NEXT_SURAH"
        const val ACTION_STOP = "com.temoogin.nadi.LISTEN_STOP"
        const val ACTION_SLEEP = "com.temoogin.nadi.LISTEN_SLEEP"

        const val EXTRA_SURAH = "surah"
        const val EXTRA_AYAH = "ayah"
        const val EXTRA_MINUTES = "minutes"

        private const val CHANNEL = "listen"
        private const val NOTIFICATION_ID = 4212

        /** The screen reads this to stay in step with the service. */
        @Volatile var playing = false
        @Volatile var surah = 1
        @Volatile var ayah = 1
        @Volatile var sleepingUntil = 0L
        /** Why the last attempt did not play, or null when it did. */
        @Volatile var lastError: String? = null

        /** How many times playback was actually started; a test reads this. */
        @Volatile var starts = 0
        var onChange: (() -> Unit)? = null

        fun play(context: Context, surah: Int, ayah: Int) {
            val intent = Intent(context, ListenService::class.java)
                .setAction(ACTION_PLAY)
                .putExtra(EXTRA_SURAH, surah)
                .putExtra(EXTRA_AYAH, ayah)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
        }

        fun command(context: Context, action: String, minutes: Int = 0) {
            val intent = Intent(context, ListenService::class.java).setAction(action)
            if (minutes > 0) intent.putExtra(EXTRA_MINUTES, minutes)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
        }
    }

    private var player: MediaPlayer? = null
    private var session: MediaSession? = null
    private val handler = Handler(Looper.getMainLooper())
    private val stopForSleep = Runnable { stopPlayback() }
    private var focus: AudioFocusRequest? = null
    private var noisy: BroadcastReceiver? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        session = MediaSession(this, "islamna-listen").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = start()
                override fun onPause() = pause()
                override fun onSkipToNext() = nextSurah()
                override fun onStop() = stopPlayback()
            })
            isActive = true
        }
        // Headphones pulled out stop the sound instead of playing it to the room.
        noisy = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) = pause()
        }
        registerReceiver(noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
    }

    private fun requestFocus(): Boolean {
        val manager = getSystemService(AudioManager::class.java) ?: return true
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) pause()
            }
            .build()
        focus = request
        return manager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun releaseFocus() {
        focus?.let { getSystemService(AudioManager::class.java)?.abandonAudioFocusRequest(it) }
        focus = null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prefs = ListenPrefs(this)
        when (intent?.action) {
            ACTION_PLAY -> {
                val s = intent.getIntExtra(EXTRA_SURAH, prefs.lastSurah())
                val a = intent.getIntExtra(EXTRA_AYAH, prefs.lastAyah())
                val wantedSurah = s.coerceIn(1, 114)
                val wantedAyah = a.coerceAtLeast(1)
                // A play request that arrives while something is already playing is a
                // change of surah, ayah or reciter: it is applied, not dropped. Without
                // this the next-surah button and the reciter switch did nothing at all
                // while the recitation was running.
                val changed = wantedSurah != surah || wantedAyah != ayah || playing
                surah = wantedSurah
                ayah = wantedAyah
                if (changed) stopCurrent() else start()
            }
            ACTION_TOGGLE -> if (playing) pause() else start()
            ACTION_NEXT_SURAH -> nextSurah()
            ACTION_SLEEP -> {
                val minutes = intent.getIntExtra(EXTRA_MINUTES, 0)
                handler.removeCallbacks(stopForSleep)
                sleepingUntil = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L
                if (minutes > 0) handler.postDelayed(stopForSleep, minutes * 60_000L)
                notifyState()
            }
            ACTION_STOP -> stopPlayback()
            else -> startForeground(NOTIFICATION_ID, notification())
        }
        startForeground(NOTIFICATION_ID, notification())
        return START_STICKY
    }

    private fun reciter(): Reciters.Reciter = Reciters.byId(ListenPrefs(this).reciterId())

    private fun ayahCount(s: Int): Int = Quran.index(this).firstOrNull { it.number == s }?.ayahCount ?: 0

    /** Lets go of the current ayah so the next request starts cleanly. */
    private fun stopCurrent() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        playing = false
        start()
    }

    private fun start() {
        if (playing) return
        starts += 1
        if (!requestFocus()) {
            notifyState()
            return
        }
        val local = AudioStore.file(this, reciter(), surah, ayah)
        val useLocal = AudioStore.has(this, reciter(), surah, ayah)
        val media = MediaPlayer()
        media.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        try {
            if (useLocal) media.setDataSource(local.absolutePath)
            else media.setDataSource(Reciters.url(this, reciter(), surah, ayah))
            media.setOnPreparedListener {
                it.start()
                playing = true
                lastError = null
                notifyState()
            }
            media.setOnCompletionListener { onAyahFinished() }
            media.setOnErrorListener { _, _, _ ->
                playing = false
                // Say it on the screen: a press that does nothing looks like a broken button.
                lastError = getString(R.string.listen_error)
                notifyState()
                true
            }
            media.prepareAsync()
            player?.release()
            player = media
        } catch (t: Throwable) {
            runCatching { media.release() }
            playing = false
            lastError = getString(R.string.listen_error)
            notifyState()
        }
    }

    private fun pause() {
        runCatching { player?.takeIf { it.isPlaying }?.pause() }
        playing = false
        releaseFocus()
        notifyState()
    }

    private fun onAyahFinished() {
        val count = ayahCount(surah)
        if (ayah < count) {
            ayah += 1
            player?.release()
            player = null
            playing = false
            start()
        } else if (ListenPrefs(this).repeat()) {
            ayah = 1
            player?.release()
            player = null
            playing = false
            start()
        } else {
            playing = false
            notifyState()
            stopForeground(false)
        }
    }

    private fun nextSurah() {
        surah = if (surah >= 114) 1 else surah + 1
        ayah = 1
        player?.release()
        player = null
        playing = false
        start()
    }

    private fun stopPlayback() {
        handler.removeCallbacks(stopForSleep)
        sleepingUntil = 0L
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        playing = false
        releaseFocus()
        ListenPrefs(this).setLast(surah, ayah)
        notifyState()
        stopForeground(true)
        stopSelf()
    }

    /**
     * The app was swiped out of recents. A media service outlives its task, so without
     * this the player, the media session and its card all stayed in the shade with the
     * app gone. Only task removal comes here: while the task is alive, background
     * playback is untouched.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        teardown()
        super.onTaskRemoved(rootIntent)
    }

    private fun teardown() {
        handler.removeCallbacks(stopForSleep)
        sleepingUntil = 0L
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        playing = false
        releaseFocus()
        session?.isActive = false
        runCatching { session?.release() }
        session = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        (getSystemService(NotificationManager::class.java))?.cancel(NOTIFICATION_ID)
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(stopForSleep)
        runCatching { player?.release() }
        player = null
        session?.isActive = false
        session?.release()
        noisy?.let { runCatching { unregisterReceiver(it) } }
        noisy = null
        playing = false
        super.onDestroy()
    }

    private fun name(s: Int): String = Quran.index(this).firstOrNull { it.number == s }?.name ?: ""

    private fun notifyState() {
        ListenPrefs(this).setLast(surah, ayah)
        val state = if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        session?.setPlaybackState(
            PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_STOP or PlaybackState.ACTION_SKIP_TO_NEXT)
                .setState(state, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f)
                .build()
        )
        session?.setMetadata(
            android.media.MediaMetadata.Builder()
                .putString(android.media.MediaMetadata.METADATA_KEY_TITLE, name(surah))
                .putString(android.media.MediaMetadata.METADATA_KEY_ARTIST, getString(R.string.listen_now, TimeFormat.arabic(ayah)))
                .build()
        )
        if (playing || player != null) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.notify(NOTIFICATION_ID, notification())
        }
        onChange?.invoke()
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        run {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, AppText.s(this, R.string.listen_channel), NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, ListenActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val toggle = PendingIntent.getService(
            this, 1, Intent(this, ListenService::class.java).setAction(ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val next = PendingIntent.getService(
            this, 2, Intent(this, ListenService::class.java).setAction(ACTION_NEXT_SURAH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 3, Intent(this, ListenService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(name(surah))
            .setContentText(AppText.s(this, R.string.listen_now, TimeFormat.arabic(ayah)))
            .setContentIntent(open)
            .setOngoing(playing)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, getString(if (playing) R.string.listen_pause else R.string.listen_play), toggle)
            .addAction(0, getString(R.string.listen_next_surah), next)
            .addAction(0, getString(R.string.listen_stop), stop)
        return builder.build()
    }
}
