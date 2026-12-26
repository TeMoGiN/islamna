package com.temoogin.nadi

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.widget.FrameLayout

/**
 * Draws the sky: a two-stop gradient, the sun-path arc, and the sun or moon
 * sitting on that arc. The arc is kept in the upper part of the card so it
 * never runs through the prayer name, the time or the countdown.
 */
class SkyCard @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    init {
        // A FrameLayout does not draw itself by default, and this one has a sky to
        // paint behind the text it holds.
        setWillNotDraw(false)
        setWillNotDraw(false)
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.1f * resources.displayMetrics.density
        strokeCap = Paint.Cap.ROUND
    }
    private val arc = Path()
    private val clip = Path()
    private var look: Sky.Look? = null
    private var key = Int.MIN_VALUE

    fun setLook(next: Sky.Look) {
        if (next.key() == key) return
        key = next.key()
        look = next
        invalidate()
    }

    /**
     * The card's height comes from the text it holds, never from the sky. The sky
     * used to be a match_parent child of a wrap_content card, so the card took
     * every pixel the screen offered and the entries below went off the first
     * screen; now the sky is the card itself and only paints behind the text.
     */
    override fun onDraw(canvas: Canvas) {
        val l = look ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // The paint is reused: its alpha still holds whatever the last colour in
        // the previous frame left there (the scrim), which drew the whole sky at
        // that opacity. Put it back to opaque before the shader goes on.
        // The card's own corners: the sky is painted, not a child view, so it has to
        // clip itself to the panel it fills.
        clip.reset()
        clip.addRoundRect(
            android.graphics.RectF(0f, 0f, w, h),
            6f * resources.displayMetrics.density,
            6f * resources.displayMetrics.density,
            Path.Direction.CW
        )
        canvas.save()
        canvas.clipPath(clip)

        paint.alpha = 255
        paint.shader = LinearGradient(0f, 0f, 0f, h, l.top, l.bottom, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)

        // The arc itself, a hairline that reads as the sun's path. It is drawn in a
        // band at the top of the card rather than across the whole height, so a
        // short card cannot put the arc, the sun or the moon on the prayer name.
        val band = minOf(h, 58f * resources.displayMetrics.density)
        arc.reset()
        arc.moveTo(Sky.ARC_X0 * w, Sky.ARC_Y * band)
        arc.quadTo(0.5f * w, Sky.ARC_APEX_Y * band, Sky.ARC_X1 * w, Sky.ARC_Y * band)
        arcPaint.color = if (l.dark) 0x55C9D3E2 else 0x55FFFFFF
        canvas.drawPath(arc, arcPaint)

        val (fx, fy) = Sky.arcPoint(l.f)
        val cx = fx * w
        val cy = fy * band

        if (l.moon) {
            // A small, defined moon: a pale disc with the faintest edge, and no
            // wide halo, because a wash on navy reads as a smudge rather than light.
            val r = 0.034f * w
            paint.alpha = 255
            paint.shader = RadialGradient(
                cx, cy, r * 1.6f,
                intArrayOf(0x18DCE4F0, Color.TRANSPARENT),
                floatArrayOf(0.62f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, r * 1.6f, paint)
            paint.shader = null
            paint.color = 0xE6DCE4F0.toInt()
            canvas.drawCircle(cx, cy, r, paint)
        } else {
            val r = l.sunSize * w / 2f
            paint.alpha = 255
            paint.shader = RadialGradient(
                cx, cy, r,
                intArrayOf(l.sun, l.sun, Color.TRANSPARENT),
                floatArrayOf(0f, 0.45f, 0.66f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, r, paint)
        }

        if (l.scrim > 0f) {
            paint.shader = null
            paint.color = Color.argb((l.scrim * 255f).toInt(), 0, 0, 0)
            canvas.drawRect(0f, 0f, w, h, paint)
        }

        // On a night card the sky covers the card's own frame, so the gold edge is
        // drawn back on top of it: the panel keeps the tezhip border it has by day.
        if (l.dark) {
            val d = resources.displayMetrics.density
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.2f * d
            paint.color = 0xFFC9A961.toInt()
            val inset = 1.6f * d
            canvas.drawRoundRect(inset, inset, w - inset, h - inset, 6f * d, 6f * d, paint)
            paint.style = Paint.Style.FILL
        }
        canvas.restore()
    }
}
