package com.temoogin.nadi

import android.content.Context

/** تفضيلات الاستماع: القارئ المختار، وآخر موضع سماع، والتكرار. */
class ListenPrefs(context: Context) {

    private val prefs = context.getSharedPreferences("nadi", Context.MODE_PRIVATE)

    fun reciterId(): String {
        val saved = prefs.getString("listen_reciter", null) ?: return Reciters.all.first().id
        // A reciter that changed id keeps his choice; the new id is written once.
        val current = Reciters.byId(saved).id
        if (current != saved) prefs.edit().putString("listen_reciter", current).apply()
        return current
    }
    fun setReciterId(id: String) = prefs.edit().putString("listen_reciter", id).apply()

    fun lastSurah(): Int = prefs.getInt("listen_surah", 1).coerceIn(1, 114)
    fun lastAyah(): Int = prefs.getInt("listen_ayah", 1).coerceAtLeast(1)
    fun setLast(surah: Int, ayah: Int) = prefs.edit().putInt("listen_surah", surah).putInt("listen_ayah", ayah).apply()

    fun repeat(): Boolean = prefs.getBoolean("listen_repeat", false)
    fun setRepeat(on: Boolean) = prefs.edit().putBoolean("listen_repeat", on).apply()

    fun replacedCleared(): Boolean = prefs.getBoolean("audio_replaced_cleared", false)

    fun setReplacedCleared() = prefs.edit().putBoolean("audio_replaced_cleared", true).apply()
}
