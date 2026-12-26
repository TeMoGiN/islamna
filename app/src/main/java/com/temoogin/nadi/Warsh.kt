package com.temoogin.nadi

import android.content.Context
import android.graphics.Typeface
import org.json.JSONArray

/**
 * رواية ورش عن نافع: النص من نسخة مجمع الملك فهد الرسمية (الإصدار ٣٫٠)، مصفوف
 * سورة سورة في assets/quran-warsh، وبخط المجمع نفسه في assets/fonts.
 *
 * ترقيم الآيات مختلف عن حفص (٦٢١٤ آية بدل ٦٢٣٦)، فورش ما بيشاركش خريطة صفحات
 * مصحف حفص: بيتقرأ سورة سورة.
 */
object Warsh {

    const val AYAH_COUNT = 6214

    private val cache = HashMap<Int, List<String>>()
    private var face: Typeface? = null
    private var cacheBasm: String? = null

    /**
     * الحروف الخاصة اللي نص المجمع بيكتب بيها (U+0870/U+0872/U+0874) مش بتتشكّل
     * صح مع الكلمة على أجهزة كتير، فبنبدّلها بمكافئها «ٱ» (U+0671) قبل العرض.
     * الشكل الخاص بيضيع، والنص يبان متصل صح — وده المهم.
     */
    fun sanitize(text: String): String = text
        .replace('\u0870', '\u0671')
        .replace('\u0872', '\u0671')
        .replace('\u0874', '\u0671')

    fun ayahs(context: Context, surah: Int): List<String>? {
        cache[surah]?.let { return it }
        return try {
            val raw = context.assets.open("quran-warsh/" + String.format(java.util.Locale.ROOT, "%03d", surah) + ".json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val array = JSONArray(raw)
            val out = ArrayList<String>(array.length())
            for (i in 0 until array.length()) out.add(sanitize(array.optString(i)))
            cache[surah] = out
            out
        } catch (t: Throwable) {
            null
        }
    }

    fun ayahCount(context: Context, surah: Int): Int = ayahs(context, surah)?.size ?: 0

    /** خط المجمع: بيحمل الحروف الخاصة اللي نص ورش مكتوب بيها. */
    fun typeface(context: Context): Typeface {
        face?.let { return it }
        val loaded = try {
            Typeface.createFromAsset(context.assets, "fonts/kfgqpc_warsh.ttf")
        } catch (t: Throwable) {
            Typeface.SERIF
        }
        face = loaded
        return loaded
    }

    fun hasBasmalah(surah: Int): Boolean = surah != 9

    /** البسملة بنفس رسم النص، متقرأة من الملف مش مكتوبة بالإيد. */
    fun basmalah(context: Context): String {
        cacheBasm?.let { return it }
        val text = try {
            context.assets.open("quran-warsh/basmalah.txt")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
        } catch (t: Throwable) {
            ""
        }.let { sanitize(it) }
        cacheBasm = text
        return text
    }
}
