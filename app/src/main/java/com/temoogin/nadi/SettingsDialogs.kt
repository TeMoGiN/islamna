package com.temoogin.nadi

import android.app.AlertDialog
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

/**
 * The settings choices, in one place so the settings screen and the home screen
 * offer the same dialogs and cannot drift apart.
 */
object SettingsDialogs {

    /**
     * إعدادات صلاة واحدة، من صفها في شاشة الصلاة: أذانها وحده، صوته، والتنبيه قبلها.
     * كل سطر يفتح اختياره هو، والحفظ فوري، فالصف والرئيسية بيتغيّروا وهم مفتوحين.
     */
    fun prayer(
        activity: AppCompatActivity,
        prefs: Prefs,
        key: String,
        title: String,
        onChanged: () -> Unit
    ) {
        val density = activity.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val column = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(6), dp(18), dp(6))
        }
        val sounds = arrayOf(Prefs.SOUND_ADHAN, Prefs.SOUND_NOTIFY, Prefs.SOUND_SILENT)
        val soundLabels = arrayOf(
            activity.getString(R.string.sound_adhan),
            activity.getString(R.string.sound_notify),
            activity.getString(R.string.sound_silent)
        )
        val leads = intArrayOf(0, 5, 10, 15, 20)
        var adhanLine: TextView? = null
        var soundLine: TextView? = null
        var remindLine: TextView? = null

        fun paint() {
            adhanLine?.text = activity.getString(
                R.string.prayer_settings_adhan,
                activity.getString(
                    if (prefs.alarmOn(key)) R.string.prayer_settings_on else R.string.prayer_settings_off
                )
            )
            val s = sounds.indexOf(prefs.soundFor(key)).let { if (it < 0) 1 else it }
            soundLine?.text = activity.getString(R.string.prayer_settings_sound, soundLabels[s])
            remindLine?.text = activity.getString(
                R.string.prayer_settings_remind,
                activity.getString(R.string.prayer_settings_minutes, TimeFormat.arabic(prefs.remindFor(key)))
            )
        }

        fun line(action: () -> Unit): TextView {
            val tv = TextView(activity)
            tv.textSize = 15f
            tv.setTypeface(tv.typeface, android.graphics.Typeface.BOLD)
            tv.setTextColor(activity.getColor(R.color.tezhip_ink))
            tv.setPadding(dp(14), dp(13), dp(14), dp(13))
            tv.setBackgroundResource(R.drawable.bg_section_tile)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.bottomMargin = dp(8)
            tv.layoutParams = lp
            tv.setOnClickListener { action() }
            column.addView(tv)
            return tv
        }

        adhanLine = line {
            prefs.setAlarmOn(key, !prefs.alarmOn(key))
            paint()
            onChanged()
        }
        soundLine = line {
            val current = sounds.indexOf(prefs.soundFor(key)).let { if (it < 0) 1 else it }
            chooser(activity, R.string.prayer_settings_sound_title, soundLabels.toList(), current) { picked ->
                prefs.setSoundFor(key, sounds[picked])
                paint()
                onChanged()
            }
        }
        remindLine = line {
            val current = leads.indexOf(prefs.remindFor(key)).let { if (it < 0) 2 else it }
            chooser(
                activity,
                R.string.prayer_settings_remind_title,
                leads.map { activity.getString(R.string.prayer_settings_minutes, TimeFormat.arabic(it)) },
                current
            ) { picked ->
                prefs.setRemindFor(key, leads[picked])
                paint()
                onChanged()
            }
        }
        paint()
        NadiDialog.custom(
            activity,
            title,
            column,
            null,
            activity.getString(R.string.prayer_settings_close)
        )
    }

    /** A short list of choices drawn the app's way; the reminders screen uses it too. */
    fun choose(
        activity: AppCompatActivity,
        titleRes: Int,
        options: List<String>,
        current: Int,
        onPick: (Int) -> Unit
    ) = chooser(activity, titleRes, options, current, onPick)

    fun country(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        CityPicker.open(activity, prefs, onChanged)
    }

    /** شرح الألوان أول ما التلوين يتفتح، علشان ما حدش يتوه في صفحة ملوّنة. */
    fun tajweedLegend(activity: AppCompatActivity, onDone: () -> Unit) {
        NadiDialog.message(
            activity,
            activity.getString(R.string.tajweed_legend_title),
            activity.getString(R.string.tajweed_legend_body),
            activity.getString(R.string.on)
        ) { onDone() }
    }

    /** حفص أو ورش: بيغيّر اللي فتحه «المصحف». */
    fun riwayah(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        val keys = listOf("hafs", "warsh")
        val labels = listOf(
            activity.getString(R.string.riwayah_hafs),
            activity.getString(R.string.riwayah_warsh)
        )
        NadiDialog.choice(
            activity,
            activity.getString(R.string.set_riwayah),
            labels,
            keys.indexOf(prefs.riwayah())
        ) { which ->
            prefs.setRiwayah(keys[which])
            onChanged()
        }
    }

    fun method(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        val methods = CalcMethod.values()
        val labels = methods.map { it.label(activity) }
        NadiDialog.choice(
            activity,
            activity.getString(R.string.choose_method),
            labels,
            methods.indexOf(prefs.method())
        ) { which ->
            prefs.setMethod(methods[which])
            onChanged()
        }
    }

    /** Per-prayer minute offsets, for a mosque that runs a little off the calculation. */
    fun adjust(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        val density = activity.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val prayers = listOf(
            "fajr" to activity.getString(R.string.fajr),
            "dhuhr" to activity.getString(R.string.dhuhr),
            "asr" to activity.getString(R.string.asr),
            "maghrib" to activity.getString(R.string.maghrib),
            "isha" to activity.getString(R.string.isha)
        )
        val column = LinearLayout(activity)
        column.orientation = LinearLayout.VERTICAL
        column.setPadding(0, 0, 0, 0)
        for ((key, label) in prayers) {
            val row = LinearLayout(activity)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(6), 0, dp(6))
            val name = TextView(activity)
            name.text = label
            name.textSize = 16f
            row.addView(name, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            val value = TextView(activity)
            fun show() {
                val v = prefs.adjust(key)
                value.text = (if (v > 0) "+" else "") + TimeFormat.arabic(v) + " " +
                    activity.getString(R.string.minutes_short)
            }
            show()
            value.textSize = 15f
            value.gravity = Gravity.CENTER
            value.setTextColor(Accent.color(activity, R.attr.nadiAccentDeep))
            row.addView(value, LinearLayout.LayoutParams(dp(64), LinearLayout.LayoutParams.WRAP_CONTENT))
            val minus = MaterialButton(activity, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
            minus.text = "−"
            minus.textSize = 16f
            minus.isAllCaps = false
            minus.strokeColor = android.content.res.ColorStateList.valueOf(Accent.color(activity))
            minus.setTextColor(Accent.color(activity))
            minus.setOnClickListener {
                prefs.setAdjust(key, (prefs.adjust(key) - 1).coerceIn(-30, 30))
                show()
            }
            row.addView(minus, LinearLayout.LayoutParams(dp(56), LinearLayout.LayoutParams.WRAP_CONTENT))
            val plus = MaterialButton(activity, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
            plus.text = "+"
            plus.textSize = 16f
            plus.isAllCaps = false
            plus.strokeColor = android.content.res.ColorStateList.valueOf(Accent.color(activity))
            plus.setTextColor(Accent.color(activity))
            plus.setOnClickListener {
                prefs.setAdjust(key, (prefs.adjust(key) + 1).coerceIn(-30, 30))
                show()
            }
            val params = LinearLayout.LayoutParams(dp(56), LinearLayout.LayoutParams.WRAP_CONTENT)
            params.marginStart = dp(6)
            row.addView(plus, params)
            name.setTextColor(activity.getColor(R.color.tezhip_ink))
            column.addView(NadiDialog.tile(activity, row))
        }
        NadiDialog.custom(
            activity,
            activity.getString(R.string.choose_adjust),
            column,
            activity.getString(R.string.done)
        ) { onChanged() }
    }

    /**
     * The sound choice, with a preview. He picks a sound and hears it before
     * committing, one sound at a time, and it stops when the dialog goes away or
     * when another is picked. The preview asks for audio focus and stops if it
     * loses it, so a real adhan always wins.
     */
    fun sound(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        val kinds = arrayOf(Prefs.SOUND_ADHAN, Prefs.SOUND_NOTIFY, Prefs.SOUND_SILENT)
        val labels = arrayOf(
            activity.getString(R.string.sound_adhan),
            activity.getString(R.string.sound_notify),
            activity.getString(R.string.sound_silent)
        )
        var selected = kinds.indexOf(prefs.sound()).let { if (it < 0) 1 else it }
        var playing = -1
        val preview = SoundPreview(activity) { playing = -1; }
        val density = activity.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val column = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
        }
        val buttons = arrayOfNulls<android.widget.ImageButton>(kinds.size)
        val labels2 = arrayOfNulls<TextView>(kinds.size)
        val checks = arrayOfNulls<TextView>(kinds.size)

        fun refresh() {
            for (i in kinds.indices) {
                checks[i]?.text = if (i == selected) "\u2713" else ""
                val shown = kinds[i] != Prefs.SOUND_SILENT
                buttons[i]?.visibility = if (shown) android.view.View.VISIBLE else android.view.View.INVISIBLE
                buttons[i]?.setImageResource(if (i == playing) R.drawable.ic_stop else R.drawable.ic_play)
                buttons[i]?.contentDescription = activity.getString(
                    if (i == playing) R.string.preview_stop else R.string.preview_play
                )
                val chosen = i == selected
                (labels2[i])?.setTextColor(
                    if (chosen) Accent.color(activity) else activity.getColor(R.color.tezhip_ink)
                )
                labels2[i]?.setTypeface(
                    labels2[i]?.typeface,
                    if (chosen) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL
                )
            }
        }

        for (i in kinds.indices) {
            val row = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
            val check = TextView(activity).apply {
                textSize = 16f
                setTextColor(Accent.color(activity))
                width = dp(24)
            }
            val label = TextView(activity).apply {
                text = labels[i]
                textSize = 16f
                setTextColor(activity.getColor(R.color.tezhip_ink))
            }
            val play = android.widget.ImageButton(activity).apply {
                setBackgroundResource(android.R.color.transparent)
                setImageResource(R.drawable.ic_play)
            }
            row.addView(check)
            row.addView(label, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(play, LinearLayout.LayoutParams(dp(40), dp(40)))
            row.setPadding(0, dp(10), 0, dp(10))
            row.isClickable = true
            row.setOnClickListener {
                selected = i
                prefs.setSound(kinds[i])
                PrayerAlarm.ensureChannels(activity)
                preview.stop()
                playing = -1
                refresh()
            }
            play.setOnClickListener {
                if (playing == i) {
                    preview.stop()
                    playing = -1
                } else {
                    playing = i
                    preview.play(kinds[i])
                }
                refresh()
            }
            checks[i] = check
            buttons[i] = play
            labels2[i] = label
            row.setPadding(0, dp(4), 0, dp(4))
            column.addView(NadiDialog.tile(activity, row))
        }
        refresh()

        val dialog = NadiDialog.custom(
            activity,
            activity.getString(R.string.choose_sound),
            column,
            activity.getString(R.string.done),
            activity.getString(R.string.cancel)
        ) { onChanged() }
        dialog.setOnDismissListener {
            preview.stop()
            playing = -1
        }
    }

    /** The writing style: one list, the chosen one marked. */
    fun script(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        val ids = QuranScripts.all
        val labels = ids.map { QuranScripts.label(activity, it) }.toTypedArray()
        val current = ids.indexOf(prefs.quranScript()).let { if (it < 0) 0 else it }
        NadiDialog.choice(
            activity,
            activity.getString(R.string.set_script),
            labels.toList(),
            current
        ) { which ->
            prefs.setQuranScript(ids[which])
            onChanged()
        }
    }

    fun reminder(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        val minutes = intArrayOf(0, 5, 10, 15, 20)
        val rows = intArrayOf(R.id.rowRem0, R.id.rowRem1, R.id.rowRem2, R.id.rowRem3, R.id.rowRem4)
        val dialog = android.app.Dialog(activity)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_reminder)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        fun paint() {
            val now = prefs.reminderMinutes()
            for ((i, id) in rows.withIndex()) {
                val row = dialog.findViewById<android.widget.TextView>(id)
                val chosen = minutes[i] == now
                row.alpha = if (chosen) 1f else 0.62f
                row.setTextColor(
                    if (chosen) Accent.color(activity, R.attr.nadiAccentDeep)
                    else activity.getColor(R.color.tezhip_ink)
                )
            }
        }
        for ((i, id) in rows.withIndex()) {
            dialog.findViewById<android.view.View>(id).setOnClickListener {
                prefs.setReminderMinutes(minutes[i])
                paint()
                onChanged()
                dialog.dismiss()
            }
        }
        // Any number of minutes, the same way the wird takes any number of pages.
        val field = dialog.findViewById<android.widget.EditText>(R.id.etReminderMinutes)
        val applyField = {
            val typed = field.text.toString().trim().toIntOrNull()
            if (typed == null || typed < 1 || typed > 120) {
                android.widget.Toast.makeText(
                    activity, activity.getString(R.string.reminder_field_bad),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            } else {
                prefs.setReminderMinutes(typed)
                paint()
                onChanged()
                dialog.dismiss()
            }
        }
        dialog.findViewById<android.view.View>(R.id.btnReminderSave).setOnClickListener { applyField() }
        field.setOnEditorActionListener { _, _, _ -> applyField(); true }
        paint()
        dialog.show()
    }

    /**
     * One choice out of a short list, drawn the way the settings screen draws
     * itself: a card per option with a tick on the current one, not a stock list.
     * Nothing is written until an option is tapped; dismissing leaves it alone.
     */
    private fun chooser(
        activity: AppCompatActivity,
        titleRes: Int,
        options: List<String>,
        current: Int,
        onPick: (Int) -> Unit
    ) {
        NadiDialog.choice(activity, activity.getString(titleRes), options, current) { which ->
            onPick(which)
        }
    }

    /** عربي or English, applied on the choice and not before. */
    fun language(activity: AppCompatActivity, english: Boolean, onPick: (Boolean) -> Unit) {
        chooser(
            activity,
            R.string.choose_language,
            listOf(
                activity.getString(R.string.language_ar),
                activity.getString(R.string.language_en)
            ),
            if (english) 1 else 0
        ) { which -> onPick(which == 1) }
    }

    /** ١٢ ساعة or ٢٤ ساعة, applied on the choice. */
    fun clock(activity: AppCompatActivity, hour24: Boolean, onPick: (Boolean) -> Unit) {
        chooser(
            activity,
            R.string.choose_clock,
            listOf(
                activity.getString(R.string.clock_12),
                activity.getString(R.string.clock_24)
            ),
            if (hour24) 1 else 0
        ) { which -> onPick(which == 1) }
    }


    fun asr(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        val options = arrayOf(activity.getString(R.string.asr_standard), activity.getString(R.string.asr_hanafi))
        NadiDialog.choice(
            activity,
            activity.getString(R.string.choose_asr),
            options.toList(),
            if (prefs.hanafi()) 1 else 0
        ) { which ->
            prefs.setHanafi(which == 1)
            onChanged()
        }
    }
}
