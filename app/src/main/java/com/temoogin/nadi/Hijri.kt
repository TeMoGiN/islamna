package com.temoogin.nadi

import android.content.Context
import android.icu.text.SimpleDateFormat
import android.icu.util.TimeZone
import android.icu.util.ULocale

/**
 * Today's Hijri date, from the calendar the phone itself carries (Umm al-Qura
 * through ICU), not from arithmetic of our own. That way the date on the screen
 * agrees with what people around him see, including the month lengths that vary.
 */
object Hijri {

    private val arabic = ULocale("ar-u-ca-islamic-umalqura")

    /** "١٤ رجب ١٤٤٧ هـ" for the day that [millis] falls on, in the device's zone. */
    fun format(context: Context, millis: Long, arabicDigits: Boolean): String {
        // the calendar comes from the locale's own keyword, so the phone decides
        // which Hijri calendar it uses (Umm al-Qura on every build we have seen)
        val calendar = android.icu.util.Calendar.getInstance(
            TimeZone.getDefault(), arabic
        )
        calendar.timeInMillis = millis
        val formatter = SimpleDateFormat("d MMMM y", arabic)
        formatter.calendar = calendar
        val text = formatter.format(calendar.time)
        // ICU already prints Arabic-Indic digits for an Arabic locale; the English
        // interface wants the Latin ones back
        val digits = if (arabicDigits) toArabicDigits(text) else toLatinDigits(text)
        return "$digits هـ"
    }

    fun today(context: Context, arabicDigits: Boolean): String =
        format(context, System.currentTimeMillis(), arabicDigits)

    private fun toLatinDigits(text: String): String = buildString {
        for (ch in text) {
            append(if (ch in '\u0660'..'\u0669') ('0' + (ch - '\u0660')) else ch)
        }
    }

    private fun toArabicDigits(text: String): String = buildString {
        for (ch in text) append(if (ch in '0'..'9') ('\u0660' + (ch - '0')) else ch)
    }
}
