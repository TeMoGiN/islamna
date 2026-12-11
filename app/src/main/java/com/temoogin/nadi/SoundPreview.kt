package com.temoogin.nadi

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build

/**
 * Plays one sound at a time so a sound can be heard before it is chosen.
 *
 * It asks for audio focus for the length of the preview and stops if it loses
 * it, so the real adhan is never played over the top of it. Nothing here keeps
 * playing once the dialog that owns it is gone.
 */
class SoundPreview(context: Context, private val onFocusLost: () -> Unit) {

    private val app = context.applicationContext
    private var player: MediaPlayer? = null
    private var ringtone: Ringtone? = null
    private var audio: AudioManager? = null
    private var focus: AudioFocusRequest? = null
    private var legacyFocus: AudioManager.OnAudioFocusChangeListener? = null

    private fun attrs() = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    fun play(kind: String) {
        stop()
        when (kind) {
            Prefs.SOUND_ADHAN -> playAdhan()
            Prefs.SOUND_NOTIFY -> {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) ?: return
                ringtone = RingtoneManager.getRingtone(app, uri)?.also { it.play() }
            }
            else -> Unit
        }
    }

    private fun playAdhan() {
        val p = MediaPlayer()
        p.setAudioAttributes(attrs())
        try {
            app.resources.openRawResourceFd(R.raw.adhan)?.use { afd ->
                p.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            } ?: return
            p.prepare()
        } catch (t: Throwable) {
            p.release()
            return
        }
        p.setOnCompletionListener { stop(); onFocusLost() }
        player = p
        requestFocus()
        p.start()
    }

    private fun requestFocus() {
        val am = app.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audio = am
        val listener = AudioManager.OnAudioFocusChangeListener { change ->
            if (change <= AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                stop()
                onFocusLost()
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs())
                .setOnAudioFocusChangeListener(listener)
                .build()
            focus = request
            am.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(listener, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            legacyFocus = listener
        }
    }

    fun stop() {
        player?.let {
            try {
                if (it.isPlaying) it.stop()
            } catch (_: Throwable) {
            }
            it.release()
        }
        player = null
        ringtone?.let { try { if (it.isPlaying) it.stop() } catch (_: Throwable) {} }
        ringtone = null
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
        audio = null
    }
}
