package com.temoogin.nadi

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** الإعدادات: where the app is pointed and how it reads. */
class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var rows: LinearLayout

    /** The system's answer when the rows were last built, to notice it changing. */
    private var canFullScreenShown: Boolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        prefs = Prefs(this)
        rows = findViewById(R.id.colSettings)
        canFullScreenShown = ScreenPolicy.canFullScreen(this)
        build()
        styleBand()
        // the times may have changed since the last open; book them again
        AdhkarAlarm.scheduleAll(this)
    }

    /**
     * He leaves for the system page to allow the full-screen alerts and comes back:
     * the answer can only have changed while he was away, so the rows are rebuilt the
     * moment it does. Without this the "required" row stayed on screen after granting.
     */
    override fun onResume() {
        super.onResume()
        val now = ScreenPolicy.canFullScreen(this)
        val shown = canFullScreenShown
        canFullScreenShown = now
        if (shown != null && shown != now) build()
    }

    private fun build() {
        rows.removeAllViews()
        val city = prefs.city()

        // Only when the permission is actually missing: the prayer alert cannot be
        // shown without it, and Android stops offering the prompt after two refusals,
        // so the app has to say it and offer the way to fix it.
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            row(
                getString(R.string.set_notifications_off),
                getString(R.string.allow),
                getString(R.string.set_notifications_off_hint)
            ) {
                try {
                    startActivity(
                        android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName)
                    )
                } catch (t: Throwable) {
                    // some builds do not expose that screen; nothing else to do
                }
            }
        }

        row(getString(R.string.set_city), city.name) {
            SettingsDialogs.country(this, prefs) { recreate() }
        }
        row(getString(R.string.set_method), prefs.method().label(this)) {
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
        if (!PowerHelp.isExempt(this)) {
            row(getString(R.string.set_battery_title), getString(R.string.set_battery_hint)) {
                android.app.AlertDialog.Builder(this)
                    .setTitle(R.string.set_battery_title)
                    .setMessage(R.string.set_battery_body)
                    .setPositiveButton(R.string.set_battery_open) { _, _ ->
                        if (!PowerHelp.ask(this)) {
                            android.app.AlertDialog.Builder(this)
                                .setTitle(R.string.set_battery_title)
                                .setMessage(R.string.set_battery_manual)
                                .setPositiveButton(R.string.fonts_close, null)
                                .show()
                        }
                    }
                    .setNeutralButton(R.string.fonts_close) { _, _ -> }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            }
        }
        row(getString(R.string.set_script), QuranScripts.label(this, prefs.quranScript())) {
            SettingsDialogs.script(this, prefs) { recreate() }
        }
        row(getString(R.string.adhan_sounds_title), adhanSoundLabel()) {
            startActivity(android.content.Intent(this, AdhanSoundActivity::class.java))
        }
        row(getString(R.string.set_reminder), reminderLabel()) {
            SettingsDialogs.reminder(this, prefs) { PrayerAlarm.scheduleAll(this) }
        }
        row(
            getString(R.string.set_fullscreen),
            if (prefs.fullScreenAdhan()) getString(R.string.set_fullscreen_on)
            else getString(R.string.set_fullscreen_off)
        ) {
            SettingsDialogs.fullScreen(this, prefs.fullScreenAdhan()) { on ->
                prefs.setFullScreenAdhan(on)
                recreate()
            }
        }
        // Only when he wants the adhan screen and the system is actually refusing it:
        // from Android 14 the app has to send him to the page that grants it, and that
        // page is the only way back. With his own switch off there is nothing to ask for.
        if (prefs.fullScreenAdhan() && !ScreenPolicy.canFullScreen(this)) {
            row(
                getString(R.string.set_fullscreen_missing),
                getString(R.string.required),
                getString(R.string.set_fullscreen_missing_hint)
            ) {
                try {
                    startActivity(
                        android.content.Intent(
                            android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                            android.net.Uri.parse("package:$packageName")
                        )
                    )
                } catch (t: Throwable) {
                    // some builds do not expose that page; the setting stays visible
                }
            }
        }
        addAdhkarSection()
        row(
            getString(R.string.set_language),
            if (currentLanguage() == "en") getString(R.string.language_en) else getString(R.string.language_ar)
        ) {
            SettingsDialogs.language(this, currentLanguage() == "en") { english ->
                androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                    androidx.core.os.LocaleListCompat.forLanguageTags(if (english) "en" else "ar")
                )
                recreate()
            }
        }
        row(
            getString(R.string.set_clock),
            if (prefs.hour24()) getString(R.string.clock_24) else getString(R.string.clock_12)
        ) {
            SettingsDialogs.clock(this, prefs.hour24()) { h24 ->
                prefs.setHour24(h24)
                recreate()
            }
        }
        // Night mode lives here and only here: the main screen carries no theme
        // button any more, per Adel.
        row(
            getString(R.string.theme_toggle),
            if (prefs.dark()) getString(R.string.set_theme_on)
            else getString(R.string.set_theme_off)
        ) {
            prefs.setDark(!prefs.dark())
            androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
                if (prefs.dark()) androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
                else androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO
            )
            recreate()
        }
        addFootNote()
        addCrashRow()
        addClose()
    }


    /**
     * The four daily adhkar reminders: each with its own time and its own switch,
     * on one card each. The time opens the picker; the switch only switches.
     */
    private fun addAdhkarSection() {
        val head = TextView(this)
        head.text = getString(R.string.set_adhkar_head)
        head.textSize = 13f
        head.setTextColor(getColor(R.color.nadi_text_secondary))
        val hp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        hp.topMargin = dp(10)
        rows.addView(head, hp)

        val hint = TextView(this)
        hint.text = getString(R.string.set_adhkar_hint)
        hint.textSize = 11f
        hint.alpha = 0.85f
        hint.setTextColor(getColor(R.color.nadi_text_secondary))
        val hlp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        hlp.bottomMargin = dp(8)
        rows.addView(hint, hlp)

        val pad = dp(14)
        for (item in AdhkarAlarm.ITEMS) {
            val card = LinearLayout(this)
            card.orientation = LinearLayout.HORIZONTAL
            card.gravity = android.view.Gravity.CENTER_VERTICAL
            card.setBackgroundResource(R.drawable.bg_tezhip_card)
            card.setPadding(pad, pad, pad, pad)
            val clp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            clp.bottomMargin = dp(10)
            card.layoutParams = clp

            val label = TextView(this)
            label.text = getString(item.titleRes)
            label.textSize = 15f
            label.setTextColor(getColor(R.color.tezhip_ink))
            card.addView(
                label,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )

            // the time, with a chevron: this is the part that opens the picker
            val timeBox = LinearLayout(this)
            timeBox.orientation = LinearLayout.HORIZONTAL
            timeBox.gravity = android.view.Gravity.CENTER_VERTICAL
            val shown = TextView(this)
            shown.text = AdhkarAlarm.label(this, item)
            shown.textSize = 13.5f
            shown.setTextColor(getColor(R.color.nadi_accent))
            timeBox.addView(shown)
            val chevron = androidx.appcompat.widget.AppCompatImageView(this)
            chevron.setImageResource(R.drawable.ic_chevron)
            val cp = LinearLayout.LayoutParams(dp(13), dp(13))
            cp.marginStart = dp(4)
            timeBox.addView(chevron, cp)
            timeBox.isClickable = true
            timeBox.setPadding(dp(4), dp(8), dp(4), dp(8))
            timeBox.setOnClickListener { pickAdhkarTime(item) }
            card.addView(timeBox)

            // the switch, on its own touch target so it never fights the picker
            val holder = android.widget.FrameLayout(this)
            holder.isClickable = true
            val hp2 = LinearLayout.LayoutParams(dp(52), dp(44))
            hp2.marginStart = dp(6)
            holder.layoutParams = hp2
            val sw = TasbihSwitch(this)
            sw.checked = prefs.adhkarOn(item.key)
            sw.accentColor = getColor(R.color.nadi_accent)
            sw.softColor = getColor(R.color.nadi_accent_soft)
            sw.quietColor = getColor(R.color.nadi_text_secondary)
            holder.addView(
                sw,
                android.widget.FrameLayout.LayoutParams(dp(44), dp(24), android.view.Gravity.CENTER)
            )
            holder.setOnClickListener {
                val next = !prefs.adhkarOn(item.key)
                prefs.setAdhkarOn(item.key, next)
                sw.checked = next
                AdhkarAlarm.scheduleAll(this)
            }
            card.addView(holder)

            rows.addView(card)
        }
    }

    private fun pickAdhkarTime(item: AdhkarAlarm.Item) {
        val picker = com.google.android.material.timepicker.MaterialTimePicker.Builder()
            .setTimeFormat(
                if (prefs.hour24()) android.text.format.DateFormat.is24HourFormat(this).let {
                    com.google.android.material.timepicker.TimeFormat.CLOCK_24H
                } else com.google.android.material.timepicker.TimeFormat.CLOCK_12H
            )
            .setHour(prefs.adhkarHour(item.key, item.defaultHour))
            .setMinute(prefs.adhkarMinute(item.key, item.defaultMinute))
            .setTitleText(getString(item.titleRes))
            .build()
        picker.addOnPositiveButtonClickListener {
            prefs.setAdhkarTime(item.key, picker.hour, picker.minute)
            AdhkarAlarm.scheduleAll(this)
            recreate()
        }
        picker.show(supportFragmentManager, "adhkar-" + item.key)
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

    private fun row(title: String, value: String, hint: String? = null, onClick: () -> Unit) {
        val item = LinearLayout(this)
        item.orientation = LinearLayout.HORIZONTAL
        item.gravity = android.view.Gravity.CENTER_VERTICAL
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

        // The label lives in a column of its own that takes every pixel the value
        // does not need. Without that the value, which is a wrap_content TextView,
        // measures at the width of its whole sentence first and leaves the label a
        // character wide, which is how a row turns into a column of letters.
        val column = LinearLayout(this)
        column.orientation = LinearLayout.VERTICAL
        item.addView(
            column,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        val label = TextView(this)
        label.text = title
        label.textSize = 15f
        label.setTextColor(getColor(R.color.tezhip_ink))
        column.addView(
            label,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        if (!hint.isNullOrBlank()) {
            val sub = TextView(this)
            sub.text = hint
            sub.textSize = 12.5f
            sub.setTextColor(getColor(R.color.nadi_text_secondary))
            val sp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            sp.topMargin = (3 * resources.displayMetrics.density).toInt()
            column.addView(sub, sp)
        }

        val shown = TextView(this)
        shown.text = value
        shown.textSize = 13.5f
        shown.setTextColor(getColor(R.color.nadi_accent))
        // A value never grows past its share of the row, so a longer string in a
        // future translation cannot squeeze the label out again.
        shown.maxLines = 2
        shown.ellipsize = android.text.TextUtils.TruncateAt.END
        shown.maxWidth = (resources.displayMetrics.widthPixels * 0.42f).toInt()
        val shownLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        shownLp.marginStart = (8 * resources.displayMetrics.density).toInt()
        item.addView(shown, shownLp)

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
            "${method.label(this)} • ${getString(R.string.asr_hanafi)}"
        } else {
            "${method.label(this)} • ${getString(R.string.asr_standard)}"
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
    /** What the sound row says under its title. */
    private fun adhanSoundLabel(): String {
        val id = prefs.adhanSound()
        if (id == AdhanSounds.BUNDLED) return getString(R.string.adhan_bundled_name)
        val sound = AdhanSounds.byId(this, id)
        return if (sound == null) getString(R.string.adhan_bundled_name)
        else getString(R.string.adhan_at_mosque, sound.muezzin, sound.mosque)
    }
}
