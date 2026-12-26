package com.temoogin.nadi

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.TimeZone

/** Prints the real content the samples must show. Not a test of behaviour. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class SampleContentDumpTest {

    @Test fun dump() {
        val app = RuntimeEnvironment.getApplication()
        println("HIJRI=" + Hijri.today(app, true))
        val cal = java.util.Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo"))
        val t = WidgetData.timesOf(Prefs(app), Prefs(app).city(), cal, TimeZone.getTimeZone("Africa/Cairo"))
        if (t != null) {
            println("TIMES=" + listOf(t.fajr, t.dhuhr, t.asr, t.maghrib, t.isha)
                .joinToString("|") { TimeFormat.clock(it, false) })
        }
        val kahf = Quran.ayahs(app, 18)
        if (kahf != null) {
            for (i in 0 until 4) println("KAHF${i + 1}=" + kahf[i])
        }
        val cards = Adhkar.set(app, Adhkar.KIND_MORNING)
        val c = cards.firstOrNull()
        if (c != null) {
            println("ADHKAR_TITLE=" + app.getString(R.string.morning_adhkar))
            println("ADHKAR_TEXT=" + c.text.replace("\n", " "))
            println("ADHKAR_COUNT=" + c.repeat)
        }
    }
}
