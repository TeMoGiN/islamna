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
import com.google.android.material.button.MaterialButton
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor

private const val REQ_LOCATION = 2

/** سورة الكهف, the surah the Friday strip opens. */
private const val KAHF_SURAH = 18

class MainActivity : SimpleBase() {

    private lateinit var prefs: Prefs
    private lateinit var tvNextName: TextView
    private lateinit var tvCountdown: TextView

    /** The prayer the card is counting to, so the row can mark it again when the sky changes. */
    private var nextKeyShown: String? = null
    private lateinit var tvNextTime: TextView
    private lateinit var listTimes: LinearLayout
    private lateinit var prayerLogLine: TextView
    private lateinit var prayerPills: LinearLayout
    private lateinit var prayerWeek: LinearLayout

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
        Accent.apply(this)
        prefs = Prefs(this)
        setContentView(R.layout.activity_main)
        buildAdhanCard()
        BottomNav.attach(this, BottomNav.HOME)

        // سجل الصلاة: five pills he ticks himself, and the run of complete days under
        // them. Everything stays on the phone.
        prayerLogLine = findViewById(R.id.tvPrayerLogLine)
        prayerPills = findViewById(R.id.rowPrayerPills)
        prayerWeek = findViewById(R.id.rowPrayerWeek)
        buildPrayerPills()

        // آية اليوم: from the mushaf already on the phone, so the card costs nothing
        // and works with the radio off. Gone when the text is not readable.
        DailyVerse.today(this)?.let { (text, verse) ->
            val card = findViewById<android.view.View>(R.id.cardAyah)
            card.visibility = View.VISIBLE
            findViewById<TextView>(R.id.tvDailyAyah).text = text
            val name = Quran.index(this).firstOrNull { it.number == verse.surah }?.name ?: ""
            findViewById<TextView>(R.id.tvDailyAyahRef).text =
                getString(R.string.ayah_of_day_ref, name, arabicDigits(verse.ayah))
            // الضغط على الآية يفتح تفسيرها: نفس شاشة التفسير اللي التطبيق بيبنيها،
            // وبتاخد الآية المعروضة نفسها، فمافيش باب مؤقت يتشال بعدين.
            card.setOnClickListener {
                startActivity(
                    Intent(this, TafsirActivity::class.java)
                        .putExtra(TafsirActivity.EXTRA_SURAH, verse.surah)
                        .putExtra(TafsirActivity.EXTRA_AYAH, verse.ayah)
                )
            }
        }

        // مدخل رمضان: سطر الحالة على اليمين، والضغط يفتح شاشة رمضان كاملة.
        // خطة الحفظ: ورد اليوم والمراجعة المستحقة، والضغط يفتح الخطة.
        // حديث اليوم: من الأربعين النووية اللي في التطبيق، والضغط يفتح الحديث نفسه.
        run {
            val item = DailyHadith.today(this)
            if (item != null) {
                val card = findViewById<android.view.View>(R.id.cardHadith)
                card.visibility = View.VISIBLE
                findViewById<TextView>(R.id.tvDailyHadith).text = item.text
                findViewById<TextView>(R.id.tvDailyHadithRef).text = getString(
                    R.string.hadith_of_day_ref, item.title, TimeFormat.arabic(item.n)
                )
                card.setOnClickListener {
                    startActivity(
                        Intent(this, NawawiActivity::class.java)
                            .putExtra(NawawiActivity.EXTRA_NUMBER, item.n)
                    )
                }
            }
        }

        // خطة الحفظ: الكارت بيظهر دايمًا بحالة مفهومة — مفيش خطة، أو خطة وورد
        // اليوم، أو خطة خلصت سورتها. ما ينفعش يطلع فاضي في أي حالة.
        run {
            val card = findViewById<android.view.View>(R.id.cardPlan)
            val line = findViewById<TextView>(R.id.tvPlanLine)
            val sub = findViewById<TextView>(R.id.tvPlanSub)
            val plan = Memorise.plan(this)
            if (plan == null) {
                line.text = getString(R.string.memorise_home_start)
                sub.text = getString(R.string.memorise_home_start_sub)
            } else {
                val portion = Memorise.portion(this, plan)
                val due = Memorise.due(this, plan)
                val name = Quran.index(this).firstOrNull { it.number == plan.surah }?.name
                    ?: getString(R.string.memorise_home_surah_fallback)
                line.text = getString(
                    R.string.memorise_home_line,
                    name,
                    if (portion.isEmpty()) getString(R.string.memorise_home_finished)
                    else TimeFormat.arabic(portion.first()) + "–" + TimeFormat.arabic(portion.last())
                )
                sub.text = getString(
                    R.string.memorise_home_sub,
                    TimeFormat.arabic(due.size),
                    TimeFormat.arabic(Memorise.progress(this, plan))
                )
            }
            card.visibility = View.VISIBLE
            card.setOnClickListener {
                startActivity(Intent(this, MemoriseActivity::class.java))
            }
        }

