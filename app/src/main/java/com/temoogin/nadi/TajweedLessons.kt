package com.temoogin.nadi

import android.content.Context
import org.json.JSONObject

/**
 * دروس التجويد: نص تعليمي قصير كتبناه للتطبيق — كل درس فكرته وحدوده وأمثلته من
 * نص المصحف اللي التطبيق شايله. مفيش نقل من كتاب، ومفيش اتصال.
 */
object TajweedLessons {

    data class Lesson(
        val id: String,
        val title: String,
        val body: String,
        val examples: List<Pair<String, String>>   // (المرجع، الكلمة/العبارة)
    )

    private var cache: List<Lesson>? = null

    fun all(context: Context): List<Lesson> {
        cache?.let { return it }
        val out = ArrayList<Lesson>(8)
        try {
            val raw = context.assets.open("content/tajweed_lessons.json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val array = JSONObject(raw).optJSONArray("lessons")
            if (array != null) {
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    val ex = ArrayList<Pair<String, String>>()
                    val list = o.optJSONArray("examples")
                    if (list != null) {
                        for (j in 0 until list.length()) {
                            val e = list.optJSONObject(j) ?: continue
                            ex.add(e.optString("ref") to e.optString("text"))
                        }
                    }
                    out.add(
                        Lesson(o.optString("id"), o.optString("title"), o.optString("body"), ex)
                    )
                }
            }
        } catch (t: Throwable) {
            // ملف ناقص: الشاشة تعرض رسالة فاضية بدل ما تقع.
        }
        cache = out
        return out
    }

    fun byId(context: Context, id: String): Lesson? = all(context).firstOrNull { it.id == id }
}
