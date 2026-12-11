package com.temoogin.nadi

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** الإعدادات: where the app is pointed and how it reads. */
class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var rows: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        prefs = Prefs(this)
        rows = findViewById(R.id.colSettings)
        build()
        styleBand()
    }

    private fun build() {
        rows.removeAllViews()
        val city = prefs.city()

        row(getString(R.string.set_city), city.name) {
            SettingsDialogs.country(this, prefs) { recreate() }
        }
        row(getString(R.string.set_method), prefs.method().label) {
            SettingsDialogs.method(this, prefs) { recreate() }
        }
        row(
            getString(R.string.set_asr),
            if (prefs.hanafi()) getString(R.string.asr_hanafi) else getString(R.string.asr_standard)
        ) {
            SettingsDialogs.asr(this, prefs) { recreate() }
        }
        row(getString(R.string.set_adjust), getString(R.string.set_adjust_hint)) {
            SettingsDialogs.adjust(this, prefs) { PrayerAlarm.scheduleAll(this) }
        }
        row(
            getString(R.string.set_sound),
            when (prefs.sound()) {
                Prefs.SOUND_ADHAN -> getString(R.string.sound_adhan)
                Prefs.SOUND_SILENT -> getString(R.string.sound_silent)
                else -> getString(R.string.sound_notify)
            }
        ) {
            SettingsDialogs.sound(this, prefs) { recreate() }
        }
        row(getString(R.string.set_reminder), reminderLabel()) {
            SettingsDialogs.reminder(this, prefs) { PrayerAlarm.scheduleAll(this) }
        }
        row(
            getString(R.string.set_language),
            if (currentLanguage() == "en") getString(R.string.language_en) else getString(R.string.language_ar)
        ) {
            val next = if (currentLanguage() == "en") "ar" else "en"
            androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                androidx.core.os.LocaleListCompat.forLanguageTags(next)
            )
            recreate()
        }
        row(
            getString(R.string.set_clock),
            if (prefs.hour24()) getString(R.string.clock_24) else getString(R.string.clock_12)
        ) {
            prefs.setHour24(!prefs.hour24())
            recreate()
        }
        addFootNote()
        addCrashRow()
        addClose()
    }

    /** "١٠ دقايق" - the current lead time only, or that there is no reminder. */
    private fun reminderLabel(): String {
        val m = prefs.reminderMinutes()
        return if (m <= 0) getString(R.string.reminder_off)
        else getString(R.string.reminder_value, digits(m))
    }

    private fun digits(n: Int): String = TimeFormat.arabic(n)

    private fun currentLanguage(): String {
        val tags = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
        val tag = if (tags.isEmpty) java.util.Locale.getDefault().language else tags.toLanguageTags()
        return if (tag.startsWith("en")) "en" else "ar"
    }

    private fun row(title: String, value: String, onClick: () -> Unit) {
        val item = LinearLayout(this)
        item.orientation = LinearLayout.HORIZONTAL
        item.setBackgroundResource(R.drawable.bg_tezhip_card)
        val pad = (14 * resources.displayMetrics.density).toInt()
        item.setPadding(pad, pad, pad, pad)
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.bottomMargin = (10 * resources.displayMetrics.density).toInt()
        item.layoutParams = lp
        item.isClickable = true
        item.setOnClickListener { onClick() }

        val label = TextView(this)
        label.text = title
        label.textSize = 15f
        label.setTextColor(getColor(R.color.tezhip_ink))
        item.addView(label, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val shown = TextView(this)
        shown.text = value
        shown.textSize = 13.5f
        shown.setTextColor(getColor(R.color.nadi_accent))
        item.addView(shown)

        val chevron = androidx.appcompat.widget.AppCompatImageView(this)
        chevron.setImageResource(R.drawable.ic_chevron)
        val cp = LinearLayout.LayoutParams(dp(16), dp(16))
        cp.marginStart = dp(6)
        item.addView(chevron, cp)

        rows.addView(item)
    }

    /** Where the times come from, and the Hijri note, at the foot of the list. */
    private fun addFootNote() {
        val note = TextView(this)
        val method = prefs.method()
        val methodLabel = if (prefs.hanafi()) {
            "${method.label} • ${getString(R.string.asr_hanafi)}"
        } else {
            "${method.label} • ${getString(R.string.asr_standard)}"
        }
        note.text = "${getString(R.string.method)}\n$methodLabel\n${getString(R.string.hijri_note)}"
        note.textSize = 11f
        note.gravity = android.view.Gravity.CENTER
        note.setTextColor(getColor(R.color.nadi_text_secondary))
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = dp(6)
        rows.addView(note, lp)
    }

    /** Only there when a crash report is waiting to be shared. */
    private fun addCrashRow() {
        val file = java.io.File(filesDir, NadiApp.CRASH_FILE)
        if (!file.exists()) return
        row(getString(R.string.crash_share), "") {
            try {
                val share = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_SUBJECT, getString(R.string.crash_subject))
                    putExtra(android.content.Intent.EXTRA_TEXT, file.readText())
                }
                startActivity(android.content.Intent.createChooser(share, getString(R.string.crash_share)))
                file.delete()
                recreate()
            } catch (t: Throwable) {
                // nothing to do: the row stays for the next attempt
            }
        }
    }

    /** A way back that is visible, not only the system button. */
    private fun addClose() {
        val close = TextView(this)
        close.text = getString(R.string.more_close)
        close.textSize = 13f
        close.gravity = android.view.Gravity.CENTER
        close.setTextColor(getColor(R.color.nadi_accent))
        close.isClickable = true
        close.setOnClickListener { finish() }
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(44)
        )
        lp.topMargin = dp(4)
        rows.addView(close, lp)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    /** The band keeps its drawn proportions and its title fits inside it. */
    private fun styleBand() {
        val box = findViewById<android.view.View>(R.id.boxBand)
        val title = findViewById<TextView>(R.id.tvTitle)
        box.post {
            val width = (box.parent as? android.view.View)?.width ?: box.width
            if (width <= 0) return@post
            val params = box.layoutParams
            params.height = (width * 0.15f).toInt()
            box.layoutParams = params
            val probe = android.text.TextPaint(title.paint)
            var size = width * 0.052f
            while (size > 8f) {
                probe.textSize = size
                if (probe.measureText(title.text.toString()) <= width * 0.72f) break
                size -= 0.5f
            }
            title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size)
        }
    }
}
