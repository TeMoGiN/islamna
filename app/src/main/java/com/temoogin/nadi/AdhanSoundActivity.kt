package com.temoogin.nadi

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * «صوت الأذان»: every recording the app can play, one card each, with the
 * muezzin and the mosque named, a preview, a download, and the chosen one
 * marked.
 *
 * The bundled recording is always first and always works: it needs no download,
 * so the app never depends on the network for prayer time. Everything else comes
 * from `assets/adhan_sounds.json`, so a cleared recording is added by adding an
 * entry there.
 */
class AdhanSoundActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var list: LinearLayout
    private var playingId: String? = null
    private var preview: android.media.MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_adhan_sounds)
        prefs = Prefs(this)
        list = findViewById(R.id.listAdhanSounds)
        findViewById<View>(R.id.btnCloseAdhanSounds).setOnClickListener { finish() }
        build()
    }

    override fun onPause() {
        super.onPause()
        stopPreview()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun build() {
        list.removeAllViews()
        // The downloadable muezzins are still out of this screen; the four recordings that
        // ship inside the app are here, and the choice between them is kept.
        val packed = AdhanSounds.packed(this)
        // A stored choice this build cannot play — a downloaded recording whose file is
        // gone, or a bundled one the build does not carry — falls back to the default,
        // so the screen always shows exactly one recording as chosen.
        var chosen = prefs.adhanSound()
        if (chosen != AdhanSounds.BUNDLED && packed.none { it.id == chosen }) {
            prefs.setAdhanSound(AdhanSounds.BUNDLED)
            chosen = AdhanSounds.BUNDLED
        }
        list.addView(
            card(
                id = AdhanSounds.BUNDLED,
                title = getString(R.string.adhan_bundled_name),
                note = getString(R.string.adhan_bundled_note),
                chosen = chosen == AdhanSounds.BUNDLED,
                downloaded = true,
                sound = null
            )
        )
        for (sound in packed) {
            list.addView(
                card(
                    id = sound.id,
                    title = getString(sound.titleRes),
                    note = getString(R.string.adhan_packed_note),
                    chosen = chosen == sound.id,
                    downloaded = true,
                    sound = null
                )
            )
        }
    }

    private fun card(
        id: String,
        title: String,
        note: String,
        chosen: Boolean,
        downloaded: Boolean,
        sound: AdhanSounds.Sound?
    ): View {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setBackgroundResource(R.drawable.bg_tezhip_card)
        card.setPadding(dp(16), dp(14), dp(16), dp(12))
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.bottomMargin = dp(10)
        card.layoutParams = lp

        val name = TextView(this)
        name.text = title
        name.setTextColor(getColor(R.color.tezhip_ink))
        name.textSize = 16f
        name.setTypeface(name.typeface, android.graphics.Typeface.BOLD)
        card.addView(name)

        if (note.isNotEmpty()) {
            val sub = TextView(this)
            sub.text = note
            sub.setTextColor(getColor(R.color.nadi_text_secondary))
            sub.textSize = 12.5f
            sub.setPadding(0, dp(3), 0, 0)
            card.addView(sub)
        }

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(10), 0, 0)
        card.addView(row)

        val status = TextView(this)
        status.text = if (chosen) getString(R.string.adhan_selected) else ""
        status.setTextColor(Accent.color(this))
        status.textSize = 13f
        status.setTypeface(status.typeface, android.graphics.Typeface.BOLD)
        row.addView(
            status,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        progress.max = 100
        progress.visibility = View.GONE
        row.addView(progress, LinearLayout.LayoutParams(dp(90), dp(10)).apply { marginEnd = dp(8) })

        val action = TextView(this)
        action.setTextColor(Accent.color(this))
        action.textSize = 14f
        action.setPadding(dp(10), dp(8), dp(10), dp(8))
        action.text = when {
            downloaded -> if (chosen) "" else getString(R.string.adhan_use)
            else -> getString(R.string.adhan_download)
        }
        action.visibility = if (action.text.isEmpty()) View.GONE else View.VISIBLE
        row.addView(action)

        val preview = ImageButton(this)
        preview.setBackgroundColor(0x00000000)
        preview.setImageResource(if (playingId == id) R.drawable.ic_stop else R.drawable.ic_play)
        preview.contentDescription = getString(
            if (playingId == id) R.string.preview_stop else R.string.preview_play
        )
        preview.visibility = if (downloaded) View.VISIBLE else View.GONE
        preview.setPadding(dp(8), dp(8), dp(8), dp(8))
        row.addView(preview)

        fun choose() {
            prefs.setAdhanSound(id)
            if (prefs.sound() != Prefs.SOUND_ADHAN) {
                // Choosing a recording is a statement about what should play.
                prefs.setSound(Prefs.SOUND_ADHAN)
            }
            build()
        }

        preview.setOnClickListener {
            if (playingId == id) stopPreview() else startPreview(id)
        }

        action.setOnClickListener {
            if (downloaded) {
                choose()
            } else if (sound != null) {
                action.visibility = View.GONE
                progress.visibility = View.VISIBLE
                progress.progress = 0
                AdhanSounds.download(
                    this,
                    sound,
                    onProgress = { percent ->
                        runOnUiThread { progress.progress = percent }
                    },
                    onDone = { ok ->
                        runOnUiThread {
                            progress.visibility = View.GONE
                            if (ok) {
                                choose()
                            } else {
                                // A broken download must not become the selection.
                                if (prefs.adhanSound() == id) prefs.setAdhanSound(AdhanSounds.BUNDLED)
                                android.widget.Toast.makeText(
                                    this, getString(R.string.adhan_failed),
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                                build()
                            }
                        }
                    }
                )
            }
        }

        return card
    }

    /**
     * A preview is a few seconds of sound in a screen he is looking at, so it
     * plays here rather than in the service: no foreground-service rules, no
     * stop-then-start race, and a failure he can see. Same USAGE_ALARM path as
     * the real adhan, so what he hears now is what he will hear at prayer time.
     */
    private fun startPreview(id: String) {
        stopPreview()
        val player = android.media.MediaPlayer()
        player.setAudioAttributes(
            android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        try {
            val file = AdhanSounds.playable(this, id)
            val raw = AdhanSounds.rawOf(this, id)
            if (file != null) {
                player.setDataSource(file.absolutePath)
            } else {
                // A bundled recording: the one he picked, or the default when this build
                // does not carry it.
                val chosen = if (raw != 0) raw else R.raw.adhan
                resources.openRawResourceFd(chosen)?.use { afd ->
                    player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                } ?: throw IllegalStateException("no recording")
            }
            player.prepare()
        } catch (t: Throwable) {
            player.release()
            android.widget.Toast.makeText(
                this, getString(R.string.adhan_preview_failed), android.widget.Toast.LENGTH_LONG
            ).show()
            return
        }
        player.setOnCompletionListener { stopPreview() }
        player.setOnErrorListener { _, _, _ ->
            stopPreview()
            true
        }
        preview = player
        playingId = id
        player.start()
        build()
    }

    private fun stopPreview() {
        preview?.let { p ->
            try {
                if (p.isPlaying) p.stop()
            } catch (t: Throwable) {
                // already finished
            }
            p.release()
        }
        preview = null
        if (playingId != null) {
            playingId = null
            build()
        }
    }

    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }
}
