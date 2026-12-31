package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * مواقيت الصلاة: the day's six times on their own screen, with the next prayer, its
 * countdown and the mark each prayer carries from his own log.
 *
 * The times are the app's own — the same calculation the home card and the widget
 * read — so this screen cannot say a minute the rest of the app does not say.
 */
class PrayerTimesActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private val ticker = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            paint()
            ticker.postDelayed(this, 30_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        Accent.apply(this)
        setContentView(R.layout.activity_prayer_times)
        BottomNav.attach(this, BottomNav.PRAYER)
        findViewById<TextView>(R.id.btnPtAdhan).setOnClickListener {
            startActivity(Intent(this, PrayerActivity::class.java))
        }
        findViewById<TextView>(R.id.btnPtQibla).setOnClickListener {
            startActivity(Intent(this, QiblaActivity::class.java))
        }
        findViewById<TextView>(R.id.btnPtLog).setOnClickListener {
            startActivity(Intent(this, PrayerLogActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        ticker.removeCallbacks(tick)
        ticker.post(tick)
    }

    override fun onPause() {
        super.onPause()
        ticker.removeCallbacks(tick)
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
        val times = WidgetData.timesOf(prefs, city, midnight, tz) ?: return
        val hours = listOf(times.fajr, times.sunrise, times.dhuhr, times.asr, times.maghrib, times.isha)
        val clock = hours.map { TimeFormat.clock(it, prefs.hour24()) }
        val at = hours.map { PrayerMath.instantOf(midnight.timeInMillis, it, tz) }

        findViewById<TextView>(R.id.ptHijri).text = Hijri.today(this, arabicDigits = true)
        findViewById<TextView>(R.id.ptDate).text = dateWords() + " · " + city.name

        val ids = intArrayOf(R.id.ptT0, R.id.ptT1, R.id.ptT2, R.id.ptT3, R.id.ptT4, R.id.ptT5)
        ids.forEachIndexed { i, id -> findViewById<TextView>(id).text = clock[i] }

        // The five prayers, in the order the rows sit on the screen.
        val rows = listOf(0, 2, 3, 4, 5)
        val keys = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        val nextIdx = rows.firstOrNull { at[it] > now }
        val tomorrow = (midnight.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val tomorrowTimes = WidgetData.timesOf(prefs, city, tomorrow, tz)
        val nextName = if (nextIdx != null) getString(nameOf(nextIdx)) else getString(R.string.fajr)
        val nextTime = if (nextIdx != null) clock[nextIdx]
            else tomorrowTimes?.let { TimeFormat.clock(it.fajr, prefs.hour24()) } ?: ""
        val nextAt = if (nextIdx != null) at[nextIdx]
            else tomorrowTimes?.let { PrayerMath.instantOf(tomorrow.timeInMillis, it.fajr, tz) } ?: 0L
        val leftMs = (nextAt - now).coerceAtLeast(0L)

        findViewById<TextView>(R.id.ptNextName).text = nextName
        findViewById<TextView>(R.id.ptNextTime).text = nextTime
        findViewById<TextView>(R.id.ptNextCountdown).text =
            "بعد " + CountdownWords.text(this, leftMs)

        val statusIds = intArrayOf(R.id.ptSt0, R.id.ptSt1, R.id.ptSt2, R.id.ptSt3, R.id.ptSt4)
        rows.forEachIndexed { i, idx ->
            val view = findViewById<TextView>(statusIds[i])
            view.text = when {
                idx == nextIdx -> "القادمة"
                PrayerLog.prayed(this, keys[i]) -> "✔ صلّيت"
                else -> "لم تسجّل"
            }
        }
    }

    private fun nameOf(slot: Int): Int = when (slot) {
        0 -> R.string.fajr
        2 -> R.string.dhuhr
        3 -> R.string.asr
        4 -> R.string.maghrib
        else -> R.string.isha
    }

    private fun dateWords(): String {
        val fmt = SimpleDateFormat("EEEE d MMMM yyyy", Locale("ar"))
        return TimeFormat.arabicDigits(fmt.format(Date()))
    }
}
