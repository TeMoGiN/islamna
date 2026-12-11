package com.temoogin.nadi

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.PopupWindow
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * «وضع علامة» / «إزالة العلامة» as one of the app's own cards rather than a system
 * list: paper, gold hairline, the accent green, and it sits next to the verse he
 * tapped instead of across the middle of the page.
 */
object MarkPopup {

    fun show(
        activity: AppCompatActivity,
        anchor: View,
        tapX: Float,
        tapY: Float,
        label: String,
        onPick: () -> Unit
    ) {
        val content = LayoutInflater.from(activity).inflate(R.layout.popup_mark, null)
        content.findViewById<TextView>(R.id.tvMarkAction).text = label

        val popup = PopupWindow(
            content,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        )
        popup.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        popup.elevation = 8f * activity.resources.displayMetrics.density
        popup.isOutsideTouchable = true

        content.setOnClickListener {
            popup.dismiss()
            onPick()
        }

        // Place it just under the verse, and keep it inside the window.
        val where = IntArray(2)
        anchor.getLocationOnScreen(where)
        val screenW = activity.resources.displayMetrics.widthPixels
        content.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        val w = content.measuredWidth
        var x = where[0] + tapX.toInt() - w / 2
        x = x.coerceIn(8, (screenW - w - 8).coerceAtLeast(8))
        val y = where[1] + tapY.toInt() + (24f * activity.resources.displayMetrics.density).toInt()
        popup.showAtLocation(anchor, Gravity.TOP or Gravity.START, x, y)
    }
}
