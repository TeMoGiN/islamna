package com.temoogin.nadi

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * أذكاري: what he writes himself. The text stays on the phone in one small file, and it
 * goes into the backup with the rest of the preferences. Nothing is checked against the
 * book's adhkar: these are his words, kept apart from the transmitted text so the two are
 * never confused.
 */
object CustomAdhkar {

    private const val SP = "nadi_custom"
    private const val KEY = "items"

    fun items(context: Context): List<Adhkar.Item> {
        val raw = sp(context).getString(KEY, null) ?: return emptyList()
        val out = ArrayList<Adhkar.Item>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                val text = o.optString("text", "").trim()
                if (text.isEmpty()) continue
                out.add(Adhkar.Item(text = text, repeat = Math.max(1, o.optInt("repeat", 1))))
            }
        } catch (t: Throwable) {
            // A file we cannot read leaves the list empty; it is never half-loaded.
            return emptyList()
        }
        return out
    }

    fun add(context: Context, text: String, repeat: Int) {
        save(context, items(context) + Adhkar.Item(text.trim(), Math.max(1, repeat)))
    }

    fun update(context: Context, index: Int, text: String, repeat: Int) {
        val current = items(context).toMutableList()
        if (index !in current.indices) return
        current[index] = Adhkar.Item(text.trim(), Math.max(1, repeat))
        save(context, current)
    }

    fun remove(context: Context, index: Int) {
        val current = items(context).toMutableList()
        if (index !in current.indices) return
        current.removeAt(index)
        save(context, current)
    }

    private fun save(context: Context, list: List<Adhkar.Item>) {
        val array = JSONArray()
        for (item in list) {
            if (item.text.isBlank()) continue
            array.put(JSONObject().put("text", item.text).put("repeat", item.repeat))
        }
        // commit(), not apply(): the phone kills the process without warning, and a
        // dhikr he typed and lost is worse than a few milliseconds on save.
        sp(context).edit().putString(KEY, array.toString()).commit()
    }

    private fun sp(context: Context) =
        context.getSharedPreferences(SP, Context.MODE_PRIVATE)
}
