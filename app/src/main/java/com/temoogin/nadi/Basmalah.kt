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
    fun centreLeading(body: CharSequence): CharSequence = layout(body)

    /** Where the basmalah that ends [line] starts, or -1 when it does not end with one. */
    private fun trailingBasmalaStart(line: String): Int {
        val target = skeleton(TEXT).length
        var count = 0
        var i = line.length - 1
        while (i >= 0 && count < target) {
            val c = line[i]
            val code = c.code
            val skip = code == 0x0640 || code in 0x064B..0x0652 ||
                code == 0x0670 || code in 0x06D6..0x06ED || c.isWhitespace()
            if (!skip) count++
            i--
        }
        if (count < target) return -1
        val start = i + 1
        if (start >= line.length) return -1
        return if (skeleton(line.substring(start)) == skeleton(TEXT)) start else -1
    }

    /**
     * The body laid out for reading: every basmalah that opens a Quranic passage
     * sits on its own line, centred, with the passage under it keeping the
     * column's alignment.
     *
     * A source text sometimes glues that basmalah to the end of the line before
     * it, so that it reads as part of the previous verse and wraps wherever the
     * width leaves it. When a line ends with the basmalah and the next line
     * opens a passage, the basmalah is lifted onto its own line first.
     */
    fun layout(body: CharSequence): CharSequence {
        val lines = body.toString().split('\n').toMutableList()
        var i = 0
        while (i < lines.size - 1) {
            val next = lines[i + 1].trimStart()
            if (next.startsWith('\uFD3F')) {
                val start = trailingBasmalaStart(lines[i])
                if (start > 0) {
                    val basmala = lines[i].substring(start).trim()
                    val before = lines[i].substring(0, start).trimEnd()
                    if (before.isEmpty()) {
                        lines[i] = basmala
                    } else {
                        lines[i] = before
                        lines.add(i + 1, basmala)
                        i++
                    }
                }
            }
            i++
        }

        val sp = SpannableString(lines.joinToString("\n"))
        var offset = 0
        for (line in lines) {
            if (skeleton(line) == skeleton(TEXT)) centre(sp, offset, offset + line.length)
            offset += line.length + 1
        }
        return sp
    }
}
