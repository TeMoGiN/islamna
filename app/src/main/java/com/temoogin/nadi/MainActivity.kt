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

private const val REQ_LOCATION = 2

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var tvNextName: TextView
    private lateinit var tvCountdown: TextView

    /** The prayer the card is counting to, so the row can mark it again when the sky changes. */
    private var nextKeyShown: String? = null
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
        // A new install gets the welcome screen once, over the app that is
        // already built underneath it: dismissing it leaves the app running.
        WelcomeActivity.showIfFirstRun(this, Prefs(this))

        tvNextName = findViewById(R.id.tvNextName)
        tvCountdown = findViewById(R.id.tvCountdown)
        CountdownLine.prepare(tvCountdown)
        tvNextTime = findViewById(R.id.tvNextTime)
        listTimes = findViewById(R.id.listTimes)


        // The update notice: filled in only if the silent check finds a newer
        // version, and gone the rest of the time, so the home screen is the same
        // screen it always was.
        val banner = findViewById<TextView>(R.id.updateBanner)
        banner.setOnClickListener {
            banner.visibility = View.GONE
            UpdateCheck.resumeFound(this)
        }
        UpdateCheck.quiet(this) { version ->
            banner.text = getString(R.string.update_banner_body, version)
            banner.visibility = View.VISIBLE
        }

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
        findViewById<MaterialButton>(R.id.btnJawami).setOnClickListener {
            startActivity(Intent(this, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_JAWAMI))
        }
        findViewById<MaterialButton>(R.id.btnProphetic).setOnClickListener {
            startActivity(Intent(this, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_PROPHETIC))
        }
        findViewById<android.view.View>(R.id.btnHomeWird).setOnClickListener {
            startActivity(android.content.Intent(this, WirdActivity::class.java))
        }
        findViewById<android.view.View>(R.id.btnHomeQibla).setOnClickListener {
            startActivity(android.content.Intent(this, QiblaActivity::class.java))
        }
        // The entry carries the name only; progress («٣ من ٥») lives inside the wird
        // screen, per Adel.
        findViewById<android.widget.TextView>(R.id.btnHomeWird).text =
            getString(R.string.wird_title)
        findViewById<MaterialButton>(R.id.btnQuran).setOnClickListener {
            // One reference only: the bookmark. Looking at another page, or opening
            // a surah from the index, must not move where this button takes him.
            // Until he places a mark, it falls back to the page he was last on.
            val intent = Intent(this, MushafActivity::class.java)
            prefs.bookmark()?.let { mark ->
                intent.putExtra(
                    MushafActivity.EXTRA_PAGE,
                    Mushaf.pageOf(this, mark.first, mark.second)
                )
            }
            startActivity(intent)
        }
        findViewById<android.view.View>(R.id.btnMenu).setOnClickListener { MoreActivity.open(this) }

        render()
        PrayerAlarm.scheduleAll(this)
        // the same for the adhkar: opening the app is enough to book them again
        AdhkarAlarm.scheduleAll(this)
        askNotificationPermission()
        ensurePlace()
    }

    /** If the last run ended in a crash, offer to send the report once. */
    private fun askNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            val granted = checkSelfPermission("android.permission.POST_NOTIFICATIONS") ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        }
    }

    /**
     * First run only: work out where the phone is, so the times and the adhan are
     * right before he touches anything. The fix is compared against the bundled
     * city list in memory; nothing is sent anywhere and no service is called.
     */
    private fun ensurePlace() {
        if (prefs.hasCity()) return
        if (Locator.hasPermission(this)) {
            resolvePlace()
            return
        }
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.place_title)
            .setMessage(R.string.place_message)
            .setPositiveButton(R.string.place_allow) { _, _ ->
                requestPermissions(arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION), REQ_LOCATION)
            }
            .setNegativeButton(R.string.place_manual) { _, _ -> pickCountry() }
            .show()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_LOCATION) return
        if (grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            resolvePlace()
        } else {
            // No permission: fall back to the phone's timezone, then to the list.
            placeFromTimeZone()
        }
    }

    private fun resolvePlace() {
        val fix = Locator.lastFix(this)
        if (fix != null) {
            placeAt(fix.latitude, fix.longitude)
            return
        }
        Locator.requestFix(this) { loc ->
            if (loc != null) placeAt(loc.latitude, loc.longitude) else placeFromTimeZone()
        }
    }

    private fun placeAt(latitude: Double, longitude: Double) {
        val city = Cities.nearest(this, latitude, longitude) ?: return
        applyPlace(city)
    }

    private fun placeFromTimeZone() {
        val city = Cities.forTimeZone(this, java.util.TimeZone.getDefault().id) ?: Cities.default(this)
        applyPlace(city)
    }

    private fun applyPlace(city: City) {
        prefs.setCity(city)
        prefs.setMethod(CalcMethod.forCountry(city.code))
        render()
        PrayerAlarm.scheduleAll(this)
    }

    /**
     * The download's progress on the screen itself, so the percentage is in front of
     * him whether or not the system's notification is showing.
     */
    private val downloadTicker = object : Runnable {
        override fun run() {
            val banner = findViewById<TextView>(R.id.updateBanner) ?: return
            val percent = UpdateService.progressPercent
            if (UpdateService.running || percent >= 0) {
                banner.text = getString(R.string.update_dl_inline, TimeFormat.arabic(percent.coerceAtLeast(0)))
                banner.visibility = View.VISIBLE
                handler.postDelayed(this, 700)
            } else if (banner.text?.toString()?.startsWith(getString(R.string.update_dl_short)) == true) {
                banner.visibility = View.GONE
            }
        }
    }

    override fun onResume() {
        UpdateCheck.offerInstall(this)
        super.onResume()
        handler.removeCallbacks(ticker)
        handler.post(ticker)
        handler.removeCallbacks(downloadTicker)
        handler.post(downloadTicker)
        PrayerAlarm.scheduleAll(this)
    }

    override fun onPause() {
        handler.removeCallbacks(downloadTicker)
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
                // 90 minutes after maghrib, and his own minute adjustment still applies.
                raw.copy(isha = PrayerMath.fixHour(raw.maghrib + 1.5 + prefs.adjust("isha") / 60.0))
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

        // the Hijri date under the heading, from the phone's own Umm al-Qura calendar
        findViewById<TextView>(R.id.tvHijri)?.text =
            Hijri.today(this, arabicDigits = java.util.Locale.getDefault().language != "en")

        val tomorrow = midnight(tz, 1)
        val t2 = timesFor(city, method, hanafi, tomorrow)
        tomorrowFirst = t2?.let { buildSlots(it).first { s -> s.isPrayer } }

        listTimes.removeAllViews()
        val now = System.currentTimeMillis()

        // Which prayer is next. If none of today's is still ahead, it is tomorrow's
        // fajr, and the list says so instead of leaving nothing marked.
        var nextKey: String? = null
        for (s in slots) {
            if (!s.isPrayer) continue
            if (instantOf(today.timeInMillis, s.hours) > now) {
                nextKey = s.key
                break
            }
        }
        val nextIsTomorrow = nextKey == null
        if (nextIsTomorrow) nextKey = tomorrowFirst?.key

        // اليوم's five prayers, inside the card under the countdown, each with its
        // adhan mark so one prayer can still be silenced from this screen.
        nextKeyShown = if (nextIsTomorrow) null else nextKey
        TodayLine.fill(
            findViewById(R.id.rowTodayTimes), this, t, prefs.hour24(),
            nextKeyShown,
            getColor(R.color.nadi_accent), getColor(R.color.nadi_text_secondary),
            { key -> prefs.alarmOn(key) },
            { key ->
                prefs.setAlarmOn(key, !prefs.alarmOn(key))
                render()
            }
        )

        for (s in slots) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(11), 0, dp(11))

            val at = instantOf(today.timeInMillis, s.hours)
            val passed = at <= now
            val isNext = s.isPrayer && !nextIsTomorrow && s.key == nextKey

            // The prayer row is one fixed line: the name, the adhan marker and the
            // time share the width, so the list stops at 22sp. Above that the time
            // is pushed off the edge, and a cut-off prayer time is worse than a
            // smaller one.
            val rowSp = (17f + prefs.fontStep() * 2f).coerceIn(13f, 22f)

            val nameView = TextView(this)
            val fallback = t.usedNightRule && (s.key == "fajr" || s.key == "isha")
            nameView.text = if (fallback) s.name + "  ·  " + getString(R.string.night_rule_short) else s.name
            nameView.textSize = rowSp
            nameView.setTypeface(nameView.typeface, android.graphics.Typeface.BOLD)
            // Sunrise is a time in the list, not a prayer: it is never marked, and
            // it only takes the same faded look once its time has gone.
            nameView.setTextColor(
                getColor(
                    when {
                        isNext -> R.color.nadi_accent
                        s.isPrayer -> R.color.nadi_text
                        else -> R.color.nadi_text_secondary
                    }
                )
            )
            // The name keeps only the width its text needs, so the switch can sit right
            // beside it; the time is pushed to the far edge by the spacer below.
            row.addView(
                nameView,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )

            // The adhan marker: a circle holding a crescent, with the word beside it.
            // Tapping the whole thing flips the state. It grows with the font size.
            if (s.isPrayer) {
                val on = prefs.alarmOn(s.key)
                val mark = LinearLayout(this)
                mark.orientation = LinearLayout.HORIZONTAL
                mark.gravity = Gravity.CENTER_VERTICAL
                mark.isClickable = true
                mark.isFocusable = true
                // the padding is invisible but it is what makes the whole marker easy to
                // hit without making the circle itself heavy
                mark.setPadding(dp(8), dp(8), dp(8), dp(8))
                mark.minimumHeight = dp(44)

                val side = dp((19 + prefs.fontStep() * 2).coerceIn(15, 27))
                val icon = AdhanMark(this)
                icon.on = on
                icon.accentColor = getColor(R.color.nadi_accent)
                icon.quietColor = getColor(R.color.nadi_text_secondary)
                mark.addView(icon, LinearLayout.LayoutParams(side, side))

                val word = TextView(this)
                word.text = getString(if (on) R.string.alarm_on else R.string.alarm_off)
                word.textSize = (11f + prefs.fontStep()).coerceIn(9f, 16f)
                word.setTextColor(
                    getColor(if (on) R.color.nadi_accent else R.color.nadi_text_secondary)
                )
                val wlp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                wlp.marginStart = dp(6)
                mark.addView(word, wlp)

                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                lp.marginStart = dp(4)
                mark.layoutParams = lp
                mark.setOnClickListener {
                    prefs.setAlarmOn(s.key, !prefs.alarmOn(s.key))
                    render()
                }
                row.addView(mark)
            }

            val spacer = View(this)
            row.addView(spacer, LinearLayout.LayoutParams(0, 1, 1f))

            val timeView = TextView(this)
            timeView.text = TimeFormat.clock(s.hours, prefs.hour24())
            timeView.textSize = rowSp
            timeView.setTextColor(getColor(if (isNext) R.color.nadi_accent else R.color.nadi_text))
            if (isNext) timeView.setTypeface(timeView.typeface, android.graphics.Typeface.BOLD)
            row.addView(timeView)

            if (passed) {
                nameView.alpha = 0.5f
                timeView.alpha = 0.5f
            }
            listTimes.addView(row)

            val line = View(this)
            line.setBackgroundColor(getColor(R.color.nadi_outline))
            listTimes.addView(line, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1))
        }

        // After isha the next prayer is tomorrow's fajr, which has no row of its own.
        val tomorrowSlot = if (nextIsTomorrow) tomorrowFirst else null
        if (tomorrowSlot != null) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(11), 0, dp(11))

            val nameView = TextView(this)
            nameView.text = getString(R.string.tomorrow) + "  ·  " + tomorrowSlot.name
            nameView.textSize = (17f + prefs.fontStep() * 2f).coerceIn(13f, 22f)
            nameView.setTypeface(nameView.typeface, android.graphics.Typeface.BOLD)
            nameView.setTextColor(getColor(R.color.nadi_accent))
            // The name keeps only the width its text needs, so the switch can sit right
            // beside it; the time is pushed to the far edge by the spacer below.
            row.addView(
                nameView,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )

            // same gap as the rows above, so tomorrow's fajr reads the same way
            val spacer = View(this)
            row.addView(spacer, LinearLayout.LayoutParams(0, 1, 1f))

            val timeView = TextView(this)
            timeView.text = TimeFormat.clock(tomorrowSlot.hours, prefs.hour24())
            timeView.textSize = (17f + prefs.fontStep() * 2f).coerceIn(13f, 22f)
            timeView.setTextColor(getColor(R.color.nadi_accent))
            timeView.setTypeface(timeView.typeface, android.graphics.Typeface.BOLD)
            row.addView(timeView)
            listTimes.addView(row)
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
        val countdownText = if (left <= 0) {
            getString(R.string.now)
        } else {
            String.format(Locale.US, getString(R.string.countdown_format), h, m, s)
        }
        tvCountdown.text = CountdownLine.build(this, countdownText)
        paintSky(now, tz)
    }

    /** The sky behind the card follows the sun, so the card reads as the hour it is. */
    private fun paintSky(now: Long, tz: TimeZone) {
        val cal = Calendar.getInstance(tz)
        cal.timeInMillis = now
        val hour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0 +
            cal.get(Calendar.SECOND) / 3600.0
        val look = Sky.forHours(hour, dayTimes)
        findViewById<SkyCard>(R.id.cardSky).setLook(look)
        val ink = if (look.dark) 0xFFF7F3E9.toInt() else 0xFF15201A.toInt()
        val dim = if (look.dark) 0xFFC9D3E2.toInt() else 0xFF5E6F65.toInt()
        val accent = if (look.dark) 0xFF8FD3BA.toInt() else 0xFF1B7F4B.toInt()
        findViewById<TextView>(R.id.tvNextLabel).setTextColor(dim)
        TodayLine.recolor(findViewById(R.id.rowTodayTimes), ink, dim, accent, nextKeyShown)
        findViewById<TextView>(R.id.tvTimesHint)?.setTextColor(dim)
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
        CityPicker.open(this, prefs) {
            render()
            PrayerAlarm.scheduleAll(this)
        }
    }

    private fun pickMethod() {
        val methods = CalcMethod.values()
        AlertDialog.Builder(this)
            .setTitle(R.string.choose_method)
            .setItems(methods.map { it.label(this) }.toTypedArray()) { _, which ->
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
