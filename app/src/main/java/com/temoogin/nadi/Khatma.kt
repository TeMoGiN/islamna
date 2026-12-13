package com.temoogin.nadi

import android.content.Context
import org.json.JSONArray
import java.util.Calendar

/**
 * الختمات: how many khatmas he wants this month, what that costs per day, and the
 * record of the ones finished.
 *
 * A khatma is the whole mushaf, 604 pages. The month's work is the target times that,
 * and the day's share is what is left divided by the days left - which is why a missed
 * day re-splits by itself: tomorrow's share is worked out from the pages still unread
 * and the days that remain, never from a figure fixed on the first of the month.
 *
 * Progress is not typed in. The mushaf reader tells this object every page it opens,
 * so the count is what he actually read in the app.
 */
object Khatma {

    const val PAGES_PER_KHATMA = 604
    const val PAGES_PER_JUZ = 20
    private const val SP = "khatma"

    data class State(
        /** Khatmas a month. 0 means he has not chosen one yet. */
        val target: Int,
        val month: String,
        /** Pages of the mushaf opened this month, counted once each. */
        val pages: Set<Int>,
        /** Dates (yyyy-MM-dd) of the khatmas finished, oldest first. */
        val log: List<String>
    ) {
        /** False until he picks a chip or types a number, and again if he clears it. */
        val isSet: Boolean get() = target > 0
        val daysInMonth: Int get() = monthLength(month)
        val dayOfMonth: Int get() = today()
        val read: Int get() = pages.size
        val monthGoal: Int get() = target * PAGES_PER_KHATMA
        val remaining: Int get() = (monthGoal - read).coerceAtLeast(0)
        val daysLeft: Int get() = (daysInMonth - dayOfMonth + 1).coerceAtLeast(1)
        /**
         * Today's share in whole pages: what is left over the days left, rounded up so
         * the share is never a fraction and never falls short of the target.
         */
        val perDay: Int get() = if (remaining == 0) 0 else ((remaining + daysLeft - 1) / daysLeft)
        /** What the month expected by the end of yesterday. */
        val expectedSoFar: Double get() = monthGoal.toDouble() * (dayOfMonth - 1) / daysInMonth
        /** Positive when ahead of the month, negative when behind, in whole pages. */
        val ahead: Int get() {
            val diff = read - expectedSoFar
            return if (diff >= 0) kotlin.math.floor(diff).toInt()
            else -kotlin.math.ceil(-diff).toInt()
        }
        val juzDone: Int get() = read / PAGES_PER_JUZ
        val khatmasDone: Int get() = log.size
    }

    private fun sp(context: Context) = context.getSharedPreferences(SP, Context.MODE_PRIVATE)

    fun today(): Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)

    private fun monthKey(): String {
        val c = Calendar.getInstance()
        return "%04d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1)
    }

    private fun monthLength(month: String): Int {
        val parts = month.split('-')
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 12
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year); set(Calendar.MONTH, m - 1); set(Calendar.DAY_OF_MONTH, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun state(context: Context): State {
        val p = sp(context)
        val month = monthKey()
        val target = p.getInt("target", 0).coerceIn(0, 99)
        val log = readLog(p)
        if (p.getString("month", null) != month) {
            // A new month starts with nothing read; the finished khatmas stay.
            p.edit().putString("month", month).putString("pages", "[]").apply()
            return State(target, month, emptySet(), log)
        }
        return State(target, month, readPages(p), log)
    }

    /**
     * Any number he types wins: it is the target the whole calculation runs on.
     * 0 clears it, and the screen goes back to asking for a number.
     */
    fun setTarget(context: Context, khatmas: Int) {
        sp(context).edit().putInt("target", khatmas.coerceIn(0, 99)).apply()
    }

    /**
     * One page of the mushaf was opened. Called by the reader itself, so the count is
     * what he read rather than what he remembered to tick. A page counts once.
     */
    fun recordPage(context: Context, page: Int) {
        if (page < 1 || page > PAGES_PER_KHATMA) return
        val s = state(context)
        if (page in s.pages) return
        val pages = s.pages.toMutableSet().apply { add(page) }
        val log = s.log.toMutableList()
        val finished = pages.size / PAGES_PER_KHATMA
        while (log.size < finished) log.add(todayKey())
        sp(context).edit()
            .putString("pages", JSONArray(pages.sorted()).toString())
            .putString("log", JSONArray(log).toString())
            .apply()
    }

    fun todayKey(): String {
        val c = Calendar.getInstance()
        return "%04d-%02d-%02d".format(
            c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun readPages(p: android.content.SharedPreferences): Set<Int> {
        val raw = p.getString("pages", "[]") ?: "[]"
        return runCatching {
            val a = JSONArray(raw)
            (0 until a.length()).map { a.optInt(it) }.filter { it in 1..PAGES_PER_KHATMA }.toSet()
        }.getOrDefault(emptySet())
    }

    private fun readLog(p: android.content.SharedPreferences): List<String> {
        val raw = p.getString("log", "[]") ?: "[]"
        return runCatching {
            val a = JSONArray(raw)
            (0 until a.length()).mapNotNull { a.optString(it).takeIf { s -> s.isNotEmpty() } }
        }.getOrDefault(emptyList())
    }
}
