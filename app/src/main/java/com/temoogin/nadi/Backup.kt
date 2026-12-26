package com.temoogin.nadi

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * نسخة احتياطية: the app's own progress, out to a file and back.
 *
 * Everything the app remembers lives in its private preference files — the prayer log,
 * the khatma, the wird, the surah progress, the tasbih, and the settings. This walks
 * those files and writes their values with a type tag, so a restore puts back exactly
 * what was there. Nothing leaves the phone unless he picks a file himself.
 */
object Backup {

    const val FORMAT = 1

    fun export(context: Context): String {
        val root = JSONObject()
        root.put("app", "islamna")
        root.put("format", FORMAT)
        root.put("saved", System.currentTimeMillis())
        val prefs = JSONObject()
        for ((name, values) in allPrefs(context)) prefs.put(name, encode(values))
        root.put("prefs", prefs)
        return root.toString(1)
    }

    /**
     * The format number the file was written with, or null when the text is not one of
     * our backups at all. A file from a newer build is refused rather than half-read.
     */
    fun formatOf(text: String): Int? = try {
        val root = JSONObject(text)
        if (root.optString("app") != "islamna") null else root.optInt("format", 0)
    } catch (t: Throwable) {
        null
    }

    /** Puts the file's values back. Returns how many preferences were written. */
    fun restore(context: Context, text: String): Int {
        val root = JSONObject(text)
        if (root.optString("app") != "islamna") return 0
        val prefs = root.optJSONObject("prefs") ?: return 0
        var written = 0
        for (name in prefs.keys()) {
            val encoded = prefs.optJSONObject(name) ?: continue
            val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
            editor.clear()
            for (key in encoded.keys()) {
                val item = encoded.optJSONObject(key) ?: continue
                when (item.optString("t")) {
                    "b" -> editor.putBoolean(key, item.optBoolean("v"))
                    "i" -> editor.putInt(key, item.optInt("v"))
                    "l" -> editor.putLong(key, item.optLong("v"))
                    "f" -> editor.putFloat(key, item.optDouble("v").toFloat())
                    "s" -> editor.putString(key, item.optString("v"))
                    "set" -> {
                        val array = item.optJSONArray("v") ?: JSONArray()
                        val set = LinkedHashSet<String>()
                        for (i in 0 until array.length()) set.add(array.optString(i))
                        editor.putStringSet(key, set)
                    }
                }
            }
            editor.apply()
            written++
        }
        return written
    }

    /** The names of the app's own preference files, without the system's. */
    private fun prefsDir(context: Context): File = File(context.applicationInfo.dataDir, "shared_prefs")

    private fun allPrefs(context: Context): Map<String, Map<String, *>> {
        val out = LinkedHashMap<String, Map<String, *>>()
        val dir = prefsDir(context)
        val files = dir.listFiles() ?: return out
        for (file in files) {
            if (!file.name.endsWith(".xml")) continue
            val name = file.name.removeSuffix(".xml")
            try {
                out[name] = context.getSharedPreferences(name, Context.MODE_PRIVATE).all
            } catch (t: Throwable) {
                // A file the system owns and we cannot read is simply not backed up.
            }
        }
        return out
    }

    private fun encode(values: Map<String, *>): JSONObject {
        val json = JSONObject()
        for ((key, value) in values) {
            val item = JSONObject()
            when (value) {
                is Boolean -> { item.put("t", "b"); item.put("v", value) }
                is Int -> { item.put("t", "i"); item.put("v", value) }
                is Long -> { item.put("t", "l"); item.put("v", value) }
                is Float -> { item.put("t", "f"); item.put("v", value.toDouble()) }
                is String -> { item.put("t", "s"); item.put("v", value) }
                is Set<*> -> {
                    val array = JSONArray()
                    for (entry in value) array.put(entry.toString())
                    item.put("t", "set")
                    item.put("v", array)
                }
                else -> continue
            }
            json.put(key, item)
        }
        return json
    }
}
