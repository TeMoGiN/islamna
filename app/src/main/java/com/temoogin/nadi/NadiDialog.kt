package com.temoogin.nadi

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/**
 * نافذة الاختيار: one dialog in the app's own shape — cream card, gold hairline, the
 * green tezhip banner holding the title, gold-framed rows, the chosen row in the accent
 * colour and bold, and an action row that is the app's button, not the platform's.
 *
 * Every chooser in the app goes through here, so they cannot drift into five different
 * looks the way they had.
 */
object NadiDialog {

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    private fun build(context: Context, title: String): Triple<Dialog, LinearLayout, TextView> {
        val view = LayoutInflater.from(context).inflate(R.layout.view_nadi_dialog, null, false)
        view.findViewById<TextView>(R.id.nadiDialogTitle).text = title
        val rows = view.findViewById<LinearLayout>(R.id.nadiDialogRows)
        val positive = view.findViewById<TextView>(R.id.nadiDialogPositive)
        val dialog = Dialog(context)
        dialog.setContentView(view)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.92f).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        return Triple(dialog, rows, positive)
    }

    /** A framed row: label on the right, value on the left, chosen one in the accent. */
    private fun row(
        context: Context,
        label: String,
        value: String?,
        chosen: Boolean,
        onClick: () -> Unit
    ): View {
        val card = LinearLayout(context)
        card.orientation = LinearLayout.HORIZONTAL
        card.gravity = Gravity.CENTER_VERTICAL
        // The chosen row keeps the same gold frame and only changes its ink: green
        // text, bold, and a tick. A filled row would fight the accent he picks.
        card.setBackgroundResource(R.drawable.bg_section_tile)
        val pad = dp(context, 14)
        card.setPadding(pad, pad, pad, pad)
        card.isClickable = true
        card.setOnClickListener { onClick() }

        val text = TextView(context)
        text.text = label
        text.textSize = 15.5f
        text.setTextColor(
            if (chosen) Accent.color(context) else context.getColor(R.color.tezhip_ink)
        )
        text.setTypeface(text.typeface, if (chosen) Typeface.BOLD else Typeface.NORMAL)
        card.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        if (!value.isNullOrBlank()) {
            val side = TextView(context)
            side.text = value
            side.textSize = 14f
            side.setTextColor(
                if (chosen) Accent.color(context)
                else context.getColor(R.color.tezhip_gold_deep)
            )
            card.addView(side)
        }

        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.bottomMargin = dp(context, 8)
        card.layoutParams = lp
        return card
    }

    /**
     * A gold-framed row the caller fills itself — a search field, a pair of steppers,
     * a sound with its sample button — so a custom chooser sits in the same frame as a
     * plain list of choices.
     */
    fun tile(context: Context, content: View, onClick: (() -> Unit)? = null): LinearLayout {
        val card = LinearLayout(context)
        card.orientation = LinearLayout.HORIZONTAL
        card.gravity = Gravity.CENTER_VERTICAL
        card.setBackgroundResource(R.drawable.bg_section_tile)
        val pad = dp(context, 12)
        card.setPadding(pad, pad, pad, pad)
        if (onClick != null) {
            card.isClickable = true
            card.setOnClickListener { onClick() }
        }
        card.addView(
            content,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.bottomMargin = dp(context, 8)
        card.layoutParams = lp
        return card
    }

    /** A single-choice list. The picked row closes the dialog and reports the index. */
    fun choice(
        context: Context,
        title: String,
        items: List<String>,
        selected: Int,
        onPick: (Int) -> Unit
    ): Dialog {
        val (dialog, rows, positive) = build(context, title)
        positive.visibility = View.GONE
        items.forEachIndexed { index, label ->
            rows.addView(
                row(context, label, if (index == selected) "✓" else null, index == selected) {
                    dialog.dismiss()
                    onPick(index)
                }
            )
        }
        addCancel(context, dialog)
        dialog.show()
        return dialog
    }

    /** A chooser whose content the caller builds (a search field, steppers, samples). */
    fun custom(
        context: Context,
        title: String,
        content: View,
        positive: String?,
        negative: String? = null,
        onPositive: (() -> Unit)? = null
    ): Dialog {
        val (dialog, rows, positiveView) = build(context, title)
        rows.addView(
            content,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        if (positive == null) {
            positiveView.visibility = View.GONE
        } else {
            positiveView.text = positive
            positiveView.setOnClickListener {
                dialog.dismiss()
                onPositive?.invoke()
            }
        }
        if (negative != null) {
            val negativeView = dialog.findViewById<TextView>(R.id.nadiDialogNegative)
            negativeView.visibility = View.VISIBLE
            negativeView.text = negative
            negativeView.setOnClickListener { dialog.dismiss() }
        }
        dialog.show()
        return dialog
    }

    /** A message with one action: the app's own answer box. */
    fun message(
        context: Context,
        title: String,
        body: String,
        action: String,
        onAction: (() -> Unit)? = null
    ): Dialog {
        val text = TextView(context)
        text.text = body
        text.textSize = 15f
        text.setLineSpacing(dp(context, 3).toFloat(), 1f)
        text.setTextColor(context.getColor(R.color.tezhip_ink))
        val pad = dp(context, 4)
        text.setPadding(pad, pad, pad, pad)
        return custom(context, title, text, action) { onAction?.invoke() }
    }

    private fun addCancel(context: Context, dialog: Dialog) {
        val negative = dialog.findViewById<TextView>(R.id.nadiDialogNegative)
        negative.visibility = View.VISIBLE
        negative.text = context.getString(R.string.cancel)
        negative.setOnClickListener { dialog.dismiss() }
        val positive = dialog.findViewById<TextView>(R.id.nadiDialogPositive)
        positive.visibility = View.GONE
    }
}
