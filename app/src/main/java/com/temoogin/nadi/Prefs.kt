package com.temoogin.nadi

import android.content.Context

/** Remembers the chosen place and calculation settings. Nothing leaves the device. */
class Prefs(context: Context) {

    private val app = context.applicationContext
    private val sp = app.getSharedPreferences("nadi", Context.MODE_PRIVATE)

    fun city(): City {
        val saved = sp.getString(KEY_CITY, null) ?: return Cities.default(app)
        return Cities.all(app).firstOrNull { "${it.country}|${it.name}" == saved }
            ?: Cities.default(app)
    }

    /** True once a place is settled, by location or by hand. */
    fun hasCity(): Boolean =
        sp.getBoolean(KEY_CITY_SET, false) || sp.getString(KEY_CITY, null) != null

    /** True when he picked the place himself: the automatic path must not overwrite it. */
    fun cityIsManual(): Boolean = sp.getBoolean(KEY_CITY_MANUAL, false)

    /** A place he chose by hand, marked so nothing automatic replaces it. */
    fun setCityManual(city: City) {
        setCity(city)
        sp.edit().putBoolean(KEY_CITY_MANUAL, true).commit()
    }

    fun setCity(city: City) {
        sp.edit()
            .putString(KEY_CITY, "${city.country}|${city.name}")
            .putBoolean(KEY_CITY_SET, true)
            .commit()
    }

    fun method(): CalcMethod = CalcMethod.byId(sp.getString(KEY_METHOD, null))

    fun setMethod(method: CalcMethod) {
        sp.edit().putString(KEY_METHOD, method.id).commit()
    }

    fun hanafi(): Boolean = sp.getBoolean(KEY_HANAFI, false)

    fun setHanafi(value: Boolean) {
        sp.edit().putBoolean(KEY_HANAFI, value).commit()
    }

    // ---- adhkar: one count per dhikr, per set, per day. A new day starts from zero. ----

    /** The device's own calendar day, in the device's own timezone (not UTC). */
    fun today(): String = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        .apply { timeZone = java.util.TimeZone.getDefault() }
        .format(java.util.Date())

    /** Minutes before the prayer to remind, 0 for no reminder. */
    fun reminderMinutes(): Int = sp.getInt(KEY_REMINDER, 10)

    fun setReminderMinutes(value: Int) {
        sp.edit().putInt(KEY_REMINDER, value).commit()
    }

    // ---- adhkar reminders: one switch and one time for each of the four ----

    fun adhkarOn(key: String): Boolean = sp.getBoolean("adhkar_on_$key", true)

    fun setAdhkarOn(key: String, value: Boolean) {
        // commit(): a switch that is lost on the next process start would put the
        // reminder back on after he turned it off.
        sp.edit().putBoolean("adhkar_on_$key", value).commit()
    }

    // ---- تخصيص الرئيسية: which blocks he keeps, and in what order ----

    fun homeHidden(id: String): Boolean = sp.getBoolean("home_hide_$id", false)

    fun setHomeHidden(id: String, hidden: Boolean) {
        sp.edit().putBoolean("home_hide_$id", hidden).apply()
    }

    fun homeOrder(): String = sp.getString("home_order", "") ?: ""

    fun setHomeOrder(order: String) {
        sp.edit().putString("home_order", order).apply()
    }

    /** الدقايق بعد الصلاة للتذكيرات المربوطة بالمواقيت (الصباح/المساء/بعد الصلاة). */
    fun adhkarOffset(key: String, def: Int): Int = sp.getInt("adhkar_off_$key", def)

    fun setAdhkarOffset(key: String, minutes: Int) {
        sp.edit().putInt("adhkar_off_$key", minutes).commit()
    }

    /** نغمة هادئة (افتراضي) أو صامت، لكل تنبيهات الأذكار. */
    fun adhkarSound(): String = sp.getString("adhkar_sound", AdhkarAlarm.SOUND_QUIET) ?: AdhkarAlarm.SOUND_QUIET

    fun setAdhkarSound(value: String) {
        sp.edit().putString("adhkar_sound", value).commit()
    }

