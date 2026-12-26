package com.temoogin.nadi

import android.content.Context
import android.icu.util.Calendar as IcuCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import java.text.SimpleDateFormat
import java.util.Calendar as GregorianCalendar
import java.util.Date
import java.util.Locale

/**
 * أدوات رمضان: كل رقم على شاشة رمضان يخرج من الجهاز نفسه — التقويم الهجري من تقويم الهاتف
 * (أم القرى)، والأوقات من نفس حساب الشمس الذي تعتمده شاشة الصلاة. لا شيء يُنزَّل من الشبكة،
 * فالشاشة تعمل في وضع الطيران كما تعمل في غيره.
 */
object RamadanTools {

    private val arabic = ULocale("ar-u-ca-islamic-umalqura")

    /** أين نحن من رمضان: اليوم منه إن كنا فيه، أو ما بقي عليه. */
    data class Position(val inRamadan: Boolean, val day: Int, val daysLeft: Int)

    fun position(): Position {
        val calendar = IcuCalendar.getInstance(TimeZone.getDefault(), arabic)
        val month = calendar.get(IcuCalendar.MONTH) // ٨ = رمضان، والشهور تبدأ من صفر
        val day = calendar.get(IcuCalendar.DAY_OF_MONTH)
        if (month == 8) return Position(true, day, 0)
        return Position(false, 0, Ramadan.daysUntil() ?: 0)
    }

    /**
     * سطر الحالة: «اليوم ٥ من رمضان» أو «باقي ١٢ يومًا على رمضان»، بصيغة العدد الصحيحة.
     * الشاشتان (الرئيسية ورمضان) تقرآن من هنا، فلا يظهر رقمان مختلفان في مكانين.
     */
    fun headline(context: Context): String {
        val position = position()
        return when {
            position.inRamadan ->
                context.getString(R.string.ramadan_day, TimeFormat.arabic(position.day))
            position.daysLeft == 1 -> context.getString(R.string.ramadan_left_one)
            position.daysLeft == 2 -> context.getString(R.string.ramadan_left_two)
            position.daysLeft in 3..10 ->
                context.getString(R.string.ramadan_left_few, TimeFormat.arabic(position.daysLeft))
            else ->
                context.getString(R.string.ramadan_left_many, TimeFormat.arabic(position.daysLeft))
        }
    }

    /** يوم من الشهر: رقمه الهجري، وتاريخه الميلادي، ووقتا السحور والإفطار. */
    data class MonthDay(val hijriDay: Int, val date: String, val suhoor: Double, val iftar: Double)

    /** صوم تطوع قادم: اسمه، وتاريخه كما يُقرأ. */
    data class VoluntaryFast(val nameRes: Int, val date: String)

    /** سحور اليوم وفطره، أو null إن كان المكان لا تُحسب له أوقات. */
    fun todayTimes(context: Context): Pair<Double, Double>? {
        val today = GregorianCalendar.getInstance()
        today.timeInMillis = System.currentTimeMillis()
        return timesFor(context, today)
    }

    /** الشهر كله: تسعة وعشرون يومًا أو ثلاثون، بقدر ما يقول تقويم الهاتف. */
    fun timetable(context: Context): List<MonthDay> {
        val start = ramadanStart() ?: return emptyList()
        val out = ArrayList<MonthDay>()
        val day = GregorianCalendar.getInstance()
        day.timeInMillis = start
        for (i in 0 until 30) {
            val hijri = IcuCalendar.getInstance(TimeZone.getDefault(), arabic)
            hijri.timeInMillis = day.timeInMillis
            if (hijri.get(IcuCalendar.MONTH) != 8) break
            val times = timesFor(context, day)
            if (times != null) {
                out.add(
                    MonthDay(
                        hijri.get(IcuCalendar.DAY_OF_MONTH),
                        shortDate(day.timeInMillis),
                        times.first,
                        times.second
                    )
                )
            }
            day.add(GregorianCalendar.DAY_OF_MONTH, 1)
        }
        return out
    }

    /** أول يوم من رمضان القادم، أو أول الشهر الجاري إن كنا فيه. */
    private fun ramadanStart(): Long? {
        val calendar = IcuCalendar.getInstance(TimeZone.getDefault(), arabic)
        val now = System.currentTimeMillis()
        calendar.timeInMillis = now
        if (calendar.get(IcuCalendar.MONTH) == 8) {
            while (calendar.get(IcuCalendar.DAY_OF_MONTH) > 1) {
                calendar.add(IcuCalendar.DAY_OF_MONTH, -1)
            }
            return calendar.timeInMillis
        }
        for (offset in 0..400) {
            calendar.timeInMillis = now + offset * 86_400_000L
            if (calendar.get(IcuCalendar.MONTH) == 8 && calendar.get(IcuCalendar.DAY_OF_MONTH) == 1) {
                return calendar.timeInMillis
            }
        }
        return null
    }

