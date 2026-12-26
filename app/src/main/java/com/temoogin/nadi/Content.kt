package com.temoogin.nadi

import android.content.Context
import org.json.JSONObject

/**
 * المحتوى: one door between the screens and whatever text sits behind them.
 *
 * The screens talk to this interface only, so the day the licensed files arrive the
 * whole change is a new implementation of [Content.Source] — no screen, no layout and
 * no navigation moves. Today the only implementation reads a bundled sample file whose
 * own text says it is a sample.
 */
object Content {

    data class Verse(val surah: Int, val ayah: Int)
    data class Topic(val id: String, val title: String, val verses: List<Verse>)
    data class Tafsir(val verse: Verse, val text: String)

    interface Source {
        /** True while the topic index is still the sample rather than ours. */
        val topicsAreSample: Boolean
        /** True while the tafsir text is our own sample rather than a licensed source. */
        val tafsirIsSample: Boolean
        fun topics(context: Context): List<Topic>
        fun tafsir(context: Context, verse: Verse): Tafsir?
    }

    /** Reads assets/content/sample_content.json. Replace this object, keep the screens. */
    object SampleSource : Source {
        override val topicsAreSample = true
        override val tafsirIsSample = true

        private fun root(context: Context): JSONObject? = try {
            val text = context.assets.open("content/sample_content.json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            JSONObject(text)
        } catch (t: Throwable) {
            null
        }

        override fun topics(context: Context): List<Topic> {
            val json = root(context) ?: return emptyList()
            val array = json.optJSONArray("topics") ?: return emptyList()
            val out = ArrayList<Topic>(array.length())
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val verses = ArrayList<Verse>()
                val list = item.optJSONArray("verses")
                if (list != null) {
                    for (j in 0 until list.length()) {
                        val v = list.optJSONObject(j) ?: continue
                        verses.add(Verse(v.optInt("surah"), v.optInt("ayah")))
                    }
                }
                out.add(Topic(item.optString("id"), item.optString("title"), verses))
            }
            return out
        }

        override fun tafsir(context: Context, verse: Verse): Tafsir? {
            val json = root(context) ?: return null
            val array = json.optJSONArray("tafsir") ?: return null
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                if (item.optInt("surah") == verse.surah && item.optInt("ayah") == verse.ayah) {
                    return Tafsir(verse, item.optString("text"))
                }
            }
            return null
        }
    }

    /**
     * Our own topic index: a topic name and the surah and ayah numbers it points at,
     * written by us, with no prose taken from anyone. The verse text is the Tanzil
     * mushaf the app already carries, so an index of references needs no licence and
     * adds no size to the app.
     */
    object IndexSource : Source {
        override val topicsAreSample = false
        override val tafsirIsSample = true

        override fun topics(context: Context): List<Topic> {
            val json = read(context, "content/topics_index.json") ?: return SampleSource.topics(context)
            val array = json.optJSONArray("topics") ?: return emptyList()
            val out = ArrayList<Topic>(array.length())
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val verses = ArrayList<Verse>()
                val list = item.optJSONArray("verses")
                if (list != null) {
                    for (j in 0 until list.length()) {
                        val v = list.optJSONObject(j) ?: continue
                        verses.add(Verse(v.optInt("surah"), v.optInt("ayah")))
                    }
                }
                out.add(Topic(item.optString("id"), item.optString("title"), verses))
            }
            return out
        }

        override fun tafsir(context: Context, verse: Verse): Tafsir? =
            SampleSource.tafsir(context, verse)
    }

    private fun read(context: Context, path: String): JSONObject? = try {
        val text = context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
        JSONObject(text)
    } catch (t: Throwable) {
        null
    }

    /** The source the screens use. One line changes when the real files land. */
    fun source(): Source = IndexSource
}
