package com.temoogin.nadi

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Prayer times for one day, in local decimal hours.
 *
 * The calculation follows the Egyptian General Authority of Survey, which is
 * what is used in Egypt: the dawn prayer at 19.5 degrees below the horizon and
 * the night prayer at 17.5 degrees. Asr uses the standard shadow factor of one.
 * No network, no tables, no dependency: the sun's position is computed from the
 * date, which is what makes the app work offline for any day the user opens it.
 */
data class DayTimes(
    val fajr: Double,
    val sunrise: Double,
    val dhuhr: Double,
    val asr: Double,
    val maghrib: Double,
    val isha: Double,
    /** False when the sun never rises or never sets, so no honest times exist. */
    val valid: Boolean = true,
    /** True when fajr or isha came from the one-seventh-of-the-night rule. */
    val usedNightRule: Boolean = false
) {
    /** All six in order, for lists and for finding the next one. */
    fun all(): List<Pair<String, Double>> = listOf(
        "fajr" to fajr,
        "sunrise" to sunrise,
        "dhuhr" to dhuhr,
        "asr" to asr,
        "maghrib" to maghrib,
        "isha" to isha
    )
}

object PrayerMath {

    /** Egyptian General Authority: dawn 19.5 degrees, night 17.5 degrees. */
    const val FAJR_ANGLE = 19.5
    const val ISHA_ANGLE = 17.5

    /**
     * How a calculation is set up: the two twilight angles, the shadow factor
     * for asr, and any minute adjustments the user wants on a single prayer.
     */
    data class Settings(
        val fajrAngle: Double = FAJR_ANGLE,
        val ishaAngle: Double = ISHA_ANGLE,
        val asrFactor: Double = 1.0,
        val adjustFajr: Int = 0,
        val adjustDhuhr: Int = 0,
        val adjustAsr: Int = 0,
        val adjustMaghrib: Int = 0,
        val adjustIsha: Int = 0
    )

    /** The sun's centre sits this far below the horizon at rise and set. */
    private const val HORIZON_ANGLE = 0.833

    /**
     * @param year/month/day the local calendar date.
     * @param latitude degrees, north positive.
     * @param longitude degrees, east positive.
     * @param tzHours the offset from UTC in hours for that date, including any
     *        daylight saving the device's zone applies.
     */
    fun forDate(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        tzHours: Double,
        settings: Settings = Settings()
    ): DayTimes {
        val jd = julian(year, month, day) - longitude / (15.0 * 24.0)
        val sun = sunPosition(jd)
        val dhuhr = fixHour(12.0 + tzHours - longitude / 15.0 - sun.eqt)

        // The horizon itself can be out of reach above the polar circles: the sun
        // may not rise or set at all. In that case no time is honest, and saying
        // so is better than printing a number.
        val horizonAngle = hourAngle(HORIZON_ANGLE, sun.decl, latitude)
            ?: return DayTimes(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, valid = false)

        val sunrise = dhuhr - horizonAngle
        val maghrib = dhuhr + horizonAngle
        val asr = dhuhr + asrHourAngle(sun.decl, latitude, settings.asrFactor)

        // Night length as the gap between sunset and the next sunrise, which is
        // what the one-seventh rule is defined on.
        val night = 24.0 - (maghrib - sunrise)
        val seventh = night / 7.0

        var usedNightRule = false
        val fajrAngle = hourAngle(settings.fajrAngle, sun.decl, latitude)
        val fajr = if (fajrAngle != null) {
            dhuhr - fajrAngle
        } else {
            usedNightRule = true
            sunrise - seventh
        }
        val ishaAngle = hourAngle(settings.ishaAngle, sun.decl, latitude)
        val isha = if (ishaAngle != null) {
            dhuhr + ishaAngle
        } else {
            usedNightRule = true
            maghrib + seventh
        }

        fun shift(hours: Double, minutes: Int): Double = fixHour(hours + minutes / 60.0)
        return DayTimes(
            fajr = shift(fajr, settings.adjustFajr),
            sunrise = fixHour(sunrise),
            dhuhr = shift(dhuhr, settings.adjustDhuhr),
            asr = shift(asr, settings.adjustAsr),
            maghrib = shift(maghrib, settings.adjustMaghrib),
            isha = shift(isha, settings.adjustIsha),
            valid = true,
            usedNightRule = usedNightRule
        )
    }

    private data class Sun(val decl: Double, val eqt: Double)

    /** Declination in radians and the equation of time in hours. */
    private fun sunPosition(jd: Double): Sun {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(rad(g)) + 0.020 * sin(rad(2 * g)))
        val e = 23.439 - 0.00000036 * d
        val decl = asin(sin(rad(e)) * sin(rad(l)))
        val eqt = q / 15.0 - fixHour(deg(atan2(cos(rad(e)) * sin(rad(l)), cos(rad(l)))) / 15.0)
        return Sun(decl, eqt)
    }

    /**
     * Hours between the meridian and the sun reaching [angle] below the horizon,
     * or null when the sun never gets there on this date at this latitude.
     */
    private fun hourAngle(angle: Double, decl: Double, latitude: Double): Double? {
        val lat = rad(latitude)
        val numerator = -sin(rad(angle)) - sin(decl) * sin(lat)
        val denominator = cos(decl) * cos(lat)
        if (denominator == 0.0) return null
        val ratio = numerator / denominator
        if (ratio > 1.0 || ratio < -1.0) return null
        return deg(acos(ratio)) / 15.0
    }

    /** Asr: when a shadow is [factor] times the object's own length plus its noon shadow. */
    private fun asrHourAngle(decl: Double, latitude: Double, factor: Double): Double {
        val lat = rad(latitude)
        val angle = atan(1.0 / (factor + tan(abs(lat - decl))))
        val numerator = sin(angle) - sin(decl) * sin(lat)
        val denominator = cos(decl) * cos(lat)
        val ratio = (numerator / denominator).coerceIn(-1.0, 1.0)
        return deg(acos(ratio)) / 15.0
    }

    /** Julian day for a Gregorian date at 00:00. */
    private fun julian(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + a / 4
        return (365.25 * (y + 4716)).toInt() +
            (30.6001 * (m + 1)).toInt() +
            day + b - 1524.5
    }

    private fun rad(deg: Double): Double = deg * Math.PI / 180.0
    private fun deg(rad: Double): Double = rad * 180.0 / Math.PI

    private fun fixAngle(a: Double): Double {
        val r = a % 360.0
        return if (r < 0) r + 360.0 else r
    }

    /** Keeps a clock time inside one day, in hours. */
    /**
     * The instant of a wall-clock hour on a day whose local midnight is [midnightMillis].
     * The naive sum assumes the day's offset held all day; on the two days a year when
     * it does not, the difference between the offset at midnight and the offset at the
     * prayer is exactly the hour it is out by, so it is put back here.
     */
    fun instantOf(midnightMillis: Long, hours: Double, tz: java.util.TimeZone): Long {
        val naive = midnightMillis + Math.round(hours * 3_600_000.0)
        return naive + (tz.getOffset(midnightMillis) - tz.getOffset(naive))
    }

    fun fixHour(h: Double): Double {
        val r = h % 24.0
        return if (r < 0) r + 24.0 else r
    }
}
