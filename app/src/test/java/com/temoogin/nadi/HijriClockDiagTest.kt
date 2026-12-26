package com.temoogin.nadi

import android.icu.util.Calendar as IcuCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import android.os.SystemClock
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Can the ICU calendar's "now" be moved to the real clock in this environment? */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class HijriClockDiagTest {

    @Test
    fun clocks() {
        val arabic = ULocale("ar-u-ca-islamic-umalqura")
        val now = System.currentTimeMillis()
        println("SYS now=$now")
        println("BEFORE icu=${IcuCalendar.getInstance(TimeZone.getDefault(), arabic).timeInMillis} uptime=${SystemClock.uptimeMillis()}")
        val set = SystemClock.setCurrentTimeMillis(now)
        println("SET returned=$set")
        println("AFTER uptime=${SystemClock.uptimeMillis()} sys=${System.currentTimeMillis()}")
        val cal = IcuCalendar.getInstance(TimeZone.getDefault(), arabic)
        println("AFTER icu=${cal.timeInMillis}")
        println("AFTER icu month=${cal.get(IcuCalendar.MONTH)} day=${cal.get(IcuCalendar.DAY_OF_MONTH)} year=${cal.get(IcuCalendar.YEAR)} dow=${cal.get(IcuCalendar.DAY_OF_WEEK)}")
        println("HIJRI now=[${Hijri.format(RuntimeEnvironment.getApplication(), now, true)}]")
    }
}
