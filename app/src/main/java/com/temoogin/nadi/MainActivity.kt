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
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor

private const val REQ_LOCATION = 2

/** سورة الكهف, the surah the Friday strip opens. */
private const val KAHF_SURAH = 18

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
            refreshFridayBanner()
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


        // The Friday reminder for سورة الكهف: it sits at the top of the home screen
        // from midnight until Maghrib that day, and takes no room at all otherwise.
        findViewById<TextView>(R.id.kahfBanner).setOnClickListener {
            startActivity(
                Intent(this, MushafActivity::class.java)
                    .putExtra(MushafActivity.EXTRA_PAGE, Mushaf.pageOf(this, KAHF_SURAH, 1))
            )
        }

        // The update notice: filled in only if the silent check finds a newer
        // version, and gone the rest of the time, so the home screen is the same
        // screen it always was.
        val banner = findViewById<TextView>(R.id.updateBanner)
        banner.setOnClickListener {
            // The download says so from the first moment, in its own line with the
            // real percentage, instead of starting silently behind a closed strip.
            banner.text = getString(R.string.update_dl_inline, TimeFormat.arabic(0))
            banner.visibility = View.VISIBLE
            UpdateFeature.resumeFound(this)
            handler.removeCallbacks(downloadTicker)
            handler.post(downloadTicker)
        }
        UpdateFeature.quiet(this) { version ->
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
        findViewById<MaterialButton>(R.id.btnKhatma).setOnClickListener {
            startActivity(Intent(this, KhatmaActivity::class.java))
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
        FridayKahfAlarm.scheduleAll(this)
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
        if (prefs.cityIsManual()) return
        if (prefs.hasCity()) return
        if (Locator.hasPermission(this)) {
            resolvePlace()
            return
        }
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.place_title)
            .setMessage(R.string.place_message)
            .setPositiveButton(R.string.place_allow) { _, _ ->
                requestPermissions(
                    arrayOf(
                        android.Manifest.permission.ACCESS_COARSE_LOCATION,
                        android.Manifest.permission.ACCESS_FINE_LOCATION
                    ),
                    REQ_LOCATION
                )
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
            // No permission: keep whatever place is already settled, and say so.
            placeUnavailable()
        }
    }

    private fun resolvePlace() {
        val fix = Locator.lastFix(this)
        if (fix != null) {
            placeAt(fix.latitude, fix.longitude)
            return
        }
        Locator.requestFix(this) { loc ->
            if (loc != null) placeAt(loc.latitude, loc.longitude) else placeUnavailable()
        }
    }

    /**
     * No fix, so no city can be claimed. A place already settled — by hand or by an
     * earlier fix — stays exactly as it is; the only guess left is the phone's own
     * time zone, and that one is said out loud instead of happening quietly.
     */
    private fun placeUnavailable() {
        if (prefs.hasCity()) {
            Toast.makeText(this, R.string.place_not_found_keeping, Toast.LENGTH_LONG).show()
            return
        }
        placeFromTimeZone()
        Toast.makeText(this, R.string.place_not_found_guess, Toast.LENGTH_LONG).show()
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
            val percent = UpdateFeature.progressPercent
            if (UpdateFeature.handedOff) {
                // the file is verified and Android's installer is up
                banner.text = getString(R.string.update_handoff)
                banner.visibility = View.VISIBLE
                return
            }
            if (UpdateFeature.running || percent >= 0) {
                banner.text = getString(R.string.update_dl_inline, TimeFormat.arabic(percent.coerceAtLeast(0)))
                banner.visibility = View.VISIBLE
                handler.postDelayed(this, 700)
            } else if (banner.text?.toString()?.startsWith(getString(R.string.update_dl_short)) == true) {
                banner.visibility = View.GONE
            }
        }
    }

    override fun onResume() {
        visible = true
        UpdateFeature.offerInstall(this)
        super.onResume()
        // A city or a method changed on another screen while this one was in the
        // background: the times, the countdown and the widget all follow it.
        if (renderedPlace != null && renderedPlace != placeKey()) {
            render()
            PrayerAlarm.scheduleAll(this)
            PrayerWidgetProvider.refresh(this)
        }
        handler.removeCallbacks(ticker)
        handler.post(ticker)
        handler.removeCallbacks(downloadTicker)
        handler.post(downloadTicker)
        PrayerAlarm.scheduleAll(this)
        FridayKahfAlarm.scheduleAll(this)
        KhatmaReminder.maybeNotify(this)
    }

    override fun onPause() {
        visible = false
        handler.removeCallbacks(downloadTicker)
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    companion object {
        /**
         * Whether the home screen is in front. A download that finishes while it is
         * open can go straight to Android's installer; one that finishes behind
         * another app waits for the notification, because Android will not let a
         * background app put a screen up.
         */
        @Volatile
        var visible = false
            private set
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

    /** Maghrib on the Friday in front of him, or 0 when today is not Friday. */
    private var kahfUntil = 0L
    private var kahfDayKey = -1
    private var kahfCheckedAt = 0L

    /**
     * The strip is up while the phone's own clock says Friday and has not reached
     * Maghrib yet. Maghrib is the day's own computed time for his place, not a fixed
     * hour, so it moves with the season the way the prayer times do.
     */
    internal fun refreshFridayBanner(now: Long = System.currentTimeMillis()) {
        val strip = findViewById<TextView>(R.id.kahfBanner) ?: return
        val tz = tzOf(prefs.city())
        // The day the phone's own clock is in, not a day worked out from scratch.
        val today = Calendar.getInstance(tz).apply { timeInMillis = now }
        today.set(Calendar.HOUR_OF_DAY, 0)
        today.set(Calendar.MINUTE, 0)
        today.set(Calendar.SECOND, 0)
        today.set(Calendar.MILLISECOND, 0)
        val dayKey = today.get(Calendar.YEAR) * 1000 + today.get(Calendar.DAY_OF_YEAR)
        // Recomputed on a new day and once every half minute, so the strip closes at
        // Maghrib by itself while the screen is open.
        if (dayKey != kahfDayKey || now - kahfCheckedAt > 30_000L) {
            kahfDayKey = dayKey
            kahfCheckedAt = now
            kahfUntil = if (today.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY) {
                val t = timesFor(prefs.city(), prefs.method(), prefs.hanafi(), today)
                when {
                    t == null || !t.valid -> midnight(tz, 1).timeInMillis
                    else -> instantOf(today.timeInMillis, t.maghrib)
                }
            } else 0L
        }
        val show = kahfUntil > now
        if (show != (strip.visibility == View.VISIBLE)) {
            strip.visibility = if (show) View.VISIBLE else View.GONE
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

    
    private fun instantOf(midnightMillis: Long, hours: Double): Long =
        midnightMillis + Math.round(hours * 3_600_000.0)

    // ---------- rendering ----------

    /** The place and the calculation the screen is currently drawn from. */
    private fun placeKey(): String {
        val c = prefs.city()
        return "${c.country}|${c.name}|${c.latitude}|${c.longitude}|${prefs.method().name}|${prefs.hanafi()}"
    }

    private var renderedPlace: String? = null

    private fun render() {
        renderedPlace = placeKey()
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
            val rowSp = (19.5f + prefs.fontStep() * 2f).coerceIn(13f, 24f)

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
                word.textSize = (12.5f + prefs.fontStep()).coerceIn(9f, 18f)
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
            nameView.textSize = (19.5f + prefs.fontStep() * 2f).coerceIn(13f, 24f)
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
            timeView.textSize = (19.5f + prefs.fontStep() * 2f).coerceIn(13f, 24f)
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
        val leftMs = (targetAt - now).coerceAtLeast(0L)
        // The same words the widget uses, so the card and the widget cannot disagree.
        val countdownText = if (leftMs <= 0L) {
            getString(R.string.now)
        } else {
            CountdownWords.text(this, leftMs)
        }
        tvCountdown.text = CountdownLine.build(this, countdownText, target.name)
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

    private fun digits(n: Int): String {
        val negative = n < 0
        val sb = StringBuilder()
        if (negative) sb.append('-')
        for (c in kotlin.math.abs(n).toString()) sb.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        return sb.toString()
    }

    
    private fun pickCountry() {
        CityPicker.open(this, prefs) {
            render()
            PrayerAlarm.scheduleAll(this)
        }
    }

    
    }
