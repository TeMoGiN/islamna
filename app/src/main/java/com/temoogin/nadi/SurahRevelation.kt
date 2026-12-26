package com.temoogin.nadi

/**
 * Where each surah was revealed, in surah order (1..114), for the mushaf's surah band.
 *
 * One character per surah: 1 = makkan, 0 = medinan. Taken from the table the user supplied,
 * which four independent sources agree on (tanzil metadata, quran.com, alquran.cloud,
 * English Wikipedia): 86 Makkan, 28 Medinan. 32 surahs carry a recorded classical dispute;
 * the page shows the majority reading and says nothing about the dispute.
 */
object SurahRevelation {
    private const val BITS = "100001100111011111111010111111110111111111111100011111010000000000111111111011111111111111111111100111111111101111"

    fun isMakki(surah: Int): Boolean = surah in 1..114 && BITS[surah - 1] == '1'
}