    /**
     * صيام التطوع القادم: الاثنين والخميس، والأيام البيض، وعرفة، وعاشوراء، وست من شوال.
     * أول موعد لكل واحد منها من تقويم الهاتف، مرتبة بالتاريخ.
     */
    fun voluntaryFasts(): List<VoluntaryFast> {
        val calendar = IcuCalendar.getInstance(TimeZone.getDefault(), arabic)
        val now = System.currentTimeMillis()
        val found = LinkedHashMap<Int, Long>()
        val wanted = listOf(
            R.string.ramadan_fast_mon,
            R.string.ramadan_fast_thu,
            R.string.ramadan_fast_white,
            R.string.ramadan_fast_arafah,
            R.string.ramadan_fast_ashura,
            R.string.ramadan_fast_shawwal
        )
        for (offset in 0..400) {
            val millis = now + offset * 86_400_000L
            calendar.timeInMillis = millis
            val month = calendar.get(IcuCalendar.MONTH)
            val day = calendar.get(IcuCalendar.DAY_OF_MONTH)
            val weekday = calendar.get(IcuCalendar.DAY_OF_WEEK)
            // رمضان نفسه فرض، فلا نعدّ فيه نافلة، والأيام المنهي عنها لا تُصام.
            if (month == 8 || forbidden(month, day)) continue
            if (weekday == IcuCalendar.MONDAY && !found.containsKey(R.string.ramadan_fast_mon)) {
                found[R.string.ramadan_fast_mon] = millis
            }
            if (weekday == IcuCalendar.THURSDAY && !found.containsKey(R.string.ramadan_fast_thu)) {
                found[R.string.ramadan_fast_thu] = millis
            }
            if (day in 13..15 && !found.containsKey(R.string.ramadan_fast_white)) {
                found[R.string.ramadan_fast_white] = millis
            }
            if (month == 11 && day == 9 && !found.containsKey(R.string.ramadan_fast_arafah)) {
                found[R.string.ramadan_fast_arafah] = millis
            }
            if (month == 0 && day == 10 && !found.containsKey(R.string.ramadan_fast_ashura)) {
                found[R.string.ramadan_fast_ashura] = millis
            }
            if (month == 9 && day == 2 && !found.containsKey(R.string.ramadan_fast_shawwal)) {
                found[R.string.ramadan_fast_shawwal] = millis
            }
            if (found.size == wanted.size) break
        }
        return found.entries
            .sortedBy { it.value }
            .map { VoluntaryFast(it.key, longDate(it.value)) }
    }

    /** الأيام التي لا يُصام فيها: العيدان وأيام التشريق. */
    private fun forbidden(month: Int, day: Int): Boolean =
        (month == 9 && day == 1) || (month == 11 && day in 10..13)

    private fun timesFor(context: Context, day: GregorianCalendar): Pair<Double, Double>? {
        val prefs = Prefs(context)
        val city = prefs.city()
        val zone = java.util.TimeZone.getTimeZone(city.timeZone)
        val offset = zone.getOffset(day.timeInMillis) / 3_600_000.0
        val method = prefs.method()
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
        val times = PrayerMath.forDate(
            day.get(GregorianCalendar.YEAR),
            day.get(GregorianCalendar.MONTH) + 1,
            day.get(GregorianCalendar.DAY_OF_MONTH),
            city.latitude,
            city.longitude,
            offset,
            settings
        )
        if (!times.valid) return null
        return times.fajr to times.maghrib
    }

    private fun locale(): Locale =
        if (Locale.getDefault().language.startsWith("ar")) Locale("ar") else Locale.ENGLISH

    private fun shortDate(millis: Long): String =
        SimpleDateFormat("d MMMM", locale()).format(Date(millis))

    private fun longDate(millis: Long): String =
        SimpleDateFormat("EEEE d MMMM", locale()).format(Date(millis))
}

/**
 * قائمة عبادات رمضان: علامة لكل عبادة في اليوم، تُحفظ باسم اليوم نفسه، فيبدأ كل يوم
 * من جديد وحده دون أن يمسح شيئًا. تُحفظ في ملف تفضيلات مستقل، فتشملها النسخة الاحتياطية.
 */
object RamadanCheck {

    private const val SP = "nadi_ramadan"

    /** المفاتيح الستة، بترتيب عرضها. */
    val KEYS = listOf("quran", "adhkar", "sawm", "qiyam", "sadaqa", "sila")

    fun done(context: Context, key: String): Boolean =
        sp(context).getBoolean(dayKey() + "|" + key, false)

    fun toggle(context: Context, key: String) {
        val now = !done(context, key)
        sp(context).edit().putBoolean(dayKey() + "|" + key, now).commit()
    }

    fun count(context: Context): Int = KEYS.count { done(context, it) }

    private fun sp(context: Context) =
        context.getSharedPreferences(SP, Context.MODE_PRIVATE)

    private fun dayKey(): String =
        java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
            .apply { timeZone = java.util.TimeZone.getDefault() }
            .format(Date())
}
