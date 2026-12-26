package com.temoogin.nadi

import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/**
 * تنبيهات الأذكار: كل تذكير في كارت، بمفتاحه ووقته، والصوت والاهتزاز مرة واحدة تحتهم.
 * كل تغيير بينزل على الجدولة في نفس اللحظة، فالتنبيه بيوصل حتى لو التطبيق مقفول.
 */
class AdhkarRemindersActivity : SimpleBase() {

    private lateinit var prefs: Prefs
    private lateinit var column: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_adhkar_reminders)
        prefs = Prefs(this)
        column = findViewById(R.id.colReminders)
        build()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun build() {
        column.removeAllViews()
        for (item in AdhkarAlarm.ITEMS) {
            column.addView(reminderCard(item))
            // الصوت والاهتزاز بين النوم والاستيقاظ، زي ترتيب الشاشة المتفق عليه.
            if (item.key == "sleep") column.addView(soundCard())
        }
        column.addView(footnote())
    }

    private fun reminderCard(item: AdhkarAlarm.Item): LinearLayout {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.HORIZONTAL
        card.gravity = Gravity.CENTER_VERTICAL
        card.setBackgroundResource(R.drawable.bg_tezhip_card)
        val pad = dp(14)
        card.setPadding(pad, pad, pad, pad)
        val clp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
        clp.bottomMargin = dp(10)
        card.layoutParams = clp

        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        val title = TextView(this)
        title.text = getString(item.titleRes)
        title.textSize = 16f
        title.setTypeface(title.typeface, android.graphics.Typeface.BOLD)
        title.setTextColor(getColor(R.color.tezhip_ink))
        texts.addView(title)

        val sub = TextView(this)
        sub.textSize = 13f
        sub.setTextColor(getColor(R.color.nadi_text_secondary))
        sub.setTypeface(sub.typeface, android.graphics.Typeface.BOLD)
        val lead = when (item.key) {
            "morning" -> R.string.adhkar_reminder_after_fajr
            "evening" -> R.string.adhkar_reminder_after_asr
            "sleep" -> R.string.adhkar_reminder_before_sleep
            "waking" -> R.string.adhkar_reminder_after_waking
            else -> R.string.adhkar_reminder_after_prayer
        }
        // «بعد كل صلاة» already says what it follows, so the label stands on its own.
        sub.text = if (item.tied == "every") AdhkarAlarm.label(this, item)
        else getString(lead) + " · " + AdhkarAlarm.label(this, item)
        texts.addView(sub)
        card.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val holder = android.widget.FrameLayout(this)
        holder.isClickable = true
        val hp = LinearLayout.LayoutParams(dp(52), dp(44))
        hp.marginStart = dp(6)
        holder.layoutParams = hp
        val sw = TasbihSwitch(this)
        sw.checked = prefs.adhkarOn(item.key)
        sw.accentColor = Accent.color(this)
        sw.softColor = Accent.color(this, R.attr.nadiAccentSoft)
        sw.quietColor = getColor(R.color.nadi_text_secondary)
        holder.addView(
            sw,
            android.widget.FrameLayout.LayoutParams(dp(44), dp(24), Gravity.CENTER)
        )
        holder.setOnClickListener {
            val next = !prefs.adhkarOn(item.key)
            prefs.setAdhkarOn(item.key, next)
            sw.checked = next
            AdhkarAlarm.scheduleAll(this)
        }
        card.addView(holder)

        // الوقت نفسه: الضغط على الكارت يفتح منتقي الوقت
        card.isClickable = true
        card.setOnClickListener { pickTime(item, sub) }
        return card
    }

    private fun pickTime(item: AdhkarAlarm.Item, sub: TextView) {
        if (item.tied != null) {
            val options = if (item.tied == "every") intArrayOf(0, 5, 10, 15, 20) else intArrayOf(15, 30, 45, 60)
            val current = options.indexOf(prefs.adhkarOffset(item.key, if (item.tied == "every") 10 else 30))
                .let { if (it < 0) 1 else it }
            SettingsDialogs.choose(
                this,
                R.string.adhkar_offset_title,
                options.map { getString(R.string.adhkar_offset_minutes, TimeFormat.arabic(it)) },
                current
            ) { picked ->
                prefs.setAdhkarOffset(item.key, options[picked])
                AdhkarAlarm.scheduleAll(this)
                PrayerAlarm.scheduleAll(this)
                build()
            }
            return
        }
        val picker = com.google.android.material.timepicker.MaterialTimePicker.Builder()
            .setTimeFormat(
                if (prefs.hour24()) com.google.android.material.timepicker.TimeFormat.CLOCK_24H
                else com.google.android.material.timepicker.TimeFormat.CLOCK_12H
            )
            .setHour(prefs.adhkarHour(item.key, item.defaultHour))
            .setMinute(prefs.adhkarMinute(item.key, item.defaultMinute))
            .setTitleText(getString(item.titleRes))
            .build()
        picker.addOnPositiveButtonClickListener {
            prefs.setAdhkarTime(item.key, picker.hour, picker.minute)
            AdhkarAlarm.scheduleAll(this)
            build()
        }
        picker.show(supportFragmentManager, "adhkar-" + item.key)
    }

    private fun soundCard(): LinearLayout {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setBackgroundResource(R.drawable.bg_tezhip_card)
        val pad = dp(14)
        card.setPadding(pad, pad, pad, pad)
        val clp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
        clp.bottomMargin = dp(10)
        card.layoutParams = clp

        fun line(text: String): TextView {
            val tv = TextView(this)
            tv.text = text
            tv.textSize = 15f
            tv.setTypeface(tv.typeface, android.graphics.Typeface.BOLD)
            tv.setTextColor(getColor(R.color.tezhip_ink))
            tv.setPadding(0, dp(6), 0, dp(6))
            card.addView(tv)
            return tv
        }

        val soundLine = line("")
        val vibrateLine = line("")

        fun paint() {
            soundLine.text = getString(
                R.string.adhkar_sound_line,
                getString(
                    if (prefs.adhkarSound() == Prefs.SOUND_SILENT) R.string.sound_silent
                    else R.string.adhkar_sound_quiet
                )
            )
            vibrateLine.text = getString(
                R.string.adhkar_vibrate_line,
                getString(if (prefs.adhkarVibrate()) R.string.prayer_settings_on else R.string.prayer_settings_off)
            )
        }

        soundLine.setOnClickListener {
            val options = arrayOf(
                getString(R.string.adhkar_sound_quiet),
                getString(R.string.sound_silent)
            )
            val current = if (prefs.adhkarSound() == Prefs.SOUND_SILENT) 1 else 0
            SettingsDialogs.choose(this, R.string.adhkar_sound_title, options.toList(), current) { picked ->
                prefs.setAdhkarSound(if (picked == 1) Prefs.SOUND_SILENT else AdhkarAlarm.SOUND_QUIET)
                paint()
                AdhkarAlarm.scheduleAll(this)
            }
        }
        vibrateLine.setOnClickListener {
            prefs.setAdhkarVibrate(!prefs.adhkarVibrate())
            paint()
            AdhkarAlarm.scheduleAll(this)
        }
        paint()
        return card
    }

    private fun footnote(): TextView {
        val tv = TextView(this)
        tv.text = getString(R.string.adhkar_reminder_footnote)
        tv.textSize = 12.5f
        tv.setTypeface(tv.typeface, android.graphics.Typeface.BOLD)
        tv.gravity = Gravity.CENTER
        tv.setTextColor(getColor(R.color.nadi_text_secondary))
        tv.setPadding(0, dp(6), 0, dp(6))
        return tv
    }
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
