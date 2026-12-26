package com.temoogin.nadi

import android.graphics.Color

/**
 * The sky behind the next-prayer card: option B, the sun-path arc.
 *
 * A hairline arc runs across the top of the card and the sun sits on it at the
 * height its hour gives it. The arc is drawn in the upper part of the card so
 * it never crosses the prayer name, the time or the countdown. Night keeps the
 * arc and puts a small moon on it.
 */
object Sky {

    class Look(
        val top: Int,
        val bottom: Int,
        val sun: Int,
        /** Where the sun sits along the arc, 0 at the left end and 1 at the right. */
        val f: Float,
        val sunSize: Float,
        val scrim: Float,
        val dark: Boolean,
        /** True when this is the night sky: a moon instead of a sun. */
        val moon: Boolean = false
    ) {
        fun key(): Int = (((top * 31 + bottom) * 31 + sun) * 31 + (f * 100).toInt()) * 31 +
            sunSize.toInt()
    }

    /** The arc's control points, as fractions of the card. Apex clears the text. */
    const val ARC_X0 = 0.13f
    const val ARC_X1 = 0.87f
    const val ARC_Y = 0.34f
    const val ARC_APEX_Y = -0.02f

    /** Point on the arc at [f], 0 at the left end and 1 at the right. */
    fun arcPoint(f: Float): Pair<Float, Float> {
        val t = f.coerceIn(0f, 1f)
        val x = (1 - t) * (1 - t) * ARC_X0 + 2 * t * (1 - t) * 0.5f + t * t * ARC_X1
        val y = (1 - t) * (1 - t) * ARC_Y + 2 * t * (1 - t) * ARC_APEX_Y + t * t * ARC_Y
        return x to y
    }

    private val DAWN = Triple(0xFFEFD3AE.toInt(), 0xFFFAF3E6.toInt(), 0xFFF0A94F.toInt())
    private val MIDDAY = Triple(0xFFBFE0F2.toInt(), 0xFFFCF8EE.toInt(), 0xFFFFCE6E.toInt())
    private val SUNSET = Triple(0xFFEBA271.toInt(), 0xFFFAE3CE.toInt(), 0xFFDE6F3F.toInt())
    private val NIGHT = Triple(0xFF0A1526.toInt(), 0xFF14253F.toInt(), 0xFFDCE4F0.toInt())

    private fun lerp(a: Int, b: Int, f: Float): Int {
        val fr = f.coerceIn(0f, 1f)
        fun ch(shift: Int): Int {
            val x = (a shr shift) and 0xFF
            val y = (b shr shift) and 0xFF
            return (x + (y - x) * fr).toInt().coerceIn(0, 255)
        }
        return Color.argb(ch(24), ch(16), ch(8), ch(0))
    }

    private fun mix(a: Triple<Int, Int, Int>, b: Triple<Int, Int, Int>, f: Float) =
        Triple(lerp(a.first, b.first, f), lerp(a.second, b.second, f), lerp(a.third, b.third, f))

    /**
     * @param now hours on the same clock as [t], e.g. 14.35 for 2:21 pm.
     */
    fun forHours(now: Double, t: DayTimes?): Look {
        if (t == null) {
            return Look(DAWN.first, DAWN.second, DAWN.third, 0.2f, 0.17f, 0.10f, false)
        }
        val sunrise = t.sunrise
        val sunset = t.maghrib
        if (sunrise <= 0.0 || sunset <= sunrise) {
            return Look(NIGHT.first, NIGHT.second, NIGHT.third, 0.85f, 0.10f, 0.30f, true, true)
        }
        if (now < sunrise || now > sunset) {
            // Night: the arc stays, the moon rides it, the text turns to cream.
            val f = if (now < sunrise) 0.88f else 0.10f
            return Look(NIGHT.first, NIGHT.second, NIGHT.third, f, 0.10f, 0.30f, true, true)
        }
        val f = ((now - sunrise) / (sunset - sunrise)).toFloat().coerceIn(0f, 1f)
        val c = if (f < 0.5f) mix(DAWN, MIDDAY, f * 2f) else mix(MIDDAY, SUNSET, (f - 0.5f) * 2f)
        val scrim = if (f < 0.5f) 0.16f * (1f - f * 2f) else 0f
        return Look(c.first, c.second, c.third, f, 0.17f, scrim, false)
    }

    /**
     * Three night treatments of the next-prayer panel, all light ink on a dark
     * ground. They exist so the panel can be chosen by eye; the app uses the first
     * one until he picks.
     */
    /** The night card: flat near-black, cream ink, the gold frame drawn over the sky. */
    val NIGHT_PANEL = Look(0xFF101715.toInt(), 0xFF101715.toInt(), 0xFFD9B863.toInt(), 0.5f, 0.10f, 0f, true, true)


    /** A test's chosen sample; the app ignores it unless a sample is being rendered. */
    var override: Look? = null
}
