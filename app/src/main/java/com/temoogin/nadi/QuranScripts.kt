package com.temoogin.nadi

/**
 * The writing styles the Quran can be read in.
 *
 * Both are the same book, ayah by ayah, with the same 114 surahs and 6,236
 * ayahs and the same per-surah counts, so the bookmark, the page position and
 * the reading size carry over unchanged when he switches: only the glyphs are
 * different.
 *
 * Uthmani is the Tanzil text the app has always shipped. IndoPak is the
 * DigitalKhatt IndoPak text from risan/quran-json, CC BY-SA 4.0, drawn in the
 * DigitalKhatt IndoPak face. QURAN-DATA.md records the source, the licence and
 * the Surah 1 mapping.
 */
object QuranScripts {

    const val UTHMANI = "uthmani"
    const val IMLAEI = "imlaei"
    const val INDOPAK = "indopak"

    val all = listOf(UTHMANI, IMLAEI, INDOPAK)

    /** The asset folder holding one JSON file per surah for this script. */
    fun dir(id: String): String = when (id) {
        INDOPAK -> "quran-indopak"
        IMLAEI -> "quran-imlaei"
        else -> "quran"
    }

    fun label(context: android.content.Context, id: String): String = when (id) {
        INDOPAK -> context.getString(R.string.script_indopak)
        IMLAEI -> context.getString(R.string.script_imlaei)
        else -> context.getString(R.string.script_uthmani)
    }

    /** The stored id; anything unknown falls back to the Uthmani text. */
    fun of(id: String?): String = if (id != null && all.contains(id)) id else UTHMANI
}
