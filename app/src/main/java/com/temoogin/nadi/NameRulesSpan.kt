package com.temoogin.nadi

import android.graphics.Canvas
import android.graphics.Paint
import android.text.Layout
import android.text.style.LineBackgroundSpan

/**
 * The two thin gold rules that sit above and below a surah name on the page, drawn
 * inside the text itself so a surah that begins mid-page gets the same banner as one
 * that begins the page. Nothing else on the line is touched: the rules sit on the
 * line's own top and bottom edges, inset from the page's sides.
 */
class NameRulesSpan(
    private val color: Int,
    private val thickness: Float,
    private val inset: Float,
    /** Only the rule underneath: the basmala sits plain over one thin gold line. */
    private val underOnly: Boolean = false
) : LineBackgroundSpan {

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
        lineNumber: Int
    ) {
        val wasColor = paint.color
        val wasStroke = paint.style
        val wasWidth = paint.strokeWidth
        paint.color = color
        paint.style = Paint.Style.FILL
        val l = left + inset
        val r = right - inset
        if (!underOnly) canvas.drawRect(l, top.toFloat(), r, top + thickness, paint)
        canvas.drawRect(l, bottom - thickness, r, bottom.toFloat(), paint)
        paint.color = wasColor
        paint.style = wasStroke
        paint.strokeWidth = wasWidth
    }
}
