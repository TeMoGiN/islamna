package com.temoogin.nadi

import android.content.res.ColorStateList
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * سجل الصلاة: his own log, a week at a glance and the month's line, with today's five
 * prayers, their times and the mark each one carries. Everything here is read from the
 * log on the phone; nothing leaves it.
 */
class PrayerLogActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        Accent.apply(this)
        setContentView(R.layout.activity_prayer_log)
        BottomNav.attach(this, BottomNav.PRAYER)
        paint()
    }

    override fun onResume() {
        super.onResume()
        paint()
    }

    private fun paint() {
        val city = prefs.city()
        val tz = TimeZone.getTimeZone(city.timeZone)
        val now = System.currentTimeMillis()
        val midnight = Calendar.getInstance(tz).apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        findViewById<TextView>(R.id.plHijri).text = Hijri.today(this, arabicDigits = true)
        findViewById<TextView>(R.id.plDate).text = dateWords(Date(now))

        // The five rows carry today's own times and today's own marks.
        val times = WidgetData.timesOf(prefs, city, midnight, tz)
        if (times != null) {
            val clock = listOf(times.fajr, times.dhuhr, times.asr, times.maghrib, times.isha)
                .map { TimeFormat.clock(it, prefs.hour24()) }
            val timeIds = intArrayOf(R.id.plT0, R.id.plT1, R.id.plT2, R.id.plT3, R.id.plT4)
            timeIds.forEachIndexed { i, id -> findViewById<TextView>(id).text = clock[i] }
        }
        val keys = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        val markIds = intArrayOf(R.id.plMark0, R.id.plMark1, R.id.plMark2, R.id.plMark3, R.id.plMark4)
        markIds.forEachIndexed { i, id ->
            val prayed = PrayerLog.prayed(this, keys[i])
            val view = findViewById<TextView>(id)
            view.text = if (prayed) "✔" else "—"
            view.alpha = if (prayed) 1f else 0.45f
        }

        paintWeek(now)
        paintMonth(now, tz)
    }

    /** Seven cells from Saturday to Friday, the day it is ringed, a full day filled. */
    private fun paintWeek(now: Long) {
        val cal = Calendar.getInstance()
        cal.timeInMillis = now
        // Calendar.SATURDAY is 7; step back to the Saturday that opened this week.
        val back = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7
        cal.add(Calendar.DAY_OF_MONTH, -back)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayIds = intArrayOf(
            R.id.plDay0, R.id.plDay1, R.id.plDay2, R.id.plDay3,
            R.id.plDay4, R.id.plDay5, R.id.plDay6
        )
        val todayKey = fmt.format(Date(now))
        val onInk = getColor(R.color.on_accent)
        val offInk = getColor(R.color.tezhip_ink)
        dayIds.forEachIndexed { i, id ->
            val key = fmt.format(cal.time)
            val count = PrayerLog.countFor(this, key)
            val view = findViewById<TextView>(id)
            when {
                key == todayKey -> {
                    view.setBackgroundResource(R.drawable.bg_pill_sel)
                    view.setTextColor(onInk)
                }
                count >= PrayerLog.KEYS.size -> {
                    view.setBackgroundResource(R.drawable.bg_pill_on)
                    view.setTextColor(onInk)
                }
                else -> {
                    view.setBackgroundResource(R.drawable.bg_pill_off)
                    view.setTextColor(offInk)
                }
            }
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
    }

    /** «١٨ يومًا من ٣١ · ٩٠ صلاة مسجّلة», counted from the month's own days. */
    private fun paintMonth(now: Long, tz: TimeZone) {
        val cal = Calendar.getInstance(tz).apply { timeInMillis = now }
        val days = PrayerLog.month(this, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
        val complete = days.count { it.second >= PrayerLog.KEYS.size }
        val prayed = days.sumOf { it.second }
        findViewById<TextView>(R.id.plMonth).text =
            "${TimeFormat.arabic(complete)} يومًا من ${TimeFormat.arabic(days.size)} · " +
            "${TimeFormat.arabic(prayed)} صلاة مسجّلة"
    }

    private fun dateWords(date: Date): String {
        val fmt = SimpleDateFormat("EEEE d MMMM yyyy", Locale("ar"))
        return TimeFormat.arabicDigits(fmt.format(date))
    }
}
