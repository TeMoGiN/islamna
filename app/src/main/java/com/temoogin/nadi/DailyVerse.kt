package com.temoogin.nadi

import android.content.Context
import java.util.Calendar

/**
 * آية اليوم: one verse, the same for the whole day, taken from the Quran text the app
 * already ships. Nothing is downloaded and nothing is added to the app: the verse is
 * read out of the same mushaf the reader opens, by surah and ayah.
 *
 * The day decides which verse: the day of the year modulo the list, so it walks the
 * list in order and starts again next year rather than repeating the same verse for
 * weeks the way a random pick does.
 */
object DailyVerse {

    data class Verse(val surah: Int, val ayah: Int)

    /** Verses of reassurance and rememberance, one per kind of day. */
    private val verses = listOf(
        Verse(94, 5),   // فإن مع العسر يسرا
        Verse(2, 286),  // لا يكلف الله نفسا إلا وسعها
        Verse(13, 28),  // ألا بذكر الله تطمئن القلوب
        Verse(65, 3),   // ومن يتوكل على الله فهو حسبه
        Verse(39, 53),  // لا تقنطوا من رحمة الله
        Verse(2, 152),  // فاذكروني أذكركم
        Verse(3, 139),  // ولا تهنوا ولا تحزنوا
        Verse(40, 60),  // ادعوني أستجب لكم
        Verse(2, 186),  // وإذا سألك عبادي عني فإني قريب
        Verse(93, 5),   // ولسوف يعطيك ربك فترضى
        Verse(55, 60),  // هل جزاء الإحسان إلا الإحسان
        Verse(29, 69),  // والذين جاهدوا فينا لنهدينهم سبلنا
        Verse(8, 46),   // واصبروا إن الله مع الصابرين
        Verse(3, 200),  // يا أيها الذين آمنوا اصبروا وصابروا
        Verse(16, 97),  // من عمل صالحا من ذكر أو أنثى
        Verse(7, 156),  // ورحمتي وسعت كل شيء
        Verse(12, 87),  // ولا تيأسوا من روح الله
        Verse(21, 87),  // لا إله إلا أنت سبحانك إني كنت من الظالمين
        Verse(25, 70),  // فأولئك يبدل الله سيئاتهم حسنات
        Verse(4, 110),  // ومن يعمل سوءا أو يظلم نفسه
        Verse(6, 54),   // كتب ربكم على نفسه الرحمة
        Verse(10, 62),  // ألا إن أولياء الله لا خوف عليهم
        Verse(41, 30),  // ألا تخافوا ولا تحزنوا
        Verse(9, 51),   // قل لن يصيبنا إلا ما كتب الله لنا
        Verse(57, 4),   // وهو معكم أين ما كنتم
        Verse(50, 16),  // ونحن أقرب إليه من حبل الوريد
        Verse(2, 216),  // وعسى أن تكرهوا شيئا وهو خير لكم
        Verse(67, 2),   // ليبلوكم أيكم أحسن عملا
        Verse(18, 10),  // ربنا آتنا من لدنك رحمة
        Verse(20, 114), // رب زدني علما
        Verse(28, 24),  // رب إني لما أنزلت إلي من خير فقير
        Verse(59, 22)   // هو الله الذي لا إله إلا هو
    )

    /** Today's verse, or null when the text is not available on this device. */
    fun today(context: Context): Pair<String, Verse>? {
        val verse = verses[dayOfYear() % verses.size]
        val ayahs = Quran.ayahs(context, verse.surah) ?: return null
        val text = ayahs.getOrNull(verse.ayah - 1) ?: return null
        return text to verse
    }

    private fun dayOfYear(): Int =
        Calendar.getInstance().get(Calendar.DAY_OF_YEAR) - 1
}
