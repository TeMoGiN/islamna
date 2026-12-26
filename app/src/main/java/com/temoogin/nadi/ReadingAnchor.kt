package com.temoogin.nadi

import android.text.Layout

/**
 * Where the eye is on a page of scrolling text, held across a redraw that changes the type
 * size.
 *
 * The place is the first character of the line at the top of the scroll plus how far into
 * that line the scroll sits. Holding a fraction of the page's whole height instead would
 * drift: the height itself changes with the size, so the same fraction lands on different
 * words before and after a zoom.
 */
object ReadingAnchor {

    data class Place(val offset: Int, val fraction: Float)

    /** The place at [scrollY] in [layout], before the size changes. */
    fun capture(layout: Layout, scrollY: Int): Place {
        val line = layout.getLineForVertical(scrollY)
            .coerceIn(0, (layout.lineCount - 1).coerceAtLeast(0))
        val top = layout.getLineTop(line)
        val bottom = layout.getLineBottom(line)
        val fraction = if (bottom > top) {
            ((scrollY - top).toFloat() / (bottom - top)).coerceIn(0f, 1f)
        } else {
            0f
        }
        return Place(layout.getLineStart(line), fraction)
    }

    /** The scroll that puts [place] back under the eye in a redrawn [layout]. */
    fun restore(layout: Layout, place: Place): Int {
        val line = layout.getLineForOffset(place.offset.coerceIn(0, layout.text.length))
            .coerceIn(0, (layout.lineCount - 1).coerceAtLeast(0))
        val top = layout.getLineTop(line)
        val bottom = layout.getLineBottom(line)
        return (top + place.fraction * (bottom - top)).toInt()
    }
}
