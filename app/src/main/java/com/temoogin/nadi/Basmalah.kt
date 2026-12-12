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

    /** The ornate brackets Amiri draws as rosettes around a quoted passage. */
    private fun stripMarks(line: String): String =
        line.replace("\uFD3E", "").replace("\uFD3F", "").trim()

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
     * The body laid out for reading.
     *
     * Two rules, both of them the same idea: a passage ends where it ends, and
     * what comes next starts on its own line.
     *
     * 1. A basmalah glued to the end of the line before a passage is lifted onto
     *    its own line, so it opens the surah instead of closing the verse.
     * 2. When a line carries the closing bracket of a passage and then more
     *    text, that text goes onto the next line: an explanation never trails
     *    off the end of the last verse.
     *
     * Every basmalah that then stands alone on its line is centred, and the
     * passage under it keeps the column's own alignment.
     *
     * With [plain] the ornate brackets around a quoted passage are removed, for
     * the screens that show the surah as plain text.
     */
    fun layout(body: CharSequence, plain: Boolean = false): CharSequence {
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

        // A full stop ends a sentence, and a new sentence starts on its own line:
        // one dhikr can hold two sentences, and they must not read as one run-on.
        val stopped = lines.flatMap { line ->
            val parts = line.split(". ")
            if (parts.size == 1) listOf(line)
            else parts.mapIndexed { i, part -> if (i < parts.size - 1) "$part." else part }
        }

        val split = ArrayList<String>()
        for (line in stopped) {
            var rest = line
            while (true) {
                val close = rest.indexOf('\uFD3E')
                if (close < 0) break
                val tail = rest.substring(close + 1)
                if (tail.isBlank()) break
                split.add(rest.substring(0, close + 1).trimEnd())
                rest = tail.trimStart()
            }
            split.add(rest)
        }

        val out = if (plain) {
            // The adhkar show a quoted surah as plain text: the ornate brackets
            // that Amiri draws as rosettes come off, and so does any line left
            // empty by their removal.
            split.map { stripMarks(it) }.filter { it.isNotEmpty() }
        } else {
            split
        }

        val sp = SpannableString(out.joinToString("\n"))
        var offset = 0
        for (line in out) {
            if (skeleton(line) == skeleton(TEXT)) centre(sp, offset, offset + line.length)
            offset += line.length + 1
        }
        return sp
    }
}
