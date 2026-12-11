package com.temoogin.nadi

import android.graphics.Canvas
import android.graphics.Paint
import android.text.style.LineBackgroundSpan
import android.widget.TextView

/**
 * The bookmark tint behind a marked verse.
 *
 * The layout asks this span to draw once for every line of the paragraph, and
 * hands it that line's box (top, baseline, bottom) and that line's absolute text
 * range (start, end). Everything below is computed from those values for the
 * line being drawn; nothing is kept between calls.
 *
 * Three faults this file had, and what each one was:
 *
 *  - the band sat about half a line below the words. It was centred on
 *    (top + bottom) / 2, the middle of the line box. The body text is set with
 *    lineSpacingMultiplier 2.0, and Android puts that extra space below the
 *    baseline, so the box's middle is well under the glyphs. It is now centred on
 *    the baseline with the font's own ascent and descent.
 *  - the band reached sideways past the words. The right-hand edge came from
 *    getPrimaryHorizontal(b), and b is often the first character of the NEXT line
 *    (or a space). For an offset that begins the next line, the layout answers
 *    with that line's own edge, which in right-to-left text is the far right of
 *    the line. The edge now comes from the last character of the run (b - 1) and
 *    from its trailing side (getSecondaryHorizontal), with the whitespace at both
 *    ends trimmed first.
 *  - a thin strip appeared on lines that had no part in the verse: the run was
 *    empty there, both edges landed on the same x, and the 4dp padding either
 *    side still painted. Lines the verse does not reach are skipped, and a run
 *    that is nothing but padding draws nothing.
 */
class VerseBand(
    private val from: Int,
    private val to: Int,
    private val tint: Int,
    private val view: TextView
) : LineBackgroundSpan {

    private val paint = Paint().apply { style = Paint.Style.FILL }
    private val padX = 4f * view.resources.displayMetrics.density
    private val padY = 3f * view.resources.displayMetrics.density
    private val corner = 3.5f * view.resources.displayMetrics.density

    override fun drawBackground(
        canvas: Canvas,
        paint: Paint,
        left: Int,
        right: Int,
        top: Int,
        baseline: Int,
        bottom: Int,
        text: CharSequence,
        start: Int,
        end: Int,
        lnum: Int
    ) {
        val layout = view.layout ?: return
        if (lnum >= layout.lineCount) return

        // This line's own range, in the same absolute offsets as from/to.
        val lineStart = layout.getLineStart(lnum)
        val lineEnd = layout.getLineEnd(lnum)
        var a = maxOf(from, lineStart).coerceIn(0, text.length)
        var b = minOf(to, lineEnd).coerceIn(0, text.length)
        if (b <= a) return

        // A space has a width of its own; trimming keeps the band on the words.
        while (a < b && text[a].isWhitespace()) a++
        while (b > a && text[b - 1].isWhitespace()) b--
        if (b <= a) return

        // Leading edge: the primary side of the run's first character.
        // Trailing edge: the secondary side of the run's last character, which is
        // always inside this line, so it can never answer with another line's x.
        val xA = layout.getPrimaryHorizontal(a)
        val xB = layout.getSecondaryHorizontal(b - 1)
        val leftEdge = minOf(xA, xB) - padX
        val rightEdge = maxOf(xA, xB) + padX
        // Nothing but padding: draw nothing rather than a bar.
        if (rightEdge - leftEdge <= 2f * padX) return

        // Centred on the baseline, not on the line box.
        val fm = paint.fontMetrics
        val centre = baseline + (fm.ascent + fm.descent) / 2f
        val height = (fm.descent - fm.ascent) + 2f * padY

        this.paint.color = tint
        canvas.drawRoundRect(
            leftEdge, centre - height / 2f, rightEdge, centre + height / 2f,
            corner, corner, this.paint
        )
    }
}
