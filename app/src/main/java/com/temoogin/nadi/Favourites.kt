package com.temoogin.nadi

import android.content.Context

/**
 * المفضلة: the verses he keeps, in the order he kept them. Stored on the phone in the
 * app's own preferences, so the backup carries them and nothing leaves the device.
 */
object Favourites {

    private const val SP = "nadi_favourites"
    private const val KEY = "verses"

    /** Every kept verse, oldest first, as surah to ayah. */
    fun list(context: Context): List<Pair<Int, Int>> {
        val raw = sp(context).getString(KEY, "") ?: return emptyList()
        val out = ArrayList<Pair<Int, Int>>()
        for (part in raw.split(",")) {
            val pieces = part.trim().split(":")
            if (pieces.size != 2) continue
            val surah = pieces[0].toIntOrNull() ?: continue
            val ayah = pieces[1].toIntOrNull() ?: continue
            if (surah > 0 && ayah > 0) out.add(surah to ayah)
        }
        return out
    }

    fun isFavourite(context: Context, surah: Int, ayah: Int): Boolean =
        list(context).contains(surah to ayah)

    /** True when the verse is kept after this call, false when it was taken out. */
    fun toggle(context: Context, surah: Int, ayah: Int): Boolean {
        val current = list(context).toMutableList()
        val kept = if (current.contains(surah to ayah)) {
            current.remove(surah to ayah)
            false
        } else {
            current.add(surah to ayah)
            true
        }
        // commit(), not apply(): the phone kills the process without warning, and a verse
        // he kept and lost is worse than a few milliseconds on save.
        sp(context).edit()
            .putString(KEY, current.joinToString(",") { "${it.first}:${it.second}" })
            .commit()
        return kept
    }

    fun remove(context: Context, surah: Int, ayah: Int) {
        if (!isFavourite(context, surah, ayah)) return
        toggle(context, surah, ayah)
    }

    private fun sp(context: Context) =
        context.getSharedPreferences(SP, Context.MODE_PRIVATE)
}
