package com.temoogin.nadi

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

/**
 * أذكاري: a list he writes himself, each dhikr with the number of times he says it. It
 * reads in the same screen as the book's adhkar, with the same counter, so nothing new has
 * to be learned to use it.
 */
class CustomAdhkarActivity : SimpleBase() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_custom_adhkar)
        BottomNav.attach(this, BottomNav.ADHKAR)

        findViewById<TextView>(R.id.btnAddDhikr).setOnClickListener { edit(null) }
        findViewById<TextView>(R.id.btnReadCustom).setOnClickListener {
            startActivity(
                Intent(this, AdhkarActivity::class.java)
                    .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_CUSTOM)
            )
        }
    }

    override fun onResume() {
        super.onResume()
        Accent.check(this)
        render()
    }

    private fun render() {
        val items = CustomAdhkar.items(this)
        val list = findViewById<LinearLayout>(R.id.listCustom)
        list.removeAllViews()

        findViewById<View>(R.id.btnReadCustom).visibility =
            if (items.isEmpty()) View.GONE else View.VISIBLE

        if (items.isEmpty()) {
            val empty = TextView(this)
            empty.setText(R.string.custom_empty)
            empty.textSize = 13f
            empty.setLineSpacing(dp(4).toFloat(), 1f)
            empty.setTextColor(getColor(R.color.nadi_text_secondary))
            empty.setPadding(dp(4), dp(12), dp(4), dp(12))
            list.addView(empty)
            return
        }

        items.forEachIndexed { index, dhikr ->
            val card = LinearLayout(this)
            card.orientation = LinearLayout.VERTICAL
            card.setBackgroundResource(R.drawable.bg_tezhip_card)
            card.setPadding(dp(16), dp(14), dp(16), dp(12))
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.bottomMargin = dp(10)
            card.layoutParams = params

            val text = TextView(this)
            text.text = dhikr.text
            text.textSize = 16f
            text.setLineSpacing(dp(6).toFloat(), 1f)
            text.setTextColor(getColor(R.color.tezhip_ink))
            card.addView(text)

            val repeat = TextView(this)
            repeat.text = if (dhikr.repeat == 1) {
                getString(R.string.custom_repeat_once)
            } else {
                getString(R.string.custom_repeat, TimeFormat.arabic(dhikr.repeat))
            }
            repeat.textSize = 12f
            repeat.setTextColor(getColor(R.color.tezhip_gold_deep))
            repeat.setPadding(0, dp(8), 0, 0)
            card.addView(repeat)

            val actions = LinearLayout(this)
            actions.orientation = LinearLayout.HORIZONTAL
            actions.gravity = Gravity.END
            actions.setPadding(0, dp(10), 0, 0)

            actions.addView(action(getString(R.string.custom_edit), false) { edit(index) })
            actions.addView(action(getString(R.string.custom_delete), true) { confirmDelete(index) })
            card.addView(actions)

            list.addView(card)
        }
    }

    /** One word of action under the card: quiet for edit, the accent for delete. */
    private fun action(label: String, strong: Boolean, run: () -> Unit): TextView {
        val view = TextView(this)
        view.text = label
        view.textSize = 12.5f
        view.setTypeface(view.typeface, android.graphics.Typeface.BOLD)
        view.setTextColor(if (strong) Accent.color(this) else getColor(R.color.tezhip_gold_deep))
        view.setPadding(dp(12), dp(6), dp(12), dp(6))
        view.setOnClickListener { run() }
        return view
    }

    private fun confirmDelete(index: Int) {
        AppDialog.show(
            this,
            getString(R.string.custom_delete_title),
            getString(R.string.custom_delete_body),
            getString(R.string.custom_delete_yes)
        ) {
            CustomAdhkar.remove(this, index)
            render()
        }
    }

    /** The editor for one dhikr, or a new one when [index] is null. */
    private fun edit(index: Int?) {
        val items = CustomAdhkar.items(this)
        val existing = if (index != null && index in items.indices) items[index] else null

        val view = LayoutInflater.from(this)
            .inflate(R.layout.view_custom_dhikr_dialog, null, false)
        view.findViewById<TextView>(R.id.dialogDhikrTitle).setText(
            if (existing == null) R.string.custom_dialog_title else R.string.custom_dialog_edit
        )
        val text = view.findViewById<EditText>(R.id.inputDhikrText)
        val repeat = view.findViewById<EditText>(R.id.inputDhikrRepeat)
        if (existing != null) {
            text.setText(existing.text)
            repeat.setText(existing.repeat.toString())
        }

        val box = AlertDialog.Builder(this)
            .setView(view)
            .create()
        box.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        view.findViewById<TextView>(R.id.dialogDhikrCancel).setOnClickListener { box.dismiss() }
        view.findViewById<TextView>(R.id.dialogDhikrSave).setOnClickListener {
            val body = text.text?.toString()?.trim().orEmpty()
            if (body.isEmpty()) {
                text.error = getString(R.string.custom_text_required)
                return@setOnClickListener
            }
            val times = repeat.text?.toString()?.trim()?.toIntOrNull() ?: 1
            if (existing == null) {
                CustomAdhkar.add(this, body, times)
            } else {
                CustomAdhkar.update(this, index ?: 0, body, times)
            }
            box.dismiss()
            render()
        }
        box.show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
