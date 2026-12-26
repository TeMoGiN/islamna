package com.temoogin.nadi

import android.content.Context

/**
 * تقدم السور: how far into each surah he has read, from the pages he actually opened in
 * the mushaf. The page he leaves off at is the only thing the app has ever recorded, so
 * this reads the same record: the furthest page he reached inside each surah, measured
 * against that surah's own pages. Nothing is estimated and nothing is sent anywhere.
 */
object SurahProgress {

    private const val SP = "surah_progress"

    private fun sp(context: Context) = context.getSharedPreferences(SP, Context.MODE_PRIVATE)

    private fun key(surah: Int) = "page_$surah"

    /** Marks the surah that [page] falls in, keeping the furthest page seen. */
    fun record(context: Context, page: Int) {
        val info = pageRange(context, page) ?: return
        val (surah, _) = info
        val saved = sp(context).getInt(key(surah), 0)
        if (page > saved) sp(context).edit().putInt(key(surah), page).apply()
    }

    /** Whole percent read of [surah], 0 when he has not opened it yet. */
    fun percent(context: Context, surah: Int): Int {
        val pages = Mushaf.pages(context)
        val inSurah = pages.filter { it.firstSurah == surah || (it.lastSurah == surah && it.firstSurah < surah) }
        if (inSurah.isEmpty()) return 0
        val first = inSurah.first().number
        val last = inSurah.last().number
        val reached = sp(context).getInt(key(surah), 0)
        if (reached <= 0) return 0
        val span = (last - first + 1).coerceAtLeast(1)
        val done = (reached - first + 1).coerceIn(0, span)
        return done * 100 / span
    }

    private fun pageRange(context: Context, page: Int): Pair<Int, Int>? {
        val entry = Mushaf.pages(context).firstOrNull { it.number == page } ?: return null
        return entry.firstSurah to entry.lastSurah
    }
}
