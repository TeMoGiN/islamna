package com.temoogin.nadi

import android.icu.util.Calendar as IcuCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale

/**
 * العدّ لرمضان: how many days are left until the first of Ramadan, from the same
 * Umm al-Qura calendar the date line under the heading already uses, so the two never
 * disagree. Nothing is downloaded: the phone's own calendar carries the answer.
 */
object Ramadan {

    private val arabic = ULocale("ar-u-ca-islamic-umalqura")

    /** Days until 1 Ramadan, counting today as zero when it is the first day. */
    fun daysUntil(): Int? {
        val calendar = IcuCalendar.getInstance(TimeZone.getDefault(), arabic)
        val now = System.currentTimeMillis()
        for (day in 0..400) {
            calendar.timeInMillis = now + day * 86_400_000L
            val month = calendar.get(IcuCalendar.MONTH)
            val date = calendar.get(IcuCalendar.DAY_OF_MONTH)
            if (month == 8 && date == 1) return day
        }
        return null
    }
}