    fun adhkarVibrate(): Boolean = sp.getBoolean("adhkar_vibrate", true)

    fun setAdhkarVibrate(value: Boolean) {
        sp.edit().putBoolean("adhkar_vibrate", value).commit()
    }

    fun adhkarHour(key: String, def: Int): Int = sp.getInt("adhkar_h_$key", def)

    fun adhkarMinute(key: String, def: Int): Int = sp.getInt("adhkar_m_$key", def)

    fun setAdhkarTime(key: String, hour: Int, minute: Int) {
        sp.edit().putInt("adhkar_h_$key", hour).putInt("adhkar_m_$key", minute).commit()
    }

    fun count(kind: String, index: Int): Int =
        sp.getInt("adhkar:${kind}:${today()}:$index", 0)

    fun setCount(kind: String, index: Int, value: Int) {
        // commit(), not apply(). A count is a few bytes, and this phone kills the
        // process without warning: an apply() that has not reached the disk yet
        // goes with it, and the counter is back at zero on the next open.
        sp.edit().putInt("adhkar:${kind}:${today()}:$index", value).commit()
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
        edit.putInt(KEY_ADHKAR_LAYOUT, LAYOUT_ADHKAR).commit()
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
        edit.commit()
    }

    // ---- per-prayer minute adjustments ----

    fun adjust(prayer: String): Int = sp.getInt("adj_$prayer", 0)

    fun setAdjust(prayer: String, minutes: Int) {
        sp.edit().putInt("adj_$prayer", minutes).commit()
    }

    // ---- per-prayer adhan on or off ----

    /** True unless he turned this prayer's adhan off. All five start on. */
    fun alarmOn(key: String): Boolean = sp.getBoolean("alarm_$key", true)

    fun setAlarmOn(key: String, on: Boolean) {
        // commit(): a switch he just moved must survive the phone killing the app.
        sp.edit().putBoolean("alarm_$key", on).commit()
    }

    /** This prayer's own alert sound; the app-wide one until he sets it here. */
    fun soundFor(key: String): String = sp.getString("sound_$key", null) ?: sound()

    fun setSoundFor(key: String, value: String) {
        sp.edit().putString("sound_$key", value).commit()
    }

    /** Minutes before this prayer; the app-wide lead until he sets one here. */
    fun remindFor(key: String): Int {
        val own = sp.getInt("remind_$key", -1)
        return if (own < 0) reminderMinutes() else own
    }

    fun setRemindFor(key: String, minutes: Int) {
        sp.edit().putInt("remind_$key", minutes).commit()
    }

    // ---- prayer alert sound ----

    /** "adhan", "notify" or "silent". The bundled adhan recording is CC0. */
    fun sound(): String = sp.getString("alert_sound", SOUND_ADHAN) ?: SOUND_ADHAN

    fun setSound(value: String) {
        sp.edit().putString("alert_sound", value).commit()
    }

    // ---- theme ----

    fun hour24(): Boolean = sp.getBoolean("clock_24", false)

    /** The app's own language, kept here so a notification can read it too: "ar" or "en". */
    fun language(): String = sp.getString("language", "ar") ?: "ar"

    fun setLanguage(value: String) {
        sp.edit().putString("language", value).apply()
    }

    fun setHour24(value: Boolean) {
        sp.edit().putBoolean("clock_24", value).commit()
    }

    /** سمة التطبيق: 0 الأخضر (الافتراضي)، 1 الفيروزي، 2 الذهبي. */
    fun accent(): Int = sp.getInt("accent_theme", 0)

    fun setAccent(value: Int) {
        sp.edit().putInt("accent_theme", value).apply()
    }

    /** الوضع الميسّر: a larger face and roomier rows, for reading without effort. */
    fun simpleMode(): Boolean = sp.getBoolean("simple_mode", false)

    fun setSimpleMode(value: Boolean) {
        sp.edit().putBoolean("simple_mode", value).apply()
    }

    /** "hafs" أو "warsh": الرواية اللي بيقرأ بيها. */
    fun riwayah(): String = sp.getString("riwayah", "hafs") ?: "hafs"

