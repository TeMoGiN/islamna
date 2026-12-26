package com.temoogin.nadi

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.widget.FrameLayout

/**
 * The app's edge: one quiet frame in the app's own colours - a gold hairline
 * outside, the green hairline inside - instead of the manuscript frame with its
 * pillars, bands and corner medallions.
 *
 * Every screen puts its content inside this, so the edge is identical
 * everywhere and stays put while the content scrolls. The mushaf page is the
 * one exception: its frame belongs to the printed page, not to the app, so that
 * screen keeps its own.
 */
class TezhipFrame @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyle: Int = 0
) : FrameLayout(context, attrs, defStyle) {

    private val density = resources.displayMetrics.density

    /** inset from the edge in dp, stroke width in dp, colour */
    private val rules = listOf(
        Triple(5f, 1.2f, R.color.tezhip_gold),
        // -1 marks the rule that takes the theme's accent instead of a fixed colour.
        Triple(8f, 1.0f, -1)
    )

    private val paints = rules.map { (_, stroke, colorRes) ->
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke * density
            color = if (colorRes == -1) Accent.color(context) else context.getColor(colorRes)
        }
    }

    private val box = RectF()

    init {
        setWillNotDraw(false)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val radius = 10f * density
        rules.forEachIndexed { i, rule ->
            val paint = paints[i]
            val d = rule.first * density + paint.strokeWidth / 2f
            box.set(d, d, w - d, h - d)
            canvas.drawRoundRect(box, radius, radius, paint)
        }
    }
}
