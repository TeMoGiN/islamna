package com.temoogin.nadi

import android.content.Context

/** Remembers the chosen place and calculation settings. Nothing leaves the device. */
class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("nadi", Context.MODE_PRIVATE)

    fun city(): City {
        val saved = sp.getString(KEY_CITY, null) ?: return Cities.default()
        return Cities.all.firstOrNull { "${it.country}|${it.name}" == saved } ?: Cities.default()
    }

    fun setCity(city: City) {
        sp.edit().putString(KEY_CITY, "${city.country}|${city.name}").apply()
    }

    fun method(): CalcMethod = CalcMethod.byId(sp.getString(KEY_METHOD, null))

    fun setMethod(method: CalcMethod) {
        sp.edit().putString(KEY_METHOD, method.id).apply()
    }

    fun hanafi(): Boolean = sp.getBoolean(KEY_HANAFI, false)

    fun setHanafi(value: Boolean) {
        sp.edit().putBoolean(KEY_HANAFI, value).apply()
    }

    // ---- adhkar: one count per dhikr, per set, per day. A new day starts from zero. ----

    fun today(): String = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        .format(java.util.Date())

    /** Minutes before the prayer to remind, 0 for no reminder. */
    fun reminderMinutes(): Int = sp.getInt(KEY_REMINDER, 10)

    fun setReminderMinutes(value: Int) {
        sp.edit().putInt(KEY_REMINDER, value).apply()
    }

    fun count(kind: String, index: Int): Int =
        sp.getInt("adhkar:${kind}:${today()}:$index", 0)

    fun setCount(kind: String, index: Int, value: Int) {
        sp.edit().putInt("adhkar:${kind}:${today()}:$index", value).apply()
    }

    /**
     * The stored counts are keyed by the entry's position in its set, so moving
     * entries - which the 100-repeat ordering does - would put a tick on the
     * wrong dhikr. Bumping LAYOUT_ADHKAR clears today's counts once, on the
     * first launch after such a change.
     */
    fun migrateAdhkarLayout() {
        if (sp.getInt(KEY_ADHKAR_LAYOUT, 1) == LAYOUT_ADHKAR) return
        val today = today()
        val edit = sp.edit()
        sp.all.keys.filter { it.startsWith("adhkar:") && it.contains(today) }.forEach { edit.remove(it) }
        edit.putInt(KEY_ADHKAR_LAYOUT, LAYOUT_ADHKAR).apply()
    }

    /** True when every dhikr in the set reached its number today. */
    fun setComplete(kind: String, targets: List<Int>): Boolean =
        targets.indices.all { count(kind, it) >= targets[it] }

    /** Clears yesterday's leftovers so the file never grows without bound. */
    fun pruneAdhkar() {
        val today = today()
        val edit = sp.edit()
        for (key in sp.all.keys) {
            if (key.startsWith("adhkar:") && !key.contains(":$today:")) edit.remove(key)
        }
        edit.apply()
    }

    // ---- per-prayer minute adjustments ----

    fun adjust(prayer: String): Int = sp.getInt("adj_$prayer", 0)

    fun setAdjust(prayer: String, minutes: Int) {
        sp.edit().putInt("adj_$prayer", minutes).apply()
    }

    // ---- prayer alert sound ----

    /** "adhan", "notify" or "silent". The bundled adhan recording is CC0. */
    fun sound(): String = sp.getString("alert_sound", SOUND_ADHAN) ?: SOUND_ADHAN

    fun setSound(value: String) {
        sp.edit().putString("alert_sound", value).apply()
    }

    // ---- theme ----

    fun hour24(): Boolean = sp.getBoolean("clock_24", false)

    fun setHour24(value: Boolean) {
        sp.edit().putBoolean("clock_24", value).apply()
    }

    fun dark(): Boolean = sp.getBoolean("dark_theme", false)

    fun setDark(value: Boolean) {
        sp.edit().putBoolean("dark_theme", value).apply()
    }

    // ---- reading size, shared by the adhkar and the Quran ----

    fun fontStep(): Int = sp.getInt("font_step", 0).coerceIn(-3, 3)

    fun setFontStep(value: Int) {
        sp.edit().putInt("font_step", value.coerceIn(-3, 3)).apply()
    }

    // ---- Quran: where the reader stopped ----

    fun lastPosition(): Pair<Int, Int>? {
        val surah = sp.getInt("quran_surah", 0)
        val ayah = sp.getInt("quran_ayah", 0)
        return if (surah > 0 && ayah > 0) surah to ayah else null
    }

    fun lastPage(): Int = sp.getInt("quran_page", 1)

    fun setLastPage(page: Int) {
        sp.edit().putInt("quran_page", page).apply()
    }

    fun setLastPosition(surah: Int, ayah: Int) {
        sp.edit().putInt("quran_surah", surah).putInt("quran_ayah", ayah).apply()
    }

    companion object {
        private const val KEY_REMINDER = "reminder_minutes"
        private const val KEY_ADHKAR_LAYOUT = "adhkar:layout"
        private const val LAYOUT_ADHKAR = 2

        private const val KEY_CITY = "city"
        private const val KEY_METHOD = "method"
        private const val KEY_HANAFI = "asr_hanafi"
        const val SOUND_ADHAN = "adhan"
        const val SOUND_NOTIFY = "notify"
        const val SOUND_SILENT = "silent"
    }
}
