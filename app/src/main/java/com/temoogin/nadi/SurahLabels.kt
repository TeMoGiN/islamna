package com.temoogin.nadi

/**
 * The ayah count as the surah list writes it: «٧ آيات», «آيتان», «٢٨٦ آية».
 * One place, so every concept of the list says it the same way.
 */
object SurahLabels {

    fun ayahs(count: Int): String {
        val n = TimeFormat.arabic(count)
        return when {
            count == 1 -> "$n آية"
            count == 2 -> "آيتان"
            count in 3..10 -> "$n آيات"
            else -> "$n آية"
        }
    }
}
