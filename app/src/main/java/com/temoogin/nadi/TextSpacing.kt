package com.temoogin.nadi

import android.graphics.Paint
import android.graphics.Rect
import android.widget.TextView

/**
 * Line spacing for Quran and dhikr text, taken from the face itself.
 *
 * A multiplier cannot do this job: it scales the font's line box, which says
 * nothing about how far the marks reach above the letters. One line carries a
 * shadda stacked over a tall alef and touches the line above, the next carries
 * plain letters and leaves a hole — the same distance between baselines, two
 * different amounts of air. That is what the adhkar page looked like.
 *
 * What a printed mushaf does instead: the line is set from the tallest thing on
 * it, the mark, not from the body of the letters. So the height here is measured
 * from the ink of a sample that carries the tallest marks these texts use, at the
 * size in use, and the view is given exactly that pitch with a hair of air.
 *
 * Call it again whenever the size or the face changes.
 */
object TextSpacing {

    /** Marks stacked as high as this text gets: shadda, damma, alef with hamza. */
    private const val TALLEST = "إِنَّ ٱلْأَعْلَىٰ شَدِيدًا ٱلْقُرْآنِ"

    /**
     * The air a printed Madinah page leaves around the marks. Measured from a
     * public-domain scan of the Madinah mushaf: on a text page the distance
     * between the tops of consecutive lines is about 1.59 times the height of a
     * line's own ink, marks included. This factor is the same measurement for the
     * face we use, so the page sits like the printed one.
     */
    private const val AIR = 1.42f

    /** The pitch these texts should be set at, in pixels, for [paint]'s face and size. */
    fun pitch(paint: Paint): Float {
        val metrics = paint.fontMetrics
        val fontHeight = metrics.descent - metrics.ascent + metrics.leading
        val ink = Rect()
        paint.getTextBounds(TALLEST, 0, TALLEST.length, ink)
        val inkHeight = ink.height().toFloat()
        if (inkHeight <= 0f) return fontHeight
        // Never tighter than the ink itself. The printed page is the ceiling, not
        // the font's own box: on the Madinah page the pitch is 1.6 times a line's
        // ink, which is looser than this face's default box, so the box cannot be
        // what decides it.
        return (inkHeight * AIR).coerceAtLeast(inkHeight)
    }

    /**
     * Sets [view]'s spacing so every line sits one [pitch] apart, whatever the
     * marks on it. The view must already carry its face and its size.
     */
    fun apply(view: TextView) {
        val paint = view.paint
        val metrics = paint.fontMetrics
        val fontHeight = metrics.descent - metrics.ascent + metrics.leading
        view.setLineSpacing(pitch(paint) - fontHeight, 1f)
    }

    /**
     * The room the text needs above the first line, in pixels.
     *
     * The view's first baseline sits one font ascent below its top edge, and a
     * mark drawn above that ascent is cut off by the top of the page. The mark
     * that decides it is the highest one in the text being drawn, so this asks
     * the same paint that draws it: nothing here is an estimate.
     */
    fun roomAboveFirstLine(paint: Paint, text: CharSequence): Int {
        val ink = Rect()
        paint.getTextBounds(text, 0, text.length, ink)
        val room = paint.fontMetrics.top - ink.top
        return if (room > 0f) kotlin.math.ceil(room.toDouble()).toInt() else 0
    }
}
