package com.temoogin.nadi

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var tvNextName: TextView
    private lateinit var tvCountdown: TextView
    private lateinit var tvNextTime: TextView
    private lateinit var listTimes: LinearLayout

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            updateCountdown()
            handler.postDelayed(this, 1000L)
        }
    }

    private data class Slot(val key: String, val name: String, val hours: Double, val isPrayer: Boolean)

    private var slots: List<Slot> = emptyList()
    private var dayTimes: DayTimes? = null
    private var tomorrowFirst: Slot? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        setContentView(R.layout.activity_main)

        tvNextName = findViewById(R.id.tvNextName)
        tvCountdown = findViewById(R.id.tvCountdown)
        tvNextTime = findViewById(R.id.tvNextTime)
        listTimes = findViewById(R.id.listTimes)

        findViewById<MaterialButton>(R.id.btnMorning).setOnClickListener {
            startActivity(Intent(this, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING))
        }
        findViewById<MaterialButton>(R.id.btnEvening).setOnClickListener {
            startActivity(Intent(this, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_EVENING))
        }
        findViewById<MaterialButton>(R.id.btnSleep).setOnClickListener {
            startActivity(Intent(this, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_SLEEP))
        }
        findViewById<MaterialButton>(R.id.btnAfterPrayer).setOnClickListener {
            startActivity(Intent(this, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_AFTER_PRAYER))
        }
        findViewById<MaterialButton>(R.id.btnWaking).setOnClickListener {
            startActivity(Intent(this, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_WAKING))
        }
        findViewById<MaterialButton>(R.id.btnRuqyah).setOnClickListener {
            startActivity(Intent(this, RuqyahActivity::class.java))
        }
        val themeButton = findViewById<MaterialButton>(R.id.btnTheme)
        // the label names the next tap, not the state we are already in
        themeButton.setText(
            if (prefs.dark()) R.string.theme_to_light else R.string.theme_to_dark
        )
        themeButton.setOnClickListener {
            prefs.setDark(!prefs.dark())
            androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
                if (prefs.dark()) androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
                else androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO
            )
            recreate()
        }
        findViewById<MaterialButton>(R.id.btnJawami).setOnClickListener {
            startActivity(Intent(this, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_JAWAMI))
        }
        findViewById<MaterialButton>(R.id.btnProphetic).setOnClickListener {
            startActivity(Intent(this, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_PROPHETIC))
        }
        findViewById<MaterialButton>(R.id.btnQuran).setOnClickListener {
            // The page view is what he asked for, so it opens first; the surah
            // list is one tap away from inside it.
            startActivity(Intent(this, MushafActivity::class.java))
        }
        findViewById<android.view.View>(R.id.btnMenu).setOnClickListener { MoreActivity.open(this) }

        render()
        PrayerAlarm.scheduleAll(this)
        askNotificationPermission()
    }

    /** If the last run ended in a crash, offer to send the report once. */
    private fun askNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            val granted = checkSelfPermission("android.permission.POST_NOTIFICATIONS") ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        }
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(ticker)
        handler.post(ticker)
        PrayerAlarm.scheduleAll(this)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    // ---------- computation ----------

    private fun tzOf(city: City): TimeZone = TimeZone.getTimeZone(city.timeZone)

    private fun timesFor(city: City, method: CalcMethod, hanafi: Boolean, cal: Calendar): DayTimes? {
        val tz = tzOf(city)
        val offset = tz.getOffset(cal.timeInMillis) / 3_600_000.0
        val settings = PrayerMath.Settings(
            fajrAngle = method.fajrAngle,
            ishaAngle = if (method.ishaAngle <= 0.0) 17.5 else method.ishaAngle,
            asrFactor = if (hanafi) 2.0 else 1.0,
            adjustFajr = prefs.adjust("fajr"),
            adjustDhuhr = prefs.adjust("dhuhr"),
            adjustAsr = prefs.adjust("asr"),
            adjustMaghrib = prefs.adjust("maghrib"),
            adjustIsha = prefs.adjust("isha")
        )
        return try {
            val raw = PrayerMath.forDate(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH),
                city.latitude,
                city.longitude,
                offset,
                settings
            )
            // Umm al-Qura and Qatar fix isha by an interval after maghrib (90 minutes)
            // instead of by a twilight angle, so honour that when the method says so.
            if (method.ishaAngle <= 0.0) {
                raw.copy(isha = PrayerMath.fixHour(raw.maghrib + 1.5))
            } else {
                raw
            }
        } catch (t: Throwable) {
            null
        }
    }

    private fun midnight(tz: TimeZone, dayShift: Int = 0): Calendar {
        val c = Calendar.getInstance(tz)
        c.add(Calendar.DAY_OF_MONTH, dayShift)
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c
    }

    private fun buildSlots(t: DayTimes): List<Slot> = listOf(
        Slot("fajr", getString(R.string.fajr), t.fajr, true),
        Slot("sunrise", getString(R.string.sunrise), t.sunrise, false),
        Slot("dhuhr", getString(R.string.dhuhr), t.dhuhr, true),
        Slot("asr", getString(R.string.asr), t.asr, true),
        Slot("maghrib", getString(R.string.maghrib), t.maghrib, true),
        Slot("isha", getString(R.string.isha), t.isha, true)
    )

    private fun fmt(hours: Double): String {
        val total = Math.round(hours * 60.0).toInt()
        val h = (total / 60) % 24
        val m = total % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    private fun instantOf(midnightMillis: Long, hours: Double): Long =
        midnightMillis + Math.round(hours * 3_600_000.0)

    // ---------- rendering ----------

    private fun render() {
        val city = prefs.city()
        val method = prefs.method()
        val hanafi = prefs.hanafi()
        val tz = tzOf(city)


        val today = midnight(tz)
        val t = timesFor(city, method, hanafi, today)
        dayTimes = t
        if (t == null || !t.valid) {
            tvNextName.text = getString(R.string.err_unknown)
            tvCountdown.text = ""
            listTimes.removeAllViews()
            return
        }
        slots = buildSlots(t)

        val tomorrow = midnight(tz, 1)
        val t2 = timesFor(city, method, hanafi, tomorrow)
        tomorrowFirst = t2?.let { buildSlots(it).first { s -> s.isPrayer } }

        listTimes.removeAllViews()
        val now = System.currentTimeMillis()
        for (s in slots) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(11), 0, dp(11))

            val nameView = TextView(this)
            val fallback = t.usedNightRule && (s.key == "fajr" || s.key == "isha")
            nameView.text = if (fallback) s.name + "  ·  " + getString(R.string.night_rule_short) else s.name
            nameView.textSize = 17f
            nameView.setTextColor(getColor(if (s.isPrayer) R.color.nadi_text else R.color.nadi_text_secondary))
            row.addView(nameView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            val timeView = TextView(this)
            timeView.text = TimeFormat.clock(s.hours, prefs.hour24())
            timeView.textSize = 17f
            timeView.setTextColor(getColor(R.color.nadi_accent))
            row.addView(timeView)

            if (s.isPrayer && instantOf(today.timeInMillis, s.hours) <= now) {
                nameView.alpha = 0.55f
                timeView.alpha = 0.55f
            }
            listTimes.addView(row)

            val line = View(this)
            line.setBackgroundColor(getColor(R.color.nadi_outline))
            listTimes.addView(line, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1))
        }

        updateCountdown()
    }

    private fun updateCountdown() {
        val city = prefs.city()
        val tz = tzOf(city)
        val today = midnight(tz)
        val now = System.currentTimeMillis()

        var target: Slot? = null
        var targetAt = 0L
        for (s in slots) {
            if (!s.isPrayer) continue
            val at = instantOf(today.timeInMillis, s.hours)
            if (at > now) {
                target = s
                targetAt = at
                break
            }
        }
        if (target == null) {
            val f = tomorrowFirst ?: return
            val t2 = timesFor(city, prefs.method(), prefs.hanafi(), midnight(tz, 1)) ?: return
            target = buildSlots(t2).first { it.key == f.key }
            targetAt = instantOf(midnight(tz, 1).timeInMillis, target.hours)
        }

        tvNextName.text = target.name
        tvNextTime.text = TimeFormat.clock(target.hours, prefs.hour24())
        val left = (targetAt - now).coerceAtLeast(0L) / 1000L
        val h = left / 3600
        val m = (left % 3600) / 60
        val s = left % 60
        tvCountdown.text = if (left <= 0) {
            getString(R.string.now)
        } else {
            String.format(Locale.US, getString(R.string.countdown_format), h, m, s)
        }
        paintSky(now, tz)
    }

    /** The sky behind the card follows the sun, so the card reads as the hour it is. */
    private fun paintSky(now: Long, tz: TimeZone) {
        val cal = Calendar.getInstance(tz)
        cal.timeInMillis = now
        val hour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0 +
            cal.get(Calendar.SECOND) / 3600.0
        val look = Sky.forHours(hour, dayTimes)
        findViewById<SkyCard>(R.id.sky).setLook(look)
        val ink = if (look.dark) 0xFFF7F3E9.toInt() else 0xFF15201A.toInt()
        val dim = if (look.dark) 0xFFC9D3E2.toInt() else 0xFF5E6F65.toInt()
        val accent = if (look.dark) 0xFF8FD3BA.toInt() else 0xFF1B7F4B.toInt()
        findViewById<TextView>(R.id.tvNextLabel).setTextColor(dim)
        tvNextName.setTextColor(ink)
        tvNextTime.setTextColor(dim)
        tvCountdown.setTextColor(accent)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    // ---------- pickers ----------

    /** Per-prayer minute offsets, for people whose local mosque runs a little off the calculation. */
    private fun pickAdjust() {
        val prayers = listOf(
            "fajr" to getString(R.string.fajr),
            "dhuhr" to getString(R.string.dhuhr),
            "asr" to getString(R.string.asr),
            "maghrib" to getString(R.string.maghrib),
            "isha" to getString(R.string.isha)
        )
        val column = LinearLayout(this)
        column.orientation = LinearLayout.VERTICAL
        column.setPadding(dp(18), dp(8), dp(18), dp(4))

        for ((key, label) in prayers) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(6), 0, dp(6))

            val name = TextView(this)
            name.text = label
            name.textSize = 16f
            row.addView(name, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            val value = TextView(this)
            fun show() {
                val v = prefs.adjust(key)
                value.text = (if (v > 0) "+" else "") + digits(v) + " " + getString(R.string.minutes_short)
            }
            show()
            value.textSize = 15f
            value.gravity = Gravity.CENTER
            value.setTextColor(getColor(R.color.nadi_accent_dark))
            row.addView(value, LinearLayout.LayoutParams(dp(64), LinearLayout.LayoutParams.WRAP_CONTENT))

            val minus = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
            minus.text = "−"
            minus.textSize = 16f
            minus.isAllCaps = false
            minus.setOnClickListener {
                prefs.setAdjust(key, (prefs.adjust(key) - 1).coerceIn(-30, 30))
                show()
            }
            row.addView(minus, LinearLayout.LayoutParams(dp(56), LinearLayout.LayoutParams.WRAP_CONTENT))

            val plus = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
            plus.text = "+"
            plus.textSize = 16f
            plus.isAllCaps = false
            plus.setOnClickListener {
                prefs.setAdjust(key, (prefs.adjust(key) + 1).coerceIn(-30, 30))
                show()
            }
            val plusParams = LinearLayout.LayoutParams(dp(56), LinearLayout.LayoutParams.WRAP_CONTENT)
            plusParams.marginStart = dp(6)
            row.addView(plus, plusParams)

            column.addView(row)
        }

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.choose_adjust)
            .setView(column)
            .setPositiveButton(R.string.done) { _, _ ->
                render()
                PrayerAlarm.scheduleAll(this)
            }
            .show()
    }

    private fun digits(n: Int): String {
        val negative = n < 0
        val sb = StringBuilder()
        if (negative) sb.append('-')
        for (c in kotlin.math.abs(n).toString()) sb.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        return sb.toString()
    }

    private fun pickSound() {
        val options = arrayOf(
            getString(R.string.sound_adhan),
            getString(R.string.sound_notify),
            getString(R.string.sound_silent)
        )
        val current = when (prefs.sound()) {
            Prefs.SOUND_ADHAN -> 0
            Prefs.SOUND_SILENT -> 2
            else -> 1
        }
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.choose_sound)
            .setSingleChoiceItems(options, current) { dialog, which ->
                prefs.setSound(
                    when (which) {
                        0 -> Prefs.SOUND_ADHAN
                        2 -> Prefs.SOUND_SILENT
                        else -> Prefs.SOUND_NOTIFY
                    }
                )
                PrayerAlarm.ensureChannels(this)
                dialog.dismiss()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun pickCountry() {
        val countries = Cities.countries()
        AlertDialog.Builder(this)
            .setTitle(R.string.choose_country)
            .setItems(countries.toTypedArray()) { _, which -> pickCity(countries[which]) }
            .show()
    }

    private fun pickCity(country: String) {
        val list = Cities.inCountry(country)
        val names = list.map { it.name }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(R.string.choose_city)
            .setItems(names) { _, which ->
                prefs.setCity(list[which])
                render()
            }
            .show()
    }

    private fun pickMethod() {
        val methods = CalcMethod.values()
        AlertDialog.Builder(this)
            .setTitle(R.string.choose_method)
            .setItems(methods.map { it.label }.toTypedArray()) { _, which ->
                prefs.setMethod(methods[which])
                render()
            }
            .show()
    }

    private fun pickAsr() {
        val options = arrayOf(getString(R.string.asr_standard), getString(R.string.asr_hanafi))
        AlertDialog.Builder(this)
            .setTitle(R.string.choose_asr)
            .setItems(options) { _, which ->
                prefs.setHanafi(which == 1)
                render()
            }
            .show()
    }
}
