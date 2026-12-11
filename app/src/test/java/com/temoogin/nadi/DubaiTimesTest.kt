package com.temoogin.nadi

import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/** Prints the Dubai times the app computes, for each method, for today. */
class DubaiTimesTest {

    private fun fmt(h: Double): String {
        val total = Math.round(h * 60.0).toInt()
        return "%02d:%02d".format(total / 60, total % 60)
    }

    private fun run(city: City, method: CalcMethod, hanafi: Boolean = false): DayTimes? {
        val tz = TimeZone.getTimeZone(city.timeZone)
        val cal = Calendar.getInstance(tz)
        val offset = tz.getOffset(cal.timeInMillis) / 3_600_000.0
        return PrayerMath.forDate(
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH),
            city.latitude, city.longitude, offset,
            PrayerMath.Settings(
                fajrAngle = method.fajrAngle,
                ishaAngle = if (method.ishaAngle <= 0.0) 17.5 else method.ishaAngle,
                asrFactor = if (hanafi) 2.0 else 1.0
            )
        )
    }

    private fun city(name: String): City {
        // the same bundled list the app reads, straight from the asset
        for (line in java.io.File("src/main/assets/cities.tsv").readLines()) {
            val p = line.split('\t')
            if (p.size >= 7 && p[0] == name) {
                return City("", p[0], p[3].toDouble(), p[4].toDouble(), p[5], p[2], p[6].toInt(), p[1])
            }
        }
        error("no such city: $name")
    }

    @Test
    fun dubai() {
        val dubai = city("دبي")
        val egyptian = run(dubai, CalcMethod.EGYPTIAN)!!
        val uae = run(dubai, CalcMethod.DUBAI)!!
        val umm = run(dubai, CalcMethod.UMM_AL_QURA)!!
        println("DUBAI today  egyptian(fajr19.5/isha17.5): fajr=${fmt(egyptian.fajr)} dhuhr=${fmt(egyptian.dhuhr)} asr=${fmt(egyptian.asr)} maghrib=${fmt(egyptian.maghrib)} isha=${fmt(egyptian.isha)}")
        println("DUBAI today  dubai(18.2/18.2):            fajr=${fmt(uae.fajr)} dhuhr=${fmt(uae.dhuhr)} asr=${fmt(uae.asr)} maghrib=${fmt(uae.maghrib)} isha=${fmt(uae.isha)}")
        println("DUBAI today  umm_al_qura raw(17.5 isha):   fajr=${fmt(umm.fajr)} maghrib=${fmt(umm.maghrib)} isha=${fmt(umm.isha)}")
        println("DUBAI today  umm_al_qura by 90min:         isha=${fmt(PrayerMath.fixHour(umm.maghrib + 1.5))}")
        val df = (uae.fajr - egyptian.fajr) * 60
        val di = (uae.isha - egyptian.isha) * 60
        println("DELTA dubai-vs-egyptian: fajr=${"%.1f".format(df)} min  isha=${"%.1f".format(di)} min")
        println("DEFAULT METHOD (no saved choice): ${CalcMethod.byId(null).id}")
        println("UAE CITIES: " + java.io.File("src/main/assets/cities.tsv").readLines()
            .map { it.split('\t') }.filter { it.size >= 7 && it[2] == "AE" }
            .map { it[0] }.joinToString())
        println("UAE DEFAULT METHOD: ${CalcMethod.forCountry("AE").id}")
    }
}
