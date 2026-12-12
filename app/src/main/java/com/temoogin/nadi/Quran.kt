package com.temoogin.nadi

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * The Quran text, read from assets/quran-index.json and one small asset per
 * surah under assets/quran/.
 *
 * The text is the Tanzil Uthmani text; its terms and provenance are recorded in
 * the index's "source" block and in QURAN-DATA.md.
 *
 * Splitting it this way is deliberate: parsing the whole 1.35 MB text in one go
 * was enough to fail on a phone, and a failure there left a blank screen. Each
 * surah now parses on its own, at most about 100 KB, and any failure is reported
 * to the screen instead of being swallowed.
 */
object Quran {

    data class SurahInfo(val number: Int, val name: String, val ayahCount: Int)

    private var index: List<SurahInfo>? = null
    private var indexError: String? = null

    /** Surah names and lengths only. Small, and enough to draw the list. */
    fun index(context: Context): List<SurahInfo> {
        index?.let { return it }
        return try {
            val text = context.assets.open("quran-index.json").bufferedReader().use { it.readText() }
            val array = JSONObject(text).getJSONArray("surahs")
            val out = ArrayList<SurahInfo>(array.length())
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                out.add(SurahInfo(o.getInt("n"), o.getString("name"), o.getInt("count")))
                basmalahFlag[o.getInt("n")] = o.optBoolean("basmalah", false)
            }
            indexError = null
            index = out
            out
        } catch (t: Throwable) {
            indexError = t.javaClass.simpleName + ": " + (t.message ?: "")
            index = emptyList()
            emptyList()
        }
    }

    /** Why the index could not be read, for the screen to show. Null when it worked. */
    fun indexError(): String? = indexError

    /**
     * The Tanzil text we downloaded prefixes the basmalah to ayah 1 of every
     * surah except الفاتحة (where it is ayah 1) and التوبة (which has none).
     * The generator splits it off and records the flag in the index, so the
     * screens show it on its own line and never inside the verse.
     */
    private val basmalahFlag = HashMap<Int, Boolean>()

    /** True when this surah opens with a basmalah that is not itself an ayah. */
    /**
     * Whether this surah carries a basmala above its first ayah. The flag is read from
     * the index, so the index is loaded here if nothing has loaded it yet: opening the
     * mushaf on a cold start used to hide the basmala until the surah list was opened.
     */
    fun hasBasmalah(context: android.content.Context, surah: Int): Boolean {
        if (basmalahFlag.isEmpty()) index(context)
        return basmalahFlag[surah] ?: false
    }

    /** One surah's ayahs, parsed alone. Returns null and sets [lastError] on failure. */
    fun ayahs(context: Context, surah: Int): List<String>? {
        val chosen = QuranScripts.of(Prefs(context).quranScript())
        // The chosen script first, then the Uthmani text: a script that is
        // missing from the build can never leave a page blank.
        for (script in listOf(chosen, QuranScripts.UTHMANI).distinct()) {
            try {
                val name = String.format(
                    java.util.Locale.US, "%s/%03d.json", QuranScripts.dir(script), surah
                )
                val text = context.assets.open(name).bufferedReader().use { it.readText() }
                val array = JSONArray(text)
                val out = ArrayList<String>(array.length())
                for (i in 0 until array.length()) out.add(array.getString(i))
                lastError = null
                return out
            } catch (t: Throwable) {
                lastError = t.javaClass.simpleName + ": " + (t.message ?: "")
            }
        }
        return null
    }

    var lastError: String? = null
        private set
}
