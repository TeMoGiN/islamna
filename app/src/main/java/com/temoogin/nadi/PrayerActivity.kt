package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Calendar
import java.util.TimeZone

/**
 * الصلاة: the day's times in one place, with the qibla, the reminder before the adhan
 * and the battery row that keeps the adhan on time. Everything here is computed on the
 * phone from the city and the calculation method he already chose; nothing is fetched.
 */
class PrayerActivity : SimpleBase() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_prayer)
        BottomNav.attach(this, BottomNav.PRAYER)

        findViewById<View>(R.id.tileQibla).setOnClickListener {
            startActivity(Intent(this, QiblaActivity::class.java))
        }
        findViewById<View>(R.id.tileReminder).setOnClickListener {
            SettingsDialogs.reminder(this, Prefs(this)) { fill() }
        }
        findViewById<View>(R.id.tileAdhanSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        fill()
    }

    override fun onResume() {
        super.onResume()
        Accent.check(this)
        fill()
    }

    private fun fill() {
        val prefs = Prefs(this)
        val times = todayTimes(prefs)
        val list = findViewById<LinearLayout>(R.id.listPrayerTimes)
        // The rows are rebuilt on every return to this screen, and a rebuild that starts
        // from an empty list throws the page back to its top. He comes back here to read
        // the bottom of the page, so the place he left it at is kept.
        val scroller = findViewById<android.widget.ScrollView>(R.id.prayerScroll)
        val keepScroll = scroller?.scrollY ?: 0
        list.removeAllViews()
        if (times == null || !times.valid) {
            findViewById<TextView>(R.id.tvPrayerNote).text = getString(R.string.prayer_no_times)
            return
        }
        val rows = listOf(
            "fajr" to (R.string.fajr to times.fajr),
            "sunrise" to (R.string.sunrise to times.sunrise),
            "dhuhr" to (R.string.dhuhr to times.dhuhr),
            "asr" to (R.string.asr to times.asr),
            "maghrib" to (R.string.maghrib to times.maghrib),
            "isha" to (R.string.isha to times.isha)
        )
        for ((key, pair) in rows) {
            val (label, hours) = pair
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(11), 0, dp(11))

            val name = TextView(this)
            name.text = getString(label)
            name.textSize = 16f
            name.setTypeface(name.typeface, android.graphics.Typeface.BOLD)
            name.setTextColor(getColor(R.color.tezhip_ink))

            val time = TextView(this)
            time.text = clock(hours, prefs.hour24())
            time.textSize = 16f
            time.setTypeface(time.typeface, android.graphics.Typeface.BOLD)
            time.setTextColor(Accent.color(this))
            time.gravity = Gravity.END

            row.addView(name, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(time, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            // الشروق مالوش أذان، فمالوش زرار. الخمسة الباقيين: زرار بيوري حالته
            // (أذان/صامت) وبيفتح إعدادات الصلاة دي لوحدها.
            if (key != "sunrise") {
                val badge = TextView(this)
                badge.textSize = 12.5f
                badge.setTypeface(badge.typeface, android.graphics.Typeface.BOLD)
                badge.gravity = Gravity.CENTER
                badge.setPadding(dp(11), dp(5), dp(11), dp(5))
                fun paintBadge() {
                    val on = prefs.alarmOn(key)
                    badge.text = getString(if (on) R.string.prayer_row_adhan else R.string.prayer_row_silent)
                    badge.background = androidx.core.content.ContextCompat.getDrawable(
                        this, if (on) R.drawable.bg_pill_on else R.drawable.bg_pill_off
                    )
                    badge.setTextColor(
                        if (on) Accent.color(this, R.attr.nadiOnAccent)
                        else getColor(R.color.tasbih_chip_off_text)
                    )
                }
                paintBadge()
                val badgeLp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                )
                badgeLp.marginStart = dp(6)
                badgeLp.marginEnd = dp(2)
                row.addView(badge, badgeLp)
                val open = {
                    SettingsDialogs.prayer(this, prefs, key, getString(label)) {
                        paintBadge()
                        fill()
                    }
                }
                badge.setOnClickListener { open() }
                row.setOnClickListener { open() }
            }
            list.addView(row)

            val rule = View(this)
            rule.setBackgroundColor(getColor(R.color.tezhip_gold_light))
            list.addView(rule, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1))
        }

        findViewById<TextView>(R.id.tvPrayerCity).text =
            prefs.city().name + " · " + getString(R.string.prayer_method) + " " + prefs.method().label(this)
        findViewById<TextView>(R.id.tvPrayerNote).text =
            getString(R.string.prayer_reminder_line, arabic(prefs.reminderMinutes()))
        findViewById<TextView>(R.id.tvBatteryLine).text =
            if (PowerHelp.isExempt(this)) getString(R.string.prayer_battery_ok)
            else getString(R.string.prayer_battery_ask)
        findViewById<View>(R.id.tileBattery).setOnClickListener {
            if (!PowerHelp.ask(this)) PowerHelp.appDetails(this)
        }
        if (keepScroll > 0) scroller?.post { scroller.scrollTo(0, keepScroll) }
    }

    private fun todayTimes(prefs: Prefs): DayTimes? {
        val city = prefs.city()
        val method = prefs.method()
        val tz = TimeZone.getTimeZone(city.timeZone)
        val cal = Calendar.getInstance(tz)
        val offset = tz.getOffset(cal.timeInMillis) / 3_600_000.0
        val settings = PrayerMath.Settings(
            fajrAngle = method.fajrAngle,
            ishaAngle = if (method.ishaAngle <= 0.0) 17.5 else method.ishaAngle,
            asrFactor = if (prefs.hanafi()) 2.0 else 1.0,
            adjustFajr = prefs.adjust("fajr"),
            adjustDhuhr = prefs.adjust("dhuhr"),
            adjustAsr = prefs.adjust("asr"),
            adjustMaghrib = prefs.adjust("maghrib"),
            adjustIsha = prefs.adjust("isha")
        )
        return try {
            val raw = PrayerMath.forDate(
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH),
                city.latitude, city.longitude, offset, settings
            )
            if (method.ishaAngle <= 0.0) {
                raw.copy(isha = PrayerMath.fixHour(raw.maghrib + 1.5 + prefs.adjust("isha") / 60.0))
            } else raw
        } catch (t: Throwable) {
            null
        }
    }

    private fun clock(hours: Double, hour24: Boolean): String {
        val total = Math.round(hours * 60).toInt()
        val h = (total / 60) % 24
        val m = total % 60
        val shown = if (hour24) h else ((h + 11) % 12) + 1
        val suffix = if (hour24) "" else if (h < 12) " ص" else " م"
        return arabic(shown) + ":" + arabic(if (m < 10) "0$m".toInt() else m) + suffix
    }

    private fun arabic(n: Int): String = arabic(n.toString())

    private fun arabic(text: String): String {
        val sb = StringBuilder()
        for (c in text) sb.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        return sb.toString()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
