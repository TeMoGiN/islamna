package com.temoogin.nadi

import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/**
 * الاستماع للقرآن: choose the surah and the reciter, play or pause, and download the
 * surah for offline listening when wanted. The screen only drives [ListenService]; the
 * sound itself is the service's, so it keeps playing when the screen closes.
 */
class ListenActivity : SimpleBase() {

    companion object {
        const val EXTRA_SURAH = "surah"
        const val EXTRA_AYAH = "ayah"
    }

    private lateinit var prefs: ListenPrefs
    private var surah = 1
    private var downloading = false
    private var failed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_listen)
        BottomNav.attach(this, BottomNav.SECTIONS)

        prefs = ListenPrefs(this)
        AudioStore.clearReplaced(this)
        surah = intent.getIntExtra(EXTRA_SURAH, if (ListenService.playing) ListenService.surah else prefs.lastSurah())
        surah = surah.coerceIn(1, 114)

        findViewById<TextView>(R.id.tvListenSurah).setOnClickListener { pickSurah() }
        findViewById<View>(R.id.btnListenPlay).setOnClickListener {
            if (ListenService.playing) {
                ListenService.command(this, ListenService.ACTION_TOGGLE)
            } else {
                // The saved position belongs to the surah that was playing, not to any surah.
                // Resume where he stopped in this surah: the service's own position when
                // it is the same surah, otherwise the saved one — never the saved ayah of
                // a different surah.
                val from = when {
                    ListenService.surah == surah -> ListenService.ayah.coerceIn(1, ayahCount())
                    prefs.lastSurah() == surah -> prefs.lastAyah().coerceIn(1, ayahCount())
                    else -> 1
                }
                ListenService.play(this, surah, from)
            }
        }
        findViewById<View>(R.id.btnListenNext).setOnClickListener {
            surah = if (surah >= 114) 1 else surah + 1
            ListenService.play(this, surah, 1)
            refresh()
        }
        findViewById<View>(R.id.btnListenRepeat).setOnClickListener {
            prefs.setRepeat(!prefs.repeat())
            refresh()
        }
        findViewById<View>(R.id.btnListenSleep30).setOnClickListener {
            ListenService.command(this, ListenService.ACTION_SLEEP, 30)
            refresh()
        }
        findViewById<View>(R.id.btnListenSleep60).setOnClickListener {
            ListenService.command(this, ListenService.ACTION_SLEEP, 60)
            refresh()
        }
        findViewById<View>(R.id.btnListenDownload).setOnClickListener { startDownload() }
        findViewById<View>(R.id.btnListenDelete).setOnClickListener {
            AudioStore.delete(this, reciter(), surah)
            refresh()
        }

        buildReciters()
        refresh()
    }

    override fun onResume() {
        super.onResume()
        Accent.check(this)
        ListenService.onChange = { runOnUiThread { refresh() } }
        refresh()
    }

    override fun onPause() {
        ListenService.onChange = null
        super.onPause()
    }

    private fun reciter(): Reciters.Reciter = Reciters.byId(prefs.reciterId())

    private fun ayahCount(): Int = Quran.index(this).firstOrNull { it.number == surah }?.ayahCount ?: 0

    private fun name(): String = Quran.index(this).firstOrNull { it.number == surah }?.name ?: ""

    private fun pickSurah() {
        val list = Quran.index(this)
        val titles = list.map { getString(R.string.listen_surah_item, TimeFormat.arabic(it.number), it.name) }.toTypedArray()
        NadiDialog.choice(
            this,
            getString(R.string.listen_choose_surah),
            titles.toList(),
            list.indexOfFirst { it.number == surah }
        ) { which ->
            surah = list[which].number
            refresh()
        }
    }

    private fun buildReciters() {
        val row = findViewById<LinearLayout>(R.id.rowListenReciters)
        row.removeAllViews()
        val chosen = prefs.reciterId()
        for (r in Reciters.all) {
            val chip = TextView(this)
            chip.text = r.name
            chip.textSize = 13f
            chip.gravity = Gravity.CENTER
            chip.setPadding(dp(12), dp(9), dp(12), dp(9))
            val on = r.id == chosen
            chip.setBackgroundResource(if (on) R.drawable.bg_pill_on else R.drawable.bg_section_tile)
            chip.setTextColor(if (on) Accent.color(this, R.attr.nadiOnAccent) else getColor(R.color.tezhip_ink))
            chip.setOnClickListener {
                prefs.setReciterId(r.id)
                // Switching the reciter mid-surah restarts the ayah on the new voice
                // instead of carrying on with the old one and changing mid-surah.
                if (ListenService.playing) ListenService.play(this, ListenService.surah, ListenService.ayah)
                buildReciters()
                refresh()
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.marginEnd = dp(6)
            row.addView(chip, lp)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun refresh() {
        val count = ayahCount()
        val saved = AudioStore.saved(this, reciter(), surah)
        findViewById<TextView>(R.id.tvListenSurah).text =
            getString(R.string.listen_surah_line, name(), TimeFormat.arabic(count))

        val playingThis = ListenService.playing && ListenService.surah == surah
        findViewById<TextView>(R.id.btnListenPlay).setText(
            if (playingThis) R.string.listen_pause else R.string.listen_play
        )
        findViewById<TextView>(R.id.tvListenNow).text =
            if (ListenService.playing || ListenService.surah == surah) {
                getString(
                    R.string.listen_now,
                    TimeFormat.arabic(if (ListenService.playing) ListenService.ayah else prefs.lastAyah())
                )
            } else {
                getString(R.string.listen_ready, TimeFormat.arabic(1))
            }

        val error = findViewById<TextView>(R.id.tvListenError)
        val why = ListenService.lastError
        if (why != null && !ListenService.playing) {
            error.visibility = View.VISIBLE
            error.text = why
        } else {
            error.visibility = View.GONE
        }

        findViewById<TextView>(R.id.btnListenRepeat).setText(
            if (prefs.repeat()) R.string.listen_repeat_on else R.string.listen_repeat
        )

        val sleep = findViewById<TextView>(R.id.tvListenSleep)
        val left = ListenService.sleepingUntil - System.currentTimeMillis()
        if (left > 0) {
            sleep.visibility = View.VISIBLE
            sleep.text = getString(R.string.listen_sleep_left, TimeFormat.arabic((left / 60_000L).toInt().coerceAtLeast(1)))
        } else {
            sleep.visibility = View.GONE
        }

        val info = findViewById<TextView>(R.id.tvListenDownload)
        info.text = when {
            failed -> getString(R.string.listen_download_failed)
            downloading -> getString(R.string.listen_downloading, TimeFormat.arabic(saved), TimeFormat.arabic(count))
            saved >= count && count > 0 -> getString(R.string.listen_saved, TimeFormat.arabic(count))
            saved > 0 -> getString(R.string.listen_partly_saved, TimeFormat.arabic(saved), TimeFormat.arabic(count))
            else -> getString(R.string.listen_not_saved, TimeFormat.arabic(count))
        }
        findViewById<TextView>(R.id.btnListenDownload).visibility = if (saved >= count && count > 0) View.GONE else View.VISIBLE
        findViewById<TextView>(R.id.btnListenDelete).visibility = if (saved > 0) View.VISIBLE else View.GONE
    }

    private fun startDownload() {
        if (downloading) return
        failed = false
        downloading = true
        refresh()
        val chosen = reciter()
        val s = surah
        Thread {
            AudioStore.download(
                applicationContext, chosen, s,
                onProgress = { done, total ->
                    runOnUiThread {
                        findViewById<TextView>(R.id.tvListenDownload).text =
                            getString(R.string.listen_downloading, TimeFormat.arabic(done), TimeFormat.arabic(total))
                    }
                }
            )
            runOnUiThread {
                downloading = false
                if (AudioStore.saved(this, chosen, s) == 0) failed = true
                refresh()
            }
        }.start()
    }
}
