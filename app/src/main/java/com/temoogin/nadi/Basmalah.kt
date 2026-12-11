package com.temoogin.nadi

import android.text.Layout
import android.text.Spannable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.AlignmentSpan

/**
 * The basmalah that opens a Quranic passage: its own paragraph, centred, with
 * the verse under it keeping the column's own alignment.
 *
 * Every screen that shows Quranic text uses this, so the basmalah is laid out
 * the same way in the adhkar, the ruqyah, the reader and the mushaf. The line is
 * recognised by its consonant skeleton, never by its diacritics, because the
 * text is Uthmani and the marks differ between passages.
 */
object Basmalah {

    const val TEXT = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

    /** Letters only: no vowel marks, no superscript alef, no tatweel, no spaces. */
    fun skeleton(s: CharSequence): String {
        val sb = StringBuilder()
        for (ch in s) {
            val c = ch.code
            if (c == 0x0640 || c in 0x064B..0x0652 || c == 0x0670 || c in 0x06D6..0x06ED) continue
            if (ch.isWhitespace()) continue
            sb.append(ch)
        }
        return sb.toString()
    }

    /** True when the first line of [body] is the basmalah, alone on its line. */
    fun opensWithOwnLine(body: CharSequence): Boolean {
        val nl = body.indexOf('\n')
        if (nl <= 0) return false
        return skeleton(body.subSequence(0, nl)) == skeleton(TEXT)
    }

    /** Centres [start, end) as one paragraph of [spanned]. */
    fun centre(spanned: Spannable, start: Int, end: Int) {
        if (end <= start) return
        spanned.setSpan(
            AlignmentSpan.Standard(Layout.Alignment.ALIGN_CENTER),
            start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
    }

    /**
     * The body with its leading basmalah paragraph centred, when it has one.
     * Anything else is returned untouched.
     */
    fun centreLeading(body: CharSequence): CharSequence {
        if (!opensWithOwnLine(body)) return body
        val nl = body.indexOf('\n')
        val sp = SpannableString(body)
        centre(sp, 0, nl)
        return sp
    }
}