        // دعاء اليوم: من جوامع الدعاء، والضغط يفتح المجموعة عند الدعاء نفسه.
        run {
            val item = DailyDua.today(this)
            if (item != null) {
                val card = findViewById<android.view.View>(R.id.cardDua)
                card.visibility = View.VISIBLE
                findViewById<TextView>(R.id.tvDailyDua).text = item.text
                findViewById<TextView>(R.id.tvDailyDuaRef).text = getString(R.string.dua_of_day_ref)
                card.setOnClickListener {
                    startActivity(
                        Intent(this, AdhkarActivity::class.java)
                            .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_JAWAMI)
                    )
                }
            }
        }

        findViewById<android.view.View>(R.id.cardRamadan).setOnClickListener {
            startActivity(Intent(this, RamadanActivity::class.java))
        }
        findViewById<TextView>(R.id.tvRamadanCardLine).text = RamadanTools.headline(this)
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
        findViewById<android.view.View>(R.id.cardWirdRow)?.setOnClickListener {
            startActivity(android.content.Intent(this, WirdActivity::class.java))
        }
        findViewById<android.view.View>(R.id.rowMorningAdhkar)?.setOnClickListener {
            startActivity(
                android.content.Intent(this, AdhkarActivity::class.java)
                    .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING)
            )
        }
        findViewById<android.view.View>(R.id.rowAdhanListen)?.setOnClickListener {
            startActivity(android.content.Intent(this, AdhanSoundActivity::class.java))
        }
        findViewById<android.view.View>(R.id.rowContinueReading)?.setOnClickListener {
            startActivity(android.content.Intent(this, MushafActivity::class.java))
        }

        // The six times open their own screen, where the day is laid out in full.
        findViewById<android.view.View>(R.id.rowTodayTimes)?.setOnClickListener {
            startActivity(android.content.Intent(this, PrayerTimesActivity::class.java))
        }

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
        // The check runs quietly, and a quiet check that failed used to leave nothing at
        // all on screen: on a slow connection that is exactly what «الزر لا يطلع» is.
        // A failed check now says so in the same strip, and the tap tries again.
        if (Prefs(this).updateCheckNote() == "failed") {
            banner.text = getString(R.string.update_check_failed_banner)
            banner.visibility = View.VISIBLE
            banner.setOnClickListener {
                banner.visibility = View.GONE
                UpdateFeature.run(this)
            }
        }

        // أيقونة ☰ فوق: الإعدادات. الأقسام ليها زرها في الشريط السفلي، فمافيش
        // داعي تفتح نفس الشاشة من مكانين.
        // ☰: a menu of three — الإعدادات، التحديثات، عن التطبيق — instead of jumping
        // straight into Settings, so the three doors he asked for sit together.
        findViewById<android.view.View>(R.id.btnMenu).setOnClickListener {
            NadiDialog.choice(
                this,
                getString(R.string.menu_title),
                listOf(
                    getString(R.string.settings_title),
                    getString(R.string.updates_title),
                    getString(R.string.about_title)
                ),
                -1
            ) { which ->
                when (which) {
                    0 -> startActivity(android.content.Intent(this, SettingsActivity::class.java))
                    1 -> UpdateFeature.run(this)
                    else -> startActivity(android.content.Intent(this, AboutActivity::class.java))
                }
            }
        }

        render()
        PrayerAlarm.scheduleAll(this)
        // the same for the adhkar: opening the app is enough to book them again
        AdhkarAlarm.scheduleAll(this)
        HomeLayout.apply(this, Prefs(this))
        MemoriseAlarm.schedule(this)
        FridayKahfAlarm.scheduleAll(this)
        askNotificationPermission()
        ensurePlace()
    }

    /** The five prayers as pills: tapped to tick, tapped again to clear. */
    private fun buildPrayerPills() {
        val names = listOf(
            PrayerLog.KEYS[0] to R.string.fajr,
            PrayerLog.KEYS[1] to R.string.dhuhr,
            PrayerLog.KEYS[2] to R.string.asr,
            PrayerLog.KEYS[3] to R.string.maghrib,
            PrayerLog.KEYS[4] to R.string.isha
        )
        prayerPills.removeAllViews()
        for ((key, label) in names) {
            val pill = TextView(this)
            pill.text = getString(label)
            pill.textSize = 12f
            pill.gravity = android.view.Gravity.CENTER
            pill.setPadding(0, dpPill(7), 0, dpPill(7))
            pill.setOnClickListener {
                PrayerLog.setPrayed(this, key, !PrayerLog.prayed(this, key))
                refreshPrayerLog()
            }
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            lp.marginStart = dpPill(2)
            lp.marginEnd = dpPill(2)
            prayerPills.addView(pill, lp)
        }
        refreshPrayerLog()
    }

    private fun refreshPrayerLog() {
        for (i in 0 until prayerPills.childCount) {
            val pill = prayerPills.getChildAt(i) as TextView
            val key = PrayerLog.KEYS[i]
            val on = PrayerLog.prayed(this, key)
            pill.background = androidx.core.content.ContextCompat.getDrawable(
                this, if (on) R.drawable.bg_pill_on else R.drawable.bg_pill_off
            )
            pill.setTextColor(if (on) Accent.color(this, R.attr.nadiOnAccent) else getColor(R.color.tasbih_chip_off_text))
        }
        // The last seven days as seven marks: full for a complete day, half for a
        // partial one, empty for a day with nothing ticked. The list comes today-first
        // and the layout is right-to-left, so today is added first and lands rightmost.
        prayerWeek.removeAllViews()
        for (count in PrayerLog.lastSeven(this)) {
            val mark = View(this)
            mark.background = androidx.core.content.ContextCompat.getDrawable(
                this,
                when {
                    count >= 5 -> R.drawable.bg_dot_full
                    count > 0 -> R.drawable.bg_dot_partial
                    else -> R.drawable.bg_dot_empty
                }
            )
            val lp = LinearLayout.LayoutParams(0, dpPill(9), 1f)
            lp.marginStart = dpPill(3)
            lp.marginEnd = dpPill(3)
            prayerWeek.addView(mark, lp)
        }

        val done = PrayerLog.countToday(this)
        val run = PrayerLog.streak(this)
        prayerLogLine.text = if (run > 0) {
            getString(R.string.prayer_log_line_run, arabicDigits(done), arabicDigits(5), arabicDigits(run))
        } else {
            getString(R.string.prayer_log_line, arabicDigits(done), arabicDigits(5))
        }
    }

    private fun dpPill(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun arabicDigits(n: Int): String {
        val sb = StringBuilder()
        for (c in n.toString()) sb.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        return sb.toString()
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

    /**
     * بطاقة الأذان: while the adhan is sounding this card sits on the home screen with a
     * stop button on it, so silencing it never means pulling the notification shade.
     */
    private var adhanCard: android.view.View? = null
    private val adhanTick = object : Runnable {
        override fun run() {
            val card = adhanCard ?: return
            card.visibility = if (AdhanService.playing) android.view.View.VISIBLE else android.view.View.GONE
            card.postDelayed(this, 700)
        }
    }

    private fun buildAdhanCard() {
        if (adhanCard != null) return
        val card = LinearLayout(this)
        card.orientation = LinearLayout.HORIZONTAL
        card.gravity = Gravity.CENTER_VERTICAL
        card.setBackgroundResource(R.drawable.bg_adhan_card)
        val pad = dp(14)
        card.setPadding(pad, pad, pad, pad)
        card.visibility = android.view.View.GONE
        card.isClickable = true
        card.setOnClickListener { stopAdhanNow() }

        val line = TextView(this)
        line.text = getString(R.string.adhan_card_line)
        line.textSize = 15f
        line.setTypeface(line.typeface, android.graphics.Typeface.BOLD)
        line.setTextColor(getColor(R.color.tezhip_ink))
        card.addView(line, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val stop = TextView(this)
        stop.text = getString(R.string.adhan_card_stop)
        stop.textSize = 15f
        stop.setTypeface(stop.typeface, android.graphics.Typeface.BOLD)
        stop.gravity = Gravity.CENTER
        stop.setPadding(dp(18), dp(12), dp(18), dp(12))
        stop.setBackgroundResource(R.drawable.bg_pill_on)
        stop.setTextColor(Accent.color(this, R.attr.nadiOnAccent))
        stop.isClickable = true
        stop.setOnClickListener { stopAdhanNow() }
        card.addView(stop)

        val params = android.widget.FrameLayout.LayoutParams(
            android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
            android.widget.FrameLayout.LayoutParams.WRAP_CONTENT
        )
        params.gravity = Gravity.BOTTOM
        params.setMargins(dp(12), 0, dp(12), dp(84))
        (findViewById<android.view.ViewGroup>(android.R.id.content)).addView(card, params)
        adhanCard = card
    }

    private fun stopAdhanNow() {
        startService(
            android.content.Intent(this, AdhanService::class.java).setAction(AdhanService.ACTION_STOP)
        )
        adhanCard?.visibility = android.view.View.GONE
    }

    override fun onResume() {
        visible = true
        adhanCard?.let { it.post(adhanTick) }
        UpdateFeature.offerInstall(this)
        super.onResume()
        Accent.check(this)
        // A city or a method changed on another screen while this one was in the
        // background: the times, the countdown and the widget all follow it.
        if (renderedPlace != null && renderedPlace != placeKey()) {
            render()
            PrayerAlarm.scheduleAll(this)
            PrayerWidgetProvider.refresh(this)
            AyahWidgetProvider.refresh(this)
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
        adhanCard?.removeCallbacks(adhanTick)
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
        // Noon, not midnight: a clock change lands in the small hours in every zone
        // that has one, so noon is past it.
        val offset = tz.getOffset(cal.timeInMillis + 12L * 3_600_000L) / 3_600_000.0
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
        PrayerMath.instantOf(midnightMillis, hours, TimeZone.getTimeZone(prefs.city().timeZone))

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
        panelIsDark = Sky.override?.dark ?: if (Prefs(this).dark()) true else {
            val c = java.util.Calendar.getInstance()
            Sky.forHours(c.get(java.util.Calendar.HOUR_OF_DAY) +
                c.get(java.util.Calendar.MINUTE) / 60.0, t).dark
        }
        if (t == null || !t.valid) {
            tvNextName.text = getString(R.string.err_unknown)
            tvCountdown.text = ""
            listTimes.removeAllViews()
            return
        }
        slots = buildSlots(t)

        // the Hijri date under the heading, from the phone's own Umm al-Qura calendar
        // The approved header carries the weekday and the place beside the Hijri date.
        val cityNow = prefs.city()
        findViewById<TextView>(R.id.tvHomeDate)?.text = dateWords() + " · " + cityNow.name

        // الورد: his own count, and the bar filled by the same fraction.
        val wirdTarget = Wird.target(this)
        val wirdRead = Wird.readToday(this)
        findViewById<TextView>(R.id.tvWirdLine)?.text = if (wirdTarget > 0)
            "${digits(wirdRead)} من ${digits(wirdTarget)} صفحات" else "لا ورد بعد"
        findViewById<android.view.View>(R.id.wirdBar)?.let { bar ->
            val width = findViewById<android.view.View>(R.id.cardWirdRow)?.width ?: 0
            val share = if (wirdTarget > 0) wirdRead.toFloat() / wirdTarget else 0f
            bar.layoutParams = (bar.layoutParams as android.widget.LinearLayout.LayoutParams).apply {
                this.width = (width * share.coerceIn(0f, 1f)).toInt()
            }
            bar.requestLayout()
        }

        // متابعة القراءة: the page he left the mushaf at.
        val page = prefs.bookmarkPage()
        findViewById<TextView>(R.id.tvContinuePage)?.text =
            if (page > 0) "الصفحة ${digits(page)} من المصحف" else "لم تبدأ القراءة بعد"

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
            if (panelDark()) 0xFFF3E7C8.toInt() else Accent.color(this),
            if (panelDark()) 0xFF9FB0B8.toInt() else getColor(R.color.nadi_text_secondary),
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
                if (isNext) Accent.color(this)
                else getColor(if (s.isPrayer) R.color.nadi_text else R.color.nadi_text_secondary)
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
                icon.accentColor = if (panelDark()) 0xFFF3E7C8.toInt() else Accent.color(this)
                icon.quietColor =
                    if (panelDark()) 0xFF9FB0B8.toInt() else getColor(R.color.nadi_text_secondary)
                mark.addView(icon, LinearLayout.LayoutParams(side, side))

                val word = TextView(this)
                word.text = getString(if (on) R.string.alarm_on else R.string.alarm_off)
                word.textSize = (12.5f + prefs.fontStep()).coerceIn(9f, 18f)
                word.setTextColor(
                    if (on) (if (panelDark()) 0xFFF3E7C8.toInt() else Accent.color(this))
                    else (if (panelDark()) 0xFF9FB0B8.toInt() else getColor(R.color.nadi_text_secondary))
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
            timeView.setTextColor(if (isNext) Accent.color(this) else getColor(R.color.nadi_text))
            if (isNext) timeView.setTypeface(timeView.typeface, android.graphics.Typeface.BOLD)
            row.addView(timeView)

            if (passed) {
                nameView.alpha = 0.5f
                timeView.alpha = 0.5f
            }
            listTimes.addView(row)

            val line = View(this)
            line.setBackgroundColor(Accent.color(this, R.attr.nadiOutline))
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
            nameView.setTextColor(Accent.color(this))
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
            timeView.setTextColor(Accent.color(this))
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
        // The approved line carries the words alone; the prayer is named beside them.
        tvCountdown.text = countdownText
        paintSky(now, tz)
    }

    /** The sky behind the card follows the sun, so the card reads as the hour it is. */
    private fun paintSky(now: Long, tz: TimeZone) {
        val cal = Calendar.getInstance(tz)
        cal.timeInMillis = now
        val hour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0 +
            cal.get(Calendar.SECOND) / 3600.0
        // ليل التطبيق يغلب الساعة: في السمة الليلية مايظهرش بانل نهاري فاتح.
        val look = Sky.override
            ?: if (Prefs(this).dark()) Sky.NIGHT_PANEL else Sky.forHours(hour, dayTimes)
        // The next prayer is a plain block in the approved design: there is no sky card
        // to paint any more, and the ink below is all the look decides.
        val ink = if (look.dark) 0xFFF7F3E9.toInt() else 0xFF15201A.toInt()
        val dim = if (look.dark) 0xFFC9D3E2.toInt() else 0xFF5E6F65.toInt()
        // On the dark hero panel the accent has to be its pale form; in a themed
        // app that pale form follows the accent too, so no green survives a teal theme.
        // على البانل الغامق مايطلعش أخضر على فاتح: العدّاد والهلال بلون فاتح واضح.
        val accent = if (look.dark) 0xFFF3E7C8.toInt() else Accent.color(this)
        findViewById<TextView>(R.id.tvNextLabel).setTextColor(dim)
        TodayLine.recolor(findViewById(R.id.rowTodayTimes), ink, dim, accent, nextKeyShown)
        findViewById<TextView>(R.id.tvTimesHint)?.setTextColor(dim)
        tvNextName.setTextColor(ink)
        tvNextTime.setTextColor(dim)
        tvCountdown.setTextColor(if (look.dark) 0xFFF7F3E9.toInt() else accent)
    }

    // On the dark hero panel the adhan crescents and their word have to be light ink:
    // a green disc on a deep green ground disappears.
    private fun panelDark(): Boolean = panelIsDark

    /** Set by render() from the same look paintSky will use, so the ink matches the ground. */
    private var panelIsDark: Boolean = false

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    // ---------- pickers ----------

    /** «الخميس ٣١ ديسمبر ٢٠٢٦» in the interface's own digits. */
    private fun dateWords(): String {
        val fmt = java.text.SimpleDateFormat("EEEE d MMMM yyyy", Locale("ar"))
        return TimeFormat.arabicDigits(fmt.format(java.util.Date()))
    }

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
