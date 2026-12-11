package com.temoogin.nadi

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.util.AttributeSet
import android.view.View

/**
 * The adhan marker: a small circle holding a crescent. Drawn here rather than
 * pulled from an icon set, because everything else on this screen is drawn in the
 * same hand: a plain round form, a crescent, no chrome.
 *
 * Filled state: the circle carries the accent, the crescent is knocked out of it,
 * so the paper shows through the moon. Quiet state: a grey ring with a hollow
 * crescent, no fill.
 */
class AdhanMark(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    /** true when the adhan plays for this prayer. */
    var on: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    /** Colour of the ring and crescent when the state is quiet. */
    var quietColor: Int = 0xFF5E6F65.toInt()
        set(value) {
            field = value
            invalidate()
        }

    /** Colour of the disc and crescent when the adhan plays. */
    var accentColor: Int = 0xFF1B7F4B.toInt()
        set(value) {
            field = value
            invalidate()
        }

    private val disc = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val hole = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }
    private val moon = Path()

    init {
        // CLEAR needs a software layer to punch through to what is behind the view
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    private fun dp(value: Float, d: Float) = value * d

    override fun onDraw(canvas: Canvas) {
        val d = resources.displayMetrics.density
        val stroke = dp(1.4f, d)
        val r = (minOf(width, height) / 2f) - stroke
        val cx = width / 2f
        val cy = height / 2f

        buildMoon(cx, cy, r)

        if (on) {
            disc.color = accentColor
            canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
            canvas.drawCircle(cx, cy, r, disc)
            canvas.drawPath(moon, hole)
            canvas.restore()
        } else {
            ring.color = quietColor
            ring.strokeWidth = stroke
            canvas.drawCircle(cx, cy, r, ring)
            ring.strokeWidth = stroke * 0.9f
            ring.style = Paint.Style.STROKE
            canvas.drawPath(moon, ring)
            ring.style = Paint.Style.FILL
        }
    }

    /** A crescent: the inner circle with a second circle taken out of its side. */
    private fun buildMoon(cx: Float, cy: Float, r: Float) {
        moon.reset()
        val inner = Path().apply {
            addCircle(cx, cy, r * 0.52f, Path.Direction.CW)
        }
        val bite = Path().apply {
            addCircle(cx + r * 0.30f, cy - r * 0.10f, r * 0.44f, Path.Direction.CW)
        }
        moon.op(inner, bite, Path.Op.DIFFERENCE)
    }
}
