package com.temoogin.nadi

import android.content.Context
import org.json.JSONObject

/**
 * الأربعون النووية: ٤٢ حديثًا بنصها وشرح قصير لكل حديث.
 *
 * النص من مجموعة الأربعين النووية (تراث، ملك عام) ومخزّن داخل التطبيق في
 * assets/content/nawawi40.json؛ والشرح ملخص قصير من إعدادنا، مش نقل من شرح أحد.
 */
object Nawawi {

    data class Item(val n: Int, val title: String, val text: String, val sharh: String)

    private var cache: List<Item>? = null

    fun items(context: Context): List<Item> {
        cache?.let { return it }
        val out = ArrayList<Item>(42)
        try {
            val raw = context.assets.open("content/nawawi40.json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val array = JSONObject(raw).optJSONArray("hadiths")
            if (array != null) {
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    out.add(
                        Item(
                            o.optInt("n"),
                            o.optString("title"),
                            o.optString("text"),
                            o.optString("sharh")
                        )
                    )
                }
            }
        } catch (t: Throwable) {
            // ملف ناقص: الشاشة تعرض رسالة فاضية بدل ما تقع.
        }
        cache = out
        return out
    }

    fun byNumber(context: Context, n: Int): Item? = items(context).firstOrNull { it.n == n }
}
