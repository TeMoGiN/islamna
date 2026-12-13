package com.temoogin.nadi

import android.content.Context
import org.json.JSONObject

/** The 604-page Madinah division, generated from Tanzil's page and juz metadata. */
object Mushaf {

    data class Page(
        val number: Int,
        val juz: Int,
        val surahNames: List<String>,
        val firstSurah: Int,
        val firstAyah: Int,
        val lastSurah: Int,
        val lastAyah: Int
    )

    private var pages: List<Page>? = null
    private var error: String? = null

    fun pages(context: Context): List<Page> {
        pages?.let { return it }
        return try {
            val text = context.assets.open("quran-pages.json").bufferedReader().use { it.readText() }
            val array = JSONObject(text).getJSONArray("pages")
            val out = ArrayList<Page>(array.length())
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                val names = ArrayList<String>()
                val s = o.getJSONArray("surahs")
                for (j in 0 until s.length()) names.add(s.getJSONObject(j).getString("name"))
                val first = o.getJSONArray("first")
                val last = o.getJSONArray("last")
                out.add(
                    Page(
                        number = o.getInt("p"),
                        juz = o.getInt("juz"),
                        surahNames = names,
                        firstSurah = first.getInt(0),
                        firstAyah = first.getInt(1),
                        lastSurah = last.getInt(0),
                        lastAyah = last.getInt(1)
                    )
                )
            }
            error = null
            pages = out
            out
        } catch (t: Throwable) {
            error = t.javaClass.simpleName + ": " + (t.message ?: "")
            pages = emptyList()
            emptyList()
        }
    }

    fun error(): String? = error

    /** The page a given surah and ayah falls on. */
    /** True when the printed page carries any part of this surah. */
    fun hasSurah(context: Context, page: Int, surah: Int): Boolean {
        val p = pages(context).firstOrNull { it.number == page } ?: return false
        return surah in p.firstSurah..p.lastSurah
    }

    fun pageOf(context: Context, surah: Int, ayah: Int): Int {
        for (p in pages(context)) {
            val afterStart = p.firstSurah < surah || (p.firstSurah == surah && p.firstAyah <= ayah)
            val beforeEnd = p.lastSurah > surah || (p.lastSurah == surah && p.lastAyah >= ayah)
            if (afterStart && beforeEnd) return p.number
        }
        return 1
    }
}
