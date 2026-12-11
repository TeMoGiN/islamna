package com.temoogin.nadi

import android.content.Context

/**
 * الرقية الشرعية, built from text the app already bundles rather than a new
 * source: the Quran verses come from the Tanzil text under its own terms, and
 * the duas come verbatim from the licensed adhkar dataset.
 */
object Ruqyah {

    /** Counts for the passages on the ruqyah screen, kept apart from the duas'. */
    const val KIND_QURAN = "ruqyah_quran"

    /** A Quran passage, taken from the bundled text by surah and ayah range. */
    data class Passage(val title: String, val reference: String, val surah: Int, val from: Int, val to: Int)

    val passages = listOf(
        Passage("سورة الفاتحة", "الفاتحة ١-٧", 1, 1, 7),
        Passage("آية الكرسي", "البقرة ٢٥٥", 2, 255, 255),
        Passage("آخر آيتين من سورة البقرة", "البقرة ٢٨٥-٢٨٦", 2, 285, 286),
        Passage("سورة الإخلاص", "الإخلاص ١-٤", 112, 1, 4),
        Passage("سورة الفلق", "الفلق ١-٥", 113, 1, 5),
        Passage("سورة الناس", "الناس ١-٦", 114, 1, 6)
    )

    fun text(context: Context, passage: Passage): String? {
        val ayahs = Quran.ayahs(context, passage.surah) ?: return null
        val from = (passage.from - 1).coerceAtLeast(0)
        val to = (passage.to - 1).coerceAtMost(ayahs.lastIndex)
        if (from > to) return null
        val sb = StringBuilder()
        for (i in from..to) {
            sb.append(ayahs[i])
            sb.append("  \uFD3F").append(TimeFormat.arabic(i + 1)).append("\uFD3E")
            if (i != to) sb.append(" ")
        }
        return sb.toString()
    }

    /** The ruqyah duas that exist in the licensed dataset, verbatim. */
    fun duas(context: Context): List<Adhkar.Item> = Adhkar.set(context, Adhkar.KIND_RUQYAH)
}
