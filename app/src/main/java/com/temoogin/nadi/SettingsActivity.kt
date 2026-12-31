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

    /** The bookmark the rows were built with, so a new one shows on the next resume. */
    private var builtMark: Pair<Int, Int>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_settings)
        prefs = Prefs(this)
        rows = findViewById(R.id.colSettings)
        build()
        // the times may have changed since the last open; book them again
        AdhkarAlarm.scheduleAll(this)
    }

    /** A verse marked while this screen was behind another one has to appear as
     *  «متابعة القراءة» the moment he comes back, not only after a cold open. */
    override fun onResume() {
        super.onResume()
        Accent.check(this)
        if (prefs.bookmark() != builtMark) build()
    }

    private fun build() {
        rows.removeAllViews()
        builtMark = prefs.bookmark()
        val city = prefs.city()

        groupHead(R.string.set_group_notify)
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

        // The alarm is booked as the phone's own alarm clock, which needs no
        // permission; this row is here because an OEM build can still refuse that
        // call, and then the exact-alarm permission is what the fallback needs. One
        // line, so he can see what the phone is actually allowing.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(android.app.AlarmManager::class.java)
            if (alarmManager != null && !alarmManager.canScheduleExactAlarms()) {
                row(
                    getString(R.string.set_exact_alarms_off),
                    getString(R.string.allow),
                    getString(R.string.set_exact_alarms_off_hint)
                ) {
                    try {
                        startActivity(
                            android.content.Intent(
                                android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                android.net.Uri.parse("package:$packageName")
                            )
                        )
                    } catch (t: Throwable) {
                        // some builds hide that page; the alarm clock path still works
                    }
                }
            }
        }

        groupHead(R.string.set_group_reading)
        row(
            getString(R.string.set_riwayah),
            if (prefs.riwayah() == "warsh") getString(R.string.riwayah_warsh)
            else getString(R.string.riwayah_hafs)
        ) {
            SettingsDialogs.riwayah(this, prefs) { recreate() }
        }
        // تلوين التجويد: مفتاح واحد، وقاعدته إن اللي مش متأكدين منه مايتلوّنش.
        row(
            getString(R.string.set_tajweed),
            if (prefs.tajweed()) getString(R.string.on) else getString(R.string.off),
            getString(R.string.set_tajweed_hint)
        ) {
            val on = !prefs.tajweed()
            prefs.setTajweed(on)
            if (on) SettingsDialogs.tajweedLegend(this) { recreate() } else recreate()
        }
        row(getString(R.string.set_city), city.name) {
            SettingsDialogs.country(this, prefs) {
                PrayerAlarm.scheduleAll(this)
                PrayerWidgetProvider.refresh(this)
                recreate()
            }
        }
        row(getString(R.string.set_method), prefs.method().label(this)) {
            SettingsDialogs.method(this, prefs) {
                PrayerAlarm.scheduleAll(this)
                PrayerWidgetProvider.refresh(this)
                recreate()
            }
        }
        row(
            getString(R.string.set_asr),
            if (prefs.hanafi()) getString(R.string.asr_hanafi) else getString(R.string.asr_standard)
        ) {
            SettingsDialogs.asr(this, prefs) {
                PrayerAlarm.scheduleAll(this)
                PrayerWidgetProvider.refresh(this)
                recreate()
            }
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
                NadiDialog.message(
                    this,
                    getString(R.string.set_battery_title),
                    getString(R.string.set_battery_body),
                    getString(R.string.set_battery_open)
                ) {
                    if (!PowerHelp.ask(this)) {
                        NadiDialog.message(
                            this,
                            getString(R.string.set_battery_title),
                            getString(R.string.set_battery_manual),
                            getString(R.string.fonts_close)
                        )
                    }
                }
            }
        }
        row(getString(R.string.set_script), QuranScripts.label(this, prefs.quranScript())) {
            SettingsDialogs.script(this, prefs) { recreate() }
        }
        groupHead(R.string.set_group_adhan)
        row(getString(R.string.adhan_sounds_title), adhanSoundLabel()) {
            startActivity(android.content.Intent(this, AdhanSoundActivity::class.java))
        }
        row(getString(R.string.set_reminder), reminderLabel()) {
            SettingsDialogs.reminder(this, prefs) { PrayerAlarm.scheduleAll(this) }
        }
        // The adhan screen is gone: the adhan comes as a card that stays in the
        // notification shade, so there is no takeover left to switch on or off.
        addAdhkarSection()
        groupHead(R.string.set_group_language)
        row(
            getString(R.string.set_language),
            if (currentLanguage() == "en") getString(R.string.language_en) else getString(R.string.language_ar)
        ) {
            SettingsDialogs.language(this, currentLanguage() == "en") { english ->
                val tag = if (english) "en" else "ar"
                // Kept in prefs as well: a notification is built outside any activity
                // and cannot read AppCompat's locale, so it reads this instead.
                prefs.setLanguage(tag)
                androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                    androidx.core.os.LocaleListCompat.forLanguageTags(tag)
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
        groupHead(R.string.set_group_look)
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
            // the card wears the same theme, so it has to be redrawn now
            PrayerWidgetProvider.refresh(this)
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
        head.textSize = 13.5f
        head.setTextColor(getColor(R.color.tezhip_gold_deep))
        head.setTypeface(head.typeface, android.graphics.Typeface.BOLD)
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

        // The four reminders moved to their own screen: one card here opens it,
        // where each reminder has its switch, its time, and the sound settings.
        val card = LinearLayout(this)
        card.orientation = LinearLayout.HORIZONTAL
        card.gravity = android.view.Gravity.CENTER_VERTICAL
        card.setBackgroundResource(R.drawable.bg_tezhip_card)
        val pad = dp(14)
        card.setPadding(pad, pad, pad, pad)
        val clp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        clp.bottomMargin = dp(10)
        card.layoutParams = clp

        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        val label = TextView(this)
        label.text = getString(R.string.settings_adhkar_reminders)
        label.textSize = 17f
        label.setTextColor(getColor(R.color.tezhip_ink))
        texts.addView(label)
        val sub = TextView(this)
        sub.text = getString(R.string.settings_adhkar_reminders_sub)
        sub.textSize = 12.5f
        sub.setTextColor(getColor(R.color.nadi_text_secondary))
        texts.addView(sub)
        card.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val chevron = androidx.appcompat.widget.AppCompatImageView(this)
        chevron.setImageResource(R.drawable.ic_chevron)
        card.addView(chevron, LinearLayout.LayoutParams(dp(14), dp(14)))
        card.isClickable = true
        card.setOnClickListener {
            startActivity(android.content.Intent(this, AdhkarRemindersActivity::class.java))
        }
        rows.addView(card)

        // تخصيص الرئيسية: إظهار/إخفاء كروت الرئيسية وترتيبها.
        val homeCard = LinearLayout(this)
        homeCard.orientation = LinearLayout.HORIZONTAL
        homeCard.gravity = android.view.Gravity.CENTER_VERTICAL
        homeCard.setBackgroundResource(R.drawable.bg_tezhip_card)
        homeCard.setPadding(pad, pad, pad, pad)
        val hclp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        hclp.bottomMargin = dp(10)
        homeCard.layoutParams = hclp
        val homeTexts = LinearLayout(this)
        homeTexts.orientation = LinearLayout.VERTICAL
        val homeLabel = TextView(this)
        homeLabel.text = getString(R.string.settings_home_customise)
        homeLabel.textSize = 15f
        homeLabel.setTextColor(getColor(R.color.tezhip_ink))
        homeTexts.addView(homeLabel)
        val homeSub = TextView(this)
        homeSub.text = getString(R.string.settings_home_customise_sub)
        homeSub.textSize = 12.5f
        homeSub.setTextColor(getColor(R.color.nadi_text_secondary))
        homeTexts.addView(homeSub)
        homeCard.addView(homeTexts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val homeChevron = androidx.appcompat.widget.AppCompatImageView(this)
        homeChevron.setImageResource(R.drawable.ic_chevron)
        homeCard.addView(homeChevron, LinearLayout.LayoutParams(dp(14), dp(14)))
        homeCard.isClickable = true
        homeCard.setOnClickListener {
            startActivity(android.content.Intent(this, HomeCustomiseActivity::class.java))
        }
        rows.addView(homeCard)

        entries()
    }


    /**
     * المدخلات: what the drawer used to open. The drawer now carries الإعدادات only, so
     * every door that lived there is a row here instead — one door each, none lost.
     */
    private fun entries() {
        row(getString(R.string.sources_title), "", null) {
            startActivity(android.content.Intent(this, SourcesActivity::class.java))
        }
        row(getString(R.string.fonts_title), "", null) {
            startActivity(android.content.Intent(this, FontsActivity::class.java))
        }
        val mark = prefs.bookmark()
        if (mark != null) {
            val name = Quran.index(this).firstOrNull { it.number == mark.first }?.name ?: ""
            row(
                getString(R.string.resume_title),
                getString(R.string.resume_line, name, TimeFormat.arabic(mark.second)),
                null
            ) {
                startActivity(
                    android.content.Intent(this, MushafActivity::class.java)
                        .putExtra(MushafActivity.EXTRA_PAGE, Mushaf.pageOf(this, mark.first, mark.second))
                )
            }
        }
        row(
            getString(R.string.simple_mode),
            getString(if (prefs.simpleMode()) R.string.on else R.string.off),
            getString(R.string.simple_mode_sub)
        ) {
            prefs.setSimpleMode(!prefs.simpleMode())
            recreate()
        }
        row(getString(R.string.accent_title), accentName(), null) { pickAccent() }
    }

    private fun accentName(): String = when (prefs.accent()) {
        1 -> getString(R.string.accent_teal)
        2 -> getString(R.string.accent_gold)
        else -> getString(R.string.accent_green)
    }

    /** سمة التطبيق: three accents, the same three the sections screen offered. */
    private fun pickAccent() {
        val names = arrayOf(
            getString(R.string.accent_green),
            getString(R.string.accent_teal),
            getString(R.string.accent_gold)
        )
        android.app.AlertDialog.Builder(this)
            .setTitle(R.string.accent_title)
            .setSingleChoiceItems(names, prefs.accent()) { dialog, which ->
                prefs.setAccent(which)
                dialog.dismiss()
                recreate()
            }
            .show()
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

    /** A group heading, the way the approved screen sets it. */
    private fun groupHead(res: Int) {
        val head = TextView(this)
        head.setText(res)
        head.textSize = 13.5f
        head.setTextColor(getColor(R.color.tezhip_gold_deep))
        head.setTypeface(head.typeface, android.graphics.Typeface.BOLD)
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = dp(16)
        lp.bottomMargin = dp(6)
        rows.addView(head, lp)
    }

    private fun row(title: String, value: String, hint: String? = null, onClick: () -> Unit) {
        // The approved screen puts a run of rows in one card with a hairline between
        // them, and starts a new card after a heading. So a row joins the card at the
        // bottom of the column when that card is still the last thing there, and
        // otherwise opens a card of its own.
        val last = if (rows.childCount > 0) rows.getChildAt(rows.childCount - 1) else null
        val box = if (last != null && last.tag == "rowbox") last as LinearLayout else
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_section_tile)
                tag = "rowbox"
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) }
                rows.addView(this)
            }
        if (box.childCount > 0) {
            val rule = android.view.View(this)
            rule.setBackgroundColor(getColor(R.color.tezhip_gold_light))
            box.addView(rule, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1))
        }

        val item = LinearLayout(this)
        item.orientation = LinearLayout.HORIZONTAL
        item.gravity = android.view.Gravity.CENTER_VERTICAL
        val pad = (14 * resources.displayMetrics.density).toInt()
        item.setPadding(pad, pad, pad, pad)
        item.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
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
        label.textSize = 17f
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
        shown.setTextColor(Accent.color(this))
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

        box.addView(item)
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
        close.setTextColor(Accent.color(this))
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
    /** What the sound row says under its title. */
    private fun adhanSoundLabel(): String {
        val id = prefs.adhanSound()
        if (id == AdhanSounds.BUNDLED) return getString(R.string.adhan_bundled_name)
        val sound = AdhanSounds.byId(this, id)
        return if (sound == null) getString(R.string.adhan_bundled_name)
        else getString(R.string.adhan_at_mosque, sound.muezzin, sound.mosque)
    }
}
