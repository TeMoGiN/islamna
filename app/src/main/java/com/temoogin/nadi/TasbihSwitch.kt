package com.temoogin.nadi

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/**
 * The settings switch, drawn in this app's own hand: a hairline track and a round
 * knob, no stock Material toggle. Off is a quiet outline; on fills the track with
 * the accent and moves the knob to the start of the line.
 */
class TasbihSwitch(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    var checked: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    var accentColor: Int = 0xFF1B7F4B.toInt()
        set(value) {
            field = value
            invalidate()
        }

    var softColor: Int = 0xFFDFF3E6.toInt()
        set(value) {
            field = value
            invalidate()
        }

    var quietColor: Int = 0xFF5E6F65.toInt()
        set(value) {
            field = value
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val track = RectF()

    override fun onDraw(canvas: Canvas) {
        val d = resources.displayMetrics.density
        val stroke = 1.3f * d
        val cy = height / 2f
        val radius = height / 2f - stroke / 2f
        track.set(stroke / 2f, stroke / 2f, width - stroke / 2f, height - stroke / 2f)

        if (checked) {
            paint.style = Paint.Style.FILL
            paint.color = softColor
            canvas.drawRoundRect(track, radius, radius, paint)
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = stroke
        paint.color = if (checked) accentColor else quietColor
        paint.alpha = if (checked) 255 else 140
        canvas.drawRoundRect(track, radius, radius, paint)
        paint.alpha = 255

        val knobRadius = radius - 3.2f * d
        val inset = stroke + 3.2f * d + knobRadius
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        val onX = if (rtl) width - inset else inset
        val offX = if (rtl) inset else width - inset
        paint.style = Paint.Style.FILL
        paint.color = if (checked) accentColor else quietColor
        paint.alpha = if (checked) 255 else 120
        canvas.drawCircle(if (checked) onX else offX, cy, knobRadius, paint)
        paint.alpha = 255
    }
}
