package com.temoogin.nadi

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/**
 * The compass rose, drawn rather than copied from a picture: a ring, the eight
 * points, and a needle that points at the Kaaba whatever way the phone is held.
 *
 * [azimuth] is the phone's heading (0 = north, clockwise); the needle turns by
 * the difference, so the needle stays on the qibla while the dial stays on north.
 */
class QiblaView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    var qibla: Float = 0f
        set(value) { field = value; invalidate() }

    var azimuth: Float = 0f
        set(value) { field = value; invalidate() }

    var hasSensor: Boolean = true
        set(value) { field = value; invalidate() }

    // The rose takes the app's own colours rather than fixed ones: the page behind it
    // is tezhip_paper, which turns dark with the night theme, and a cream face painted
    // into the view would have stayed cream on a dark page.
    private val accent = context.getColor(R.color.nadi_accent)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = context.getColor(R.color.tezhip_gold)
        strokeWidth = 6f
    }
    private val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = context.getColor(R.color.tezhip_gold_deep)
        strokeWidth = 3f
    }
    private val needle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        style = Paint.Style.FILL
    }
    private val needleBack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(0x33, Color.red(accent), Color.green(accent), Color.blue(accent))
        style = Paint.Style.FILL
    }
    private val face = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.tezhip_paper)
        style = Paint.Style.FILL
    }
    private val letter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.tezhip_gold_deep)
        textAlign = Paint.Align.CENTER
    }
    private val kaaba = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.tezhip_ink)
        style = Paint.Style.FILL
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = (minOf(width, height) / 2f) - 18f
        if (r <= 0f) return

        canvas.drawCircle(cx, cy, r, face)
        canvas.drawCircle(cx, cy, r, ring)

        // The eight points, the four cardinal ones longer.
        for (i in 0 until 8) {
            val long = i % 2 == 0
            val a = Math.toRadians(i * 45.0)
            val outer = r - 2f
            val inner = if (long) r - 22f else r - 12f
            canvas.drawLine(
                cx + (sin(a) * outer).toFloat(), cy - (cos(a) * outer).toFloat(),
                cx + (sin(a) * inner).toFloat(), cy - (cos(a) * inner).toFloat(),
                tick
            )
        }
        letter.textSize = r * 0.15f
        for ((label, deg) in listOf("ش" to 0.0, "ق" to 90.0, "ج" to 180.0, "غ" to 270.0)) {
            val a = Math.toRadians(deg)
            val rr = r - 52f
            canvas.drawText(
                label,
                cx + (sin(a) * rr).toFloat(),
                cy - (cos(a) * rr).toFloat() + letter.textSize * 0.35f,
                letter
            )
        }

        if (!hasSensor) return

        // The needle points at the qibla relative to where the phone points.
        canvas.save()
        canvas.rotate(qibla - azimuth, cx, cy)
        val len = r * 0.62f
        val half = r * 0.10f
        val tip = Path().apply {
            moveTo(cx, cy - len)
            lineTo(cx - half, cy)
            lineTo(cx + half, cy)
            close()
        }
        canvas.drawPath(tip, needle)
        val tail = Path().apply {
            moveTo(cx, cy + len * 0.55f)
            lineTo(cx - half, cy)
            lineTo(cx + half, cy)
            close()
        }
        canvas.drawPath(tail, needleBack)
        canvas.restore()
        // A small Kaaba standing at the tip of the needle, upright like the dial.
        val k = r * 0.085f
        val a = Math.toRadians((qibla - azimuth).toDouble())
        val tipX = cx + (sin(a) * (len + k * 1.5f)).toFloat()
        val tipY = cy - (cos(a) * (len + k * 1.5f)).toFloat()
        canvas.drawRect(tipX - k, tipY - k, tipX + k, tipY + k, kaaba)
        canvas.drawCircle(cx, cy, r * 0.05f, needle)
        // The ring the needle rides on, so the rose reads as one instrument.
        canvas.drawArc(RectF(cx - r * 0.9f, cy - r * 0.9f, cx + r * 0.9f, cy + r * 0.9f), 0f, 360f, false, tick)
    }

    private fun sin(a: Double) = kotlin.math.sin(a)
    private fun cos(a: Double) = kotlin.math.cos(a)
}
