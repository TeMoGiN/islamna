package com.temoogin.nadi

import android.content.Context
import org.json.JSONObject

/**
 * Morning and evening adhkar, read from assets/adhkar.json.
 *
 * The text comes from the Hisn al-Muslim dataset recorded in that file's
 * "source" block and in ADHKAR-DATA.md. It is deliberately kept out of the
 * code so its provenance and its licence status stay visible.
 */
object Adhkar {

    data class Item(val text: String, val repeat: Int)

    const val KIND_MORNING = "morning"
    const val KIND_EVENING = "evening"
    const val KIND_SLEEP = "sleep"
    const val KIND_AFTER_PRAYER = "after_prayer"
    const val KIND_WAKING = "waking"
    const val KIND_JAWAMI = "jawami"
    const val KIND_PROPHETIC = "prophetic"
    const val KIND_RUQYAH = "ruqyah"

    private val cache = HashMap<String, List<Item>>()

    fun set(context: Context, kind: String): List<Item> {
        cache[kind]?.let { return it }
        val key = when (kind) {
            KIND_EVENING -> "evening"
            KIND_SLEEP -> "sleep"
            KIND_AFTER_PRAYER -> "after_prayer"
            KIND_WAKING -> "waking"
            KIND_JAWAMI -> "jawami"
            KIND_PROPHETIC -> "prophetic"
            KIND_RUQYAH -> "ruqyah"
            else -> "morning"
        }
        val items = ArrayList<Item>()
        try {
            val json = context.assets.open("adhkar.json").bufferedReader().use { it.readText() }
            val array = JSONObject(json).getJSONArray(key)
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                items.add(Item(o.getString("text"), o.optInt("repeat", 1)))
            }
        } catch (t: Throwable) {
            // A missing or unreadable asset leaves the set empty rather than
            // showing invented text.
        }
        cache[kind] = items
        return items
    }

    fun source(context: Context): JSONObject? = try {
        val json = context.assets.open("adhkar.json").bufferedReader().use { it.readText() }
        JSONObject(json).optJSONObject("source")
    } catch (t: Throwable) {
        null
    }
}