    fun setRiwayah(value: String) {
        sp.edit().putString("riwayah", value).apply()
    }

    fun tajweed(): Boolean = sp.getBoolean("tajweed_colours", false)

    fun setTajweed(value: Boolean) {
        sp.edit().putBoolean("tajweed_colours", value).apply()
    }

    fun dark(): Boolean = sp.getBoolean("dark_theme", false)

    fun setDark(value: Boolean) {
        sp.edit().putBoolean("dark_theme", value).commit()
    }

    // ---- reading size, shared by the adhkar and the Quran ----

    fun fontStep(): Int = step()

    fun setFontStep(value: Int) {
        setStep(value)
    }

    // ---- Quran: where the reader stopped ----

    // ---- the reading bookmark: one verse, replaced when he marks another ----

    fun bookmark(): Pair<Int, Int>? {
        val surah = sp.getInt(KEY_BOOKMARK_SURAH, 0)
        val ayah = sp.getInt(KEY_BOOKMARK_AYAH, 0)
        return if (surah > 0 && ayah > 0) surah to ayah else null
    }

    fun setBookmark(surah: Int, ayah: Int, page: Int = 0) {
        sp.edit()
            .putInt(KEY_BOOKMARK_SURAH, surah)
            .putInt(KEY_BOOKMARK_AYAH, ayah)
            .putInt("bookmark_page", page)
            .commit()
    }

    fun clearBookmark() {
        sp.edit()
            .remove(KEY_BOOKMARK_SURAH)
            .remove(KEY_BOOKMARK_AYAH)
            .remove("bookmark_page")
            .commit()
    }


    // ---- page marks: as many as he wants, in the order he made them ----

    /** The pages he marked, oldest first. Stored as a list of numbers, on disk. */
    fun pageMarks(): List<Int> = sp.getString(KEY_PAGE_MARKS, "")
        ?.split(',')
        ?.mapNotNull { it.trim().toIntOrNull() }
        ?.filter { it > 0 }
        ?: emptyList()

    fun isPageMarked(page: Int): Boolean = pageMarks().contains(page)

    /** Marks the page, or unmarks it when it is already marked. Returns the new state. */
    /**
     * The mark he made last — a page mark or a verse bookmark. 0 means no mark.
     *
     * The pointer alone is not enough: a mark made before this pointer existed (an
     * older version, or a page marked and then the app updated) has no pointer, and
     * reading only the pointer sent the open back to the last place. So the pointer is
     * trusted only while it still names a page that is actually marked; otherwise the
     * last page mark he made is the newest one, because the list keeps their order.
     */
    fun newestMarkPage(): Int {
        // The pointer is written the moment a mark is made — a page mark or a verse
        // bookmark — and handed back when that mark is removed, so when it is set it is
        // the truth. When it is not set the mark was made by a build that had no
        // pointer: the list keeps its order, so the last page mark is the newest one.
        val pointer = sp.getInt("mark_newest_page", 0)
        if (pointer > 0) return pointer
        return pageMarks().lastOrNull() ?: bookmarkPage()
    }

    /** The page a verse bookmark sits on, when one is set. */
    fun bookmarkPage(): Int = sp.getInt("bookmark_page", 0)

    fun setNewestMarkPage(page: Int) {
        sp.edit()
            .putInt("mark_newest_page", page)
            .putLong("mark_newest_at", System.currentTimeMillis())
            .commit()
    }

    /** The newest mark is gone: the one before it takes over, or there is none. */
    fun forgetNewestMark(page: Int) {
        if (sp.getInt("mark_newest_page", 0) != page) return
        sp.edit().putInt("mark_newest_page", pageMarks().lastOrNull() ?: 0).commit()
    }

    fun togglePageMark(page: Int): Boolean {
        val now = pageMarks().toMutableList()
        val marked = if (now.contains(page)) {
            now.remove(page)
            false
        } else {
            now.add(page)
            true
        }
        sp.edit().putString(KEY_PAGE_MARKS, now.joinToString(",")).commit()
        if (marked) setNewestMarkPage(page) else forgetNewestMark(page)
        return marked
    }

