package com.temoogin.nadi

import android.content.Context
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.widget.TextView

/**
 * «المتبقي على الصلاة القادمة» and the countdown on one line: the label on the
 * right, the numbers on their left, in a single TextView.
 *
 * It is one TextView on purpose. As two views in a row the label was given zero
 * width on a real phone and broke into one letter per line; here nothing can
 * squeeze it, and the whole line shrinks to fit instead.
 */
object CountdownLine {

    const val MAX_SP = 20f
    private const val LABEL_RATIO = 0.6f

    /**
     * Call once, when the view is created.
     *
     * No auto-size: it collapsed the text to nothing on a real device. A fixed
     * 20sp for the numbers and 12sp for the label fits the line at 320dp and up,
     * which is every phone this app runs on.
     */
    fun prepare(view: TextView) {
        view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, MAX_SP)
        view.maxLines = 1
    }

    fun build(context: Context, countdown: String, prayerName: String): CharSequence {
        val out = SpannableStringBuilder()
        val label = context.getString(R.string.countdown_label_named, prayerName)
        out.append(label)
        out.setSpan(RelativeSizeSpan(LABEL_RATIO), 0, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        out.append(' ')
        val start = out.length
        out.append(countdown)
        out.setSpan(RelativeSizeSpan(1f), start, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return out
    }
}
