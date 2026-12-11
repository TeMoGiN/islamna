package com.temoogin.nadi

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.text.style.ReplacementSpan

/**
 * Draws an ayah number inside the Ottoman durak rosette.
 *
 * One drawable plus a text overlay, so the app carries no baked images, and the
 * digits scale with the reading size. Two widths are used, as the ornament set
 * provides: the narrow rosette for one and two digits, the wide one for three,
 * because 286 does not fit a round rosette at small sizes.
 */
class AyahSpan(
    private val rosette: Drawable,
    private val number: String,
    private val inkColor: Int,
    private val digits: Int
) : ReplacementSpan() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = inkColor
    }

    private fun width(paint: Paint): Float =
        if (digits >= 3) paint.textSize * 1.34f else paint.textSize

    override fun getSize(
        paint: Paint, text: CharSequence, start: Int, end: Int,
        fm: Paint.FontMetricsInt?
    ): Int {
        val h = paint.textSize.toInt()
        fm?.let {
            it.ascent = -h
            it.descent = 0
            it.top = -h
            it.bottom = 0
        }
        return width(paint).toInt() + (paint.textSize * 0.1f).toInt()
    }

    override fun draw(
        canvas: Canvas, text: CharSequence, start: Int, end: Int, x: Float,
        top: Int, y: Int, bottom: Int, paint: Paint
    ) {
        val h = paint.textSize.toInt()
        val w = width(paint).toInt()
        rosette.setBounds(x.toInt(), y - h, x.toInt() + w, y)
        rosette.draw(canvas)

        this.paint.textSize = when (digits) {
            1 -> paint.textSize * 0.42f
            2 -> paint.textSize * 0.36f
            else -> paint.textSize * 0.30f
        }
        val baseline = y - h / 2f - (this.paint.descent() + this.paint.ascent()) / 2f
        canvas.drawText(number, x + w / 2f, baseline, this.paint)
    }
}