    // ---- the update download the system is running for us ----

    /** The APK the service finished downloading, and the tag it belongs to. */
    fun updateFilePath(): String? = sp.getString("update_file_path", null)

    fun updateFileTag(): String? = sp.getString("update_file_tag", null)

    fun setUpdateFile(path: String?, tag: String?) {
        sp.edit().putString("update_file_path", path).putString("update_file_tag", tag).apply()
    }

    /**
     * The update file that has already been handed to Android's installer.
     *
     * Without this the app offered the same file again on every resume: the installer's
     * window came back each time he returned to the app, and cancelling it only brought
     * it back once more. The pair is the file's path and its versionCode.
     */
    fun updateOffered(): String? = sp.getString("update_offered", null)

    /** What the last update check came back with: a version, or that it failed. */
    fun updateCheckNote(): String? = sp.getString("update_check_note", null)

    fun updateCheckAt(): Long = sp.getLong("update_check_at", 0L)

    fun setUpdateCheckNote(note: String?) {
        sp.edit()
            .putString("update_check_note", note)
            .putLong("update_check_at", System.currentTimeMillis())
            .commit()
    }

    /** Why the last install attempt did not go through, in his language. */
    fun updateLastError(): String? = sp.getString("update_last_error", null)

    fun setUpdateLastError(value: String?) {
        sp.edit().putString("update_last_error", value).commit()
    }

    fun setUpdateOffered(value: String?) {
        sp.edit().putString("update_offered", value).apply()
    }

    /** The installer session we started and have not heard the end of. */
    fun updateSessionId(): Int = sp.getInt("update_session_id", -1)

    fun setUpdateSessionId(id: Int) {
        sp.edit().putInt("update_session_id", id).apply()
    }

    fun updateDownloadId(): Long = sp.getLong("update_dl_id", 0L)

    fun updateDownloadTag(): String? = sp.getString("update_dl_tag", null)

    fun updateDownloadName(): String? = sp.getString("update_dl_name", null)

    fun setUpdateDownload(id: Long, tag: String?, name: String?) {
        sp.edit()
            .putLong("update_dl_id", id)
            .putString("update_dl_tag", tag)
            .putString("update_dl_name", name)
            .commit()
    }

    fun lastPage(): Int = sp.getInt("quran_page", 1)

    /** The page he stopped on, the first character of the line at the top of the
     *  scroll, and how far into that line. Offset -1 means nothing is saved. */
    fun placePage(): Int = sp.getInt("quran_place_page", 0)

    fun placeOffset(): Int = sp.getInt("quran_place_offset", -1)

    fun placeFraction(): Float = sp.getFloat("quran_place_frac", 0f)

    fun setReadingPlace(page: Int, offset: Int, fraction: Float) {
        // commit() for the same reason as the page: the place has to be on disk before
        // the process can go away.
        sp.edit()
            .putInt("quran_place_page", page)
            .putInt("quran_place_offset", offset)
            .putFloat("quran_place_frac", fraction)
            .commit()
    }

    fun setLastPage(page: Int) {
        // commit(), not apply(): the page has to be on disk before the process can
        // be killed, or the next open lands a page back from where he stopped.
        sp.edit().putInt("quran_page", page).commit()
    }


    /**
     * The reading size for the Quran page. It has its own range, wider than the
     * rest of the app: he asked for more steps and a bigger top end, so the page
     * goes from a small text up to a size that fills the screen.
     */
    fun quranStep(): Int = step()


    fun setQuranStep(step: Int) {
        setStep(step)
    }

    /**
     * One reading size for the whole app. The Quran page, the adhkar, the ruqyah
     * screen and the home list all read it, so a step taken on any screen is the
     * same step everywhere. Fifteen steps, −4 to +10.
     *
     * Before it was one setting there were two ranges; the larger of the two is
     * carried over the first time, so nothing he had chosen is lost.
     */
    private fun step(): Int {
        if (!sp.contains(KEY_STEP)) {
            val old = maxOf(sp.getInt("font_step", 0), sp.getInt(KEY_QURAN_STEP, 0))
            sp.edit().putInt(KEY_STEP, old).apply()
        }
        return sp.getInt(KEY_STEP, 0).coerceIn(STEP_MIN, STEP_MAX)
    }

