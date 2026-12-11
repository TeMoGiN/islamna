package com.temoogin.nadi

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView

/**
 * The Ottoman page frame as a container: the straight rules are drawn by the
 * view itself and the four corner medallions sit over them, the way a
 * manuscript frame interrupts its rules at the corners.
 *
 * Screens put their content inside it, so every screen in the app is framed the
 * same way and the frame stays put while the content scrolls.
 *
 * The medallion drawable paints no background of its own. It used to fill its
 * square with the paper colour, which is near-black in the night palette and
 * showed as a black block over any lighter surface behind it. Instead the rules
 * stop short of the medallion, so the corner needs no mask at all.
 */
class TezhipFrame @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyle: Int = 0
) : FrameLayout(context, attrs, defStyle) {

    private val density = resources.displayMetrics.density

    /** inset from the edge in dp, stroke width in dp, colour */
    private val rules = listOf(
        Triple(0f, 1f, R.color.tezhip_gold_deep),
        Triple(6f, 1.7f, R.color.tezhip_gold),
        Triple(9.5f, 6f, R.color.tezhip_ground),
        Triple(17f, 1.7f, R.color.tezhip_gold),
        Triple(20f, 1f, R.color.tezhip_ink)
    )

    private val paints = rules.map { (_, stroke, colorRes) ->
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke * density
            color = context.getColor(colorRes)
        }
    }

    /** the corner medallion box, in dp: inset from the edge, then its size */
    private val medallionInset = 4.8f
    private val medallionSize = 24.5f

    /**
     * The medallion's quarter disc, in dp: its centre sits this far in from
     * the page corner, and it has this radius. Each rule stops where it meets
     * that arc, so the rules run into the medallion instead of leaving a stub
     * in the open corner.
     */
    private val discCentre = medallionInset + medallionSize * 4f / 80f
    private val discRadius = medallionSize * 72f / 80f

    init {
        setWillNotDraw(false)
    }

    override fun onFinishInflate() {
        super.onFinishInflate()
        // Added last so the medallions sit over the content, not under it.
        val size = (medallionSize * density).toInt()
        val inset = (medallionInset * density).toInt()
        val corners = floatArrayOf(0f, 90f, 270f, 180f)
        val gravity = intArrayOf(
            Gravity.TOP or Gravity.START,
            Gravity.TOP or Gravity.END,
            Gravity.BOTTOM or Gravity.START,
            Gravity.BOTTOM or Gravity.END
        )
        for (i in 0 until 4) {
            val view = ImageView(context)
            view.setImageResource(R.drawable.tezhip_corner)
            view.rotation = corners[i]
            val lp = LayoutParams(size, size)
            lp.gravity = gravity[i]
            lp.setMargins(inset, inset, inset, inset)
            addView(view, lp)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val centre = discCentre * density
        val radius = discRadius * density
        rules.forEachIndexed { i, rule ->
            val paint = paints[i]
            val half = paint.strokeWidth / 2f
            val d = rule.first * density + half
            // where a line this far in crosses the medallion's arc
            val off = (d - centre).coerceIn(-radius, radius)
            val reach = centre + kotlin.math.sqrt(radius * radius - off * off)
            val x0 = d + reach
            val x1 = w - d - reach
            val y0 = d + reach
            val y1 = h - d - reach
            if (x1 > x0) {
                canvas.drawLine(x0, d, x1, d, paint)
                canvas.drawLine(x0, h - d, x1, h - d, paint)
            }
            if (y1 > y0) {
                canvas.drawLine(d, y0, d, y1, paint)
                canvas.drawLine(w - d, y0, w - d, y1, paint)
            }
        }
    }
}
