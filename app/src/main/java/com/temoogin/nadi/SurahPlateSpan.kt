package com.temoogin.nadi

import android.graphics.Canvas
import android.graphics.Paint
import android.text.style.ReplacementSpan

/**
 * A surah name or a basmala that begins in the middle of a page.
 *
 * The name carries the same thin gold rectangle the name at the top of a page
 * carries; the basmala carries the same thin ornamented rule the page-top basmala
 * carries. Both are drawn the full width of the column, so a surah that begins
 * mid-page reads at the same weight as one that begins at the top.
 */
class SurahPlateSpan(
    private val gold: Int,
    private val padV: Float,
    private val density: Float,
    /** true for the name's rectangle, false for the basmala's rule. */
    private val boxed: Boolean,
    /** The ornamented rule itself, so a mid-page basmala carries the same artwork. */
    private val rule: android.graphics.drawable.Drawable? = null
) : ReplacementSpan() {

    override fun getSize(
        paint: Paint,
        text: CharSequence,
        start: Int,
        end: Int,
        fm: Paint.FontMetricsInt?
    ): Int {
        val w = paint.measureText(text, start, end)
        if (fm != null) {
            val metrics = paint.fontMetricsInt
            if (boxed) {
                fm.top = metrics.top - padV.toInt() - (2 * density).toInt()
                fm.bottom = metrics.bottom + padV.toInt() + (2 * density).toInt()
                fm.ascent = metrics.ascent - padV.toInt()
                fm.descent = metrics.descent + padV.toInt()
            } else {
                fm.top = metrics.top
                fm.bottom = metrics.bottom + (7 * density).toInt()
                fm.ascent = metrics.ascent
                fm.descent = metrics.descent + (7 * density).toInt()
            }
        }
        return w.toInt()
    }

    override fun draw(
        canvas: Canvas,
        text: CharSequence,
        start: Int,
        end: Int,
        x: Float,
        top: Int,
        y: Int,
        bottom: Int,
        paint: Paint
    ) {
        val wasColor = paint.color
        val wasStyle = paint.style
        val wasWidth = paint.strokeWidth

        val metrics = paint.fontMetrics
        val clip = canvas.clipBounds
        val left = clip.left + 26 * density
        val right = clip.right - 26 * density

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.1f * density
        paint.color = gold
        if (boxed) {
            val rectTop = y + metrics.ascent - padV
            val rectBottom = y + metrics.descent + padV
            canvas.drawRect(left, rectTop, right, rectBottom, paint)
        } else {
            val ruleTop = (y + metrics.descent + 4 * density).toInt()
            if (rule != null) {
                rule.setBounds(left.toInt(), ruleTop, right.toInt(), ruleTop + (10 * density).toInt())
                rule.draw(canvas)
            } else {
                val ruleY = y + metrics.descent + 4 * density
                canvas.drawLine(left, ruleY, right, ruleY, paint)
            }
        }

        paint.style = wasStyle
        paint.strokeWidth = wasWidth
        paint.color = wasColor
        canvas.drawText(text, start, end, x, y.toFloat(), paint)
    }
}
