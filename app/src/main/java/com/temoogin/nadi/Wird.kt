package com.temoogin.nadi

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * الورد اليومي: a daily target in pages (or juz), what he has read today, and a
 * simple streak. Everything is on the device, in its own file, and it rolls over
 * by itself when the date changes.
 *
 * A page counts the first time he opens it that day: opening it again, changing
 * the face or marking it does not count twice, and jumping back to a page he
 * already read today does not inflate the number.
 */
object Wird {

    /** The Madinah division: 604 pages over 30 juz. */
    const val PAGES_PER_JUZ = 20

    const val TARGET_OFF = 0

    private const val FILE = "wird"
    private const val KEY_TARGET = "target_pages"
    private const val KEY_DAY = "day"
    private const val KEY_PAGES = "pages_today"
    private const val KEY_STREAK = "streak"
    private const val KEY_LAST_DONE = "last_done"
    private const val KEY_DONE_SHOWN = "done_shown"

    data class Status(val target: Int, val read: Int, val streak: Int, val doneToday: Boolean)

    private fun sp(context: Context) =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date())

    private fun yesterday(): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun target(context: Context): Int = sp(context).getInt(KEY_TARGET, TARGET_OFF)

    fun setTarget(context: Context, pages: Int) {
        sp(context).edit().putInt(KEY_TARGET, pages.coerceAtLeast(0)).commit()
    }

    private fun pagesToday(context: Context, day: String): List<Int> {
        val s = sp(context)
        if (s.getString(KEY_DAY, "") != day) return emptyList()
        return s.getString(KEY_PAGES, "")
            ?.split(',')
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.filter { it > 0 }
            ?: emptyList()
    }

    fun readToday(context: Context, day: String = today()): Int = pagesToday(context, day).size

    fun streak(context: Context): Int = sp(context).getInt(KEY_STREAK, 0)

    /** Records a page he is reading. Returns the status after it. */
    fun record(context: Context, page: Int, day: String = today()): Status {
        val s = sp(context)
        val stored = if (s.getString(KEY_DAY, "") == day) pagesToday(context, day) else emptyList()
        val pages = stored.toMutableList()
        if (page in 1..604 && !pages.contains(page)) pages.add(page)
        s.edit()
            .putString(KEY_DAY, day)
            .putString(KEY_PAGES, pages.joinToString(","))
            .commit()
        val target = target(context)
        if (target > 0 && pages.size >= target && s.getString(KEY_LAST_DONE, "") != day) {
            // Today is done: the streak grows only from yesterday's, so a missed
            // day starts it again at one.
            val grown = if (s.getString(KEY_LAST_DONE, "") == yesterday()) streak(context) + 1 else 1
            s.edit().putInt(KEY_STREAK, grown).putString(KEY_LAST_DONE, day).commit()
        }
        return status(context, day)
    }

    /**
     * True the first time it is asked on the day the target was reached, false
     * after that: the completion message shows once and does not come back until
     * tomorrow's wird is finished.
     */
    fun announceOnce(context: Context, day: String = today()): Boolean {
        val s = sp(context)
        if (s.getString(KEY_DONE_SHOWN, "") == day) return false
        s.edit().putString(KEY_DONE_SHOWN, day).commit()
        return true
    }

    fun status(context: Context, day: String = today()): Status {
        val target = target(context)
        val read = readToday(context, day)
        return Status(
            target = target,
            read = read,
            streak = streak(context),
            doneToday = target > 0 && read >= target
        )
    }
}
