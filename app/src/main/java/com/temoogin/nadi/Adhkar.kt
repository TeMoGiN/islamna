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

    /**
     * One card. [note] is the book's own note for the dhikr, shown under the
     * card instead of inside the words; [prayers] is empty for a dhikr said after any
     * prayer and names the one prayer a dhikr belongs to when the book ties it to one.
     */
    data class Item(
        val text: String,
        val repeat: Int,
        val note: String = "",
        val prayers: List<String> = emptyList(),
        /** The virtue the dhikr carries, or empty when none is established for it. */
        val fadl: String = ""
    )

    const val KIND_MORNING = "morning"
    const val KIND_EVENING = "evening"
    const val KIND_SLEEP = "sleep"
    const val KIND_AFTER_PRAYER = "after_prayer"
    const val KIND_WAKING = "waking"
    const val KIND_JAWAMI = "jawami"
    const val KIND_PROPHETIC = "prophetic"
    const val KIND_RUQYAH = "ruqyah"

    /** أذكاري: what he writes himself, read in the same screen as the book's adhkar. */
    const val KIND_CUSTOM = "custom"

    private val cache = HashMap<String, List<Item>>()

    /**
     * The cards of one set. [prayer] is only read for the after-prayer section, where
     * the two adhkar the book ties to a particular prayer appear only after that one;
     * every other card appears after all five. Left null, the prayer is the one the
     * app's own times say has just passed.
     */
    fun set(context: Context, kind: String, prayer: String? = null): List<Item> {
        // أذكاري changes whenever he edits it, so it is read fresh and never cached.
        if (kind == KIND_CUSTOM) return CustomAdhkar.items(context)
        val passed = if (kind == KIND_AFTER_PRAYER) (prayer ?: LastPrayer.key(context)) else ""
        val cacheKey = kind + "|" + passed
        cache[cacheKey]?.let { return it }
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
            val fadl = fadlOf(context, key)
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                items.add(
                    Item(
                        text = o.getString("text"),
                        repeat = o.optInt("repeat", 1),
                        note = o.optString("note", ""),
                        prayers = o.optJSONArray("prayers")?.let { a ->
                            (0 until a.length()).map { a.getString(it) }
                        } ?: emptyList(),
                        fadl = fadl[i] ?: ""
                    )
                )
            }
        } catch (t: Throwable) {
            // A missing or unreadable asset leaves the set empty rather than
            // showing invented text.
        }
        val shown = if (kind != KIND_AFTER_PRAYER) items
        else if (passed.isEmpty()) items.filter { it.prayers.isEmpty() }
        else items.filter { it.prayers.isEmpty() || it.prayers.contains(passed) }
        cache[cacheKey] = shown
        return shown
    }

    /**
     * The virtues, by the position of the dhikr in its set, from assets/adhkar_fadl.json.
     *
     * Kept out of the generated adhkar file on purpose: that file is rebuilt from the
     * dataset, and a virtue is a researched statement about the dhikr, recorded with
     * its sources in ADHKAR-FADL.md, not a field of the dataset.
     */
    private fun fadlOf(context: Context, key: String): Map<Int, String> {
        return try {
            val json = context.assets.open("adhkar_fadl.json").bufferedReader().use { it.readText() }
            val set = JSONObject(json).optJSONObject(key) ?: return emptyMap()
            val out = HashMap<Int, String>()
            for (name in set.keys()) {
                val text = set.optString(name, "").trim()
                val at = name.toIntOrNull()
                if (text.isNotEmpty() && at != null) out[at] = text
            }
            out
        } catch (t: Throwable) {
            emptyMap()
        }
    }

    fun source(context: Context): JSONObject? = try {
        val json = context.assets.open("adhkar.json").bufferedReader().use { it.readText() }
        JSONObject(json).optJSONObject("source")
    } catch (t: Throwable) {
        null
    }
}
