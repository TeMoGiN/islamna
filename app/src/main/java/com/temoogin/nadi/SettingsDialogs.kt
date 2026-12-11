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

    fun country(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        val countries = Cities.countries()
        AlertDialog.Builder(activity)
            .setTitle(R.string.choose_country)
            .setItems(countries.toTypedArray()) { _, which -> city(activity, prefs, countries[which], onChanged) }
            .show()
    }

    fun city(activity: AppCompatActivity, prefs: Prefs, country: String, onChanged: () -> Unit) {
        val list = Cities.inCountry(country)
        val names = list.map { it.name }.toTypedArray()
        AlertDialog.Builder(activity)
            .setTitle(R.string.choose_city)
            .setItems(names) { _, which ->
                prefs.setCity(list[which])
                onChanged()
            }
            .show()
    }

    fun method(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        val methods = CalcMethod.values()
        AlertDialog.Builder(activity)
            .setTitle(R.string.choose_method)
            .setItems(methods.map { it.label }.toTypedArray()) { _, which ->
                prefs.setMethod(methods[which])
                onChanged()
            }
            .show()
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
        column.setPadding(dp(18), dp(8), dp(18), dp(4))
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
            value.setTextColor(activity.getColor(R.color.nadi_accent_dark))
            row.addView(value, LinearLayout.LayoutParams(dp(64), LinearLayout.LayoutParams.WRAP_CONTENT))
            val minus = MaterialButton(activity, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
            minus.text = "−"
            minus.textSize = 16f
            minus.isAllCaps = false
            minus.setOnClickListener {
                prefs.setAdjust(key, (prefs.adjust(key) - 1).coerceIn(-30, 30))
                show()
            }
            row.addView(minus, LinearLayout.LayoutParams(dp(56), LinearLayout.LayoutParams.WRAP_CONTENT))
            val plus = MaterialButton(activity, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
            plus.text = "+"
            plus.textSize = 16f
            plus.isAllCaps = false
            plus.setOnClickListener {
                prefs.setAdjust(key, (prefs.adjust(key) + 1).coerceIn(-30, 30))
                show()
            }
            val params = LinearLayout.LayoutParams(dp(56), LinearLayout.LayoutParams.WRAP_CONTENT)
            params.marginStart = dp(6)
            row.addView(plus, params)
            column.addView(row)
        }
        AlertDialog.Builder(activity)
            .setTitle(R.string.choose_adjust)
            .setView(column)
            .setPositiveButton(R.string.done) { _, _ -> onChanged() }
            .show()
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
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val buttons = arrayOfNulls<android.widget.ImageButton>(kinds.size)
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
            }
        }

        for (i in kinds.indices) {
            val row = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
            val check = TextView(activity).apply {
                textSize = 16f
                setTextColor(activity.getColor(R.color.nadi_accent))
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
            column.addView(row)
        }
        refresh()

        val dialog = AlertDialog.Builder(activity)
            .setTitle(R.string.choose_sound)
            .setView(column)
            .setPositiveButton(R.string.done) { _, _ -> onChanged() }
            .setNegativeButton(R.string.cancel, null)
            .create()
        dialog.setOnDismissListener {
            preview.stop()
            playing = -1
        }
        dialog.show()
    }

    fun reminder(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        val minutes = intArrayOf(0, 5, 10, 15, 20)
        val options = arrayOf(
            activity.getString(R.string.reminder_off),
            activity.getString(R.string.reminder_5),
            activity.getString(R.string.reminder_10),
            activity.getString(R.string.reminder_15),
            activity.getString(R.string.reminder_20)
        )
        val current = minutes.indexOf(prefs.reminderMinutes()).let { if (it < 0) 2 else it }
        AlertDialog.Builder(activity)
            .setTitle(R.string.choose_reminder)
            .setSingleChoiceItems(options, current) { dialog, which ->
                prefs.setReminderMinutes(minutes[which])
                dialog.dismiss()
                onChanged()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    fun asr(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        val options = arrayOf(activity.getString(R.string.asr_standard), activity.getString(R.string.asr_hanafi))
        AlertDialog.Builder(activity)
            .setTitle(R.string.choose_asr)
            .setItems(options) { _, which ->
                prefs.setHanafi(which == 1)
                onChanged()
            }
            .show()
    }
}
