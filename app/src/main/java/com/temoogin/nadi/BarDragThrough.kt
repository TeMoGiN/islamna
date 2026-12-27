package com.temoogin.nadi

import android.content.Context
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.ListView
import kotlin.math.abs

/**
 * الشريط السفلي: the strip is an overlay on top of the page, so a finger that starts
 * its drag on the strip moved nothing at all — the strip's rows are clickable, and
 * there is nothing scrollable inside them to take the drag. On a page that only
 * overflows the screen by a few dozen dp — صفحة الصلاة is the worst case, 21dp at a
 * 360x726dp screen — that reads as the page being stuck: the drag does nothing, or
 * moves the page a hair and stops at its end.
 *
 * This wrapper keeps every tap and every horizontal gesture on the strip exactly as it
 * was, and hands a vertical drag to the page's own scrolling container.
 */
class BarDragThrough(context: Context, private val target: View?) : FrameLayout(context) {

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downY = 0f
    private var lastY = 0f
    private var dragging = false

    /** Takes the drag over once it passes the slop, and moves the page by the same pixels. */
    private fun track(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downY = event.y
                lastY = event.y
                dragging = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging) {
                    if (abs(event.y - downY) <= slop) return false
                    dragging = true
                    // The first move of the drag counts from where the finger went down,
                    // so the page does not lose the slop distance.
                    lastY = downY
                }
                val dy = (lastY - event.y).toInt()
                lastY = event.y
                val scroller = target ?: return dragging
                if (dy == 0) return dragging
                // No canScrollVertically gate: the container clamps at its own ends, and
                // a gate that is wrong leaves the page stuck exactly as before.
                if (scroller is ListView) scroller.scrollListBy(dy) else scroller.scrollBy(0, dy)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dragging = false
        }
        return dragging
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = track(ev)

    override fun onTouchEvent(event: MotionEvent): Boolean {
        track(event)
        return true
    }
}
