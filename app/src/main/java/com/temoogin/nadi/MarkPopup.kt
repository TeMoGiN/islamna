package com.temoogin.nadi

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * The actions on a verse he tapped, as one of the app's own cards rather than a system
 * list: paper, gold hairline, the accent green, and it sits next to the verse instead of
 * across the middle of the page. The caller hands in the actions, so a screen shows the
 * ones that belong to it and nothing else.
 */
object MarkPopup {

    fun show(
        activity: AppCompatActivity,
        anchor: View,
        tapX: Float,
        tapY: Float,
        actions: List<Pair<String, () -> Unit>>
    ) {
        if (actions.isEmpty()) return
        val content = LayoutInflater.from(activity).inflate(R.layout.popup_mark, null)
        val rows = content.findViewById<LinearLayout>(R.id.rowMarkActions)
        val density = activity.resources.displayMetrics.density

        val popup = PopupWindow(
            content,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        )
        popup.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        popup.elevation = 8f * density
        popup.isOutsideTouchable = true

        actions.forEachIndexed { index, action ->
            if (index > 0) {
                // A gold hairline between actions, the same rule the cards use.
                val rule = View(activity)
                rule.setBackgroundColor(activity.getColor(R.color.tezhip_gold_light))
                rows.addView(rule, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, (1 * density).toInt()
                ))
            }
            val row = TextView(activity)
            row.text = action.first
            row.textSize = 17f
            row.gravity = Gravity.CENTER
            row.minWidth = (140 * density).toInt()
            row.setTextColor(Accent.color(activity, R.attr.nadiAccentDeep))
            row.setPadding(0, (11 * density).toInt(), 0, (11 * density).toInt())
            row.setOnClickListener {
                popup.dismiss()
                action.second()
            }
            rows.addView(row)
        }

        // Place it just under the verse, and keep it inside the window.
        val where = IntArray(2)
        anchor.getLocationOnScreen(where)
        val screenW = activity.resources.displayMetrics.widthPixels
        content.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        val w = content.measuredWidth
        var x = where[0] + tapX.toInt() - w / 2
        x = x.coerceIn(8, (screenW - w - 8).coerceAtLeast(8))
        val y = where[1] + tapY.toInt() + (24f * density).toInt()
        popup.showAtLocation(anchor, Gravity.TOP or Gravity.START, x, y)
    }
}
