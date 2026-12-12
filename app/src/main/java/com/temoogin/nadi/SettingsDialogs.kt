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
        CityPicker.open(activity, prefs, onChanged)
    }

    fun method(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        val methods = CalcMethod.values()
        AlertDialog.Builder(activity)
            .setTitle(R.string.choose_method)
            .setItems(methods.map { it.label(activity) }.toTypedArray()) { _, which ->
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

    /** The writing style: one list, the chosen one marked. */
    fun script(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        val ids = QuranScripts.all
        val labels = ids.map { QuranScripts.label(activity, it) }.toTypedArray()
        val current = ids.indexOf(prefs.quranScript()).let { if (it < 0) 0 else it }
        AlertDialog.Builder(activity)
            .setTitle(R.string.set_script)
            .setSingleChoiceItems(labels, current) { dialog, which ->
                prefs.setQuranScript(ids[which])
                dialog.dismiss()
                onChanged()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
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
                    if (chosen) activity.getColor(R.color.nadi_accent_dark)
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
        val density = activity.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val column = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(6))
            minimumWidth = (activity.resources.displayMetrics.widthPixels * 0.82f).toInt()
            setBackgroundResource(R.drawable.bg_tezhip_dialog)
        }
        val head = TextView(activity).apply {
            text = activity.getString(titleRes)
            textSize = 15f
            setTextColor(activity.getColor(R.color.tezhip_ink))
            gravity = Gravity.CENTER
        }
        val headLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        headLp.bottomMargin = dp(12)
        column.addView(head, headLp)
        val checks = mutableListOf<TextView>()
        for (i in options.indices) {
            val card = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundResource(R.drawable.bg_tezhip_card)
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.bottomMargin = dp(8)
            card.layoutParams = lp
            val check = TextView(activity).apply {
                textSize = 16f
                setTextColor(activity.getColor(R.color.nadi_accent))
                width = dp(26)
            }
            val label = TextView(activity).apply {
                text = options[i]
                textSize = 16f
                setTextColor(activity.getColor(R.color.tezhip_ink))
            }
            card.addView(check)
            card.addView(
                label,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
            card.isClickable = true
            checks.add(check)
            column.addView(card)
        }
        for (i in checks.indices) checks[i].text = if (i == current) "\u2713" else ""

        val cancel = TextView(activity).apply {
            text = activity.getString(R.string.update_cancel)
            textSize = 14f
            setTextColor(activity.getColor(R.color.nadi_accent))
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(6))
        }
        column.addView(cancel)

        val dialog = AlertDialog.Builder(activity)
            .setView(column)
            .create()
        for (i in options.indices) {
            // the heading sits at index 0, so the options start at 1
            column.getChildAt(i + 1).setOnClickListener {
                onPick(i)
                dialog.dismiss()
            }
        }
        cancel.setOnClickListener { dialog.dismiss() }
        // The panel is the card itself, so the platform's sheet behind it goes away.
        dialog.window?.setBackgroundDrawable(
            android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT)
        )
        dialog.show()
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

    /** Whether the adhan takes the screen when the phone is locked, or only notifies. */
    fun fullScreen(activity: AppCompatActivity, on: Boolean, onPick: (Boolean) -> Unit) {
        chooser(
            activity,
            R.string.set_fullscreen,
            listOf(
                activity.getString(R.string.set_fullscreen_on),
                activity.getString(R.string.set_fullscreen_off)
            ),
            if (on) 0 else 1
        ) { which -> onPick(which == 0) }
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