    private fun setStep(step: Int) {
        sp.edit().putInt(KEY_STEP, step.coerceIn(STEP_MIN, STEP_MAX)).commit()
    }

    /** Which writing style the Quran is read in. Uthmani until he picks another. */
    fun welcomeDone(): Boolean = sp.getBoolean(KEY_WELCOME_DONE, false)

    fun setWelcomeDone(value: Boolean) {
        sp.edit().putBoolean(KEY_WELCOME_DONE, value).commit()
    }

    fun quranScript(): String = QuranScripts.of(sp.getString(KEY_QURAN_SCRIPT, null))

    fun setQuranScript(id: String) {
        sp.edit().putString(KEY_QURAN_SCRIPT, QuranScripts.of(id)).commit()
    }

    /** Which adhan recording plays. The bundled one until he picks another. */
    fun adhanSound(): String = sp.getString(KEY_ADHAN_SOUND, AdhanSounds.BUNDLED)
        ?: AdhanSounds.BUNDLED

    fun setAdhanSound(id: String) {
        sp.edit().putString(KEY_ADHAN_SOUND, id).commit()
    }

    /** The last time a prayer's alert was shown, so a second one cannot repeat it. */
    fun lastAlert(key: String): Long = sp.getLong("alert_at_" + key, 0L)

    fun setLastAlert(key: String, at: Long) {
        sp.edit().putLong("alert_at_" + key, at).apply()
    }

    /**
     * When the silent update check last completed, in epoch milliseconds. Zero
     * means never, so the first launch after installing checks once.
     */
    fun lastKhatmaReminder(): String? = sp.getString("khatma_reminder_day", null)

    fun setLastKhatmaReminder(day: String) {
        sp.edit().putString("khatma_reminder_day", day).apply()
    }

    fun kahfReadDay(): String? = sp.getString("kahf_read_day", null)

    fun setKahfReadDay(day: String) {
        sp.edit().putString("kahf_read_day", day).apply()
    }

    fun lastUpdateCheck(): Long = sp.getLong(KEY_UPDATE_CHECK, 0L)

    fun setLastUpdateCheck(at: Long) {
        sp.edit().putLong(KEY_UPDATE_CHECK, at).apply()
    }

    /** Which Quran face the reading text is drawn in. Amiri until he picks another. */
    fun quranFont(): String = QuranFonts.of(sp.getString(KEY_QURAN_FONT, null))

    fun setQuranFont(id: String) {
        sp.edit().putString(KEY_QURAN_FONT, QuranFonts.of(id)).commit()
    }

    companion object {
        /** The ends of the reading-size range, shared by every screen that zooms. */
        const val STEP_MIN = -4
        const val STEP_MAX = 10

        private const val KEY_REMINDER = "reminder_minutes"
        private const val KEY_PAGE_MARKS = "page_marks"
        private const val KEY_BOOKMARK_SURAH = "bookmark_surah"
        private const val KEY_BOOKMARK_AYAH = "bookmark_ayah"
        private const val KEY_ADHKAR_LAYOUT = "adhkar:layout"
        private const val LAYOUT_ADHKAR = 5

        private const val KEY_QURAN_FONT = "quran_font"
        private const val KEY_QURAN_STEP = "quran_step"
        private const val KEY_STEP = "reading_step"
        private const val KEY_UPDATE_CHECK = "update_checked_at"
        private const val KEY_ADHAN_SOUND = "adhan_sound"
        private const val KEY_QURAN_SCRIPT = "quran_script"
        private const val KEY_WELCOME_DONE = "welcome_done"
        private const val KEY_CITY = "city"
        private const val KEY_CITY_SET = "city_set"
        private const val KEY_CITY_MANUAL = "city_manual"
        private const val KEY_METHOD = "method"
        private const val KEY_HANAFI = "asr_hanafi"
        const val SOUND_ADHAN = "adhan"
        const val SOUND_NOTIFY = "notify"
        const val SOUND_SILENT = "silent"
    }
}
