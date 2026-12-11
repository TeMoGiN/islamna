package com.temoogin.nadi

/**
 * The calculation methods people actually ask for, each with the twilight
 * angles its authority publishes. The user picks one; the maths is the same.
 */
enum class CalcMethod(
    val id: String,
    val label: String,
    val fajrAngle: Double,
    val ishaAngle: Double
) {
    EGYPTIAN("egyptian", "الهيئة المصرية العامة للمساحة", 19.5, 17.5),
    UMM_AL_QURA("umm_al_qura", "أم القرى (مكة المكرمة)", 18.5, 0.0),
    MUSLIM_WORLD_LEAGUE("mwl", "رابطة العالم الإسلامي", 18.0, 17.0),
    ISNA("isna", "الجمعية الإسلامية لأمريكا الشمالية", 15.0, 15.0),
    KARACHI("karachi", "جامعة العلوم الإسلامية بكراتشي", 18.0, 18.0),
    DUBAI("dubai", "دبي", 18.2, 18.2),
    KUWAIT("kuwait", "الكويت", 18.0, 17.5),
    QATAR("qatar", "قطر", 18.0, 0.0),
    SINGAPORE("singapore", "سنغافورة", 20.0, 18.0),
    TURKEY("turkey", "تركيا (ديانت)", 18.0, 17.0);

    companion object {
        fun byId(id: String?): CalcMethod = values().firstOrNull { it.id == id } ?: EGYPTIAN
    }
}

/** A place the app can compute for, held as coordinates so nothing needs the network. */
data class City(
    val country: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timeZone: String
)

/** A starter list of cities across the countries people ask for most. */
object Cities {
    val all: List<City> = listOf(
        City("مصر", "الإسكندرية", 31.2001, 29.9187, "Africa/Cairo"),
        City("مصر", "القاهرة", 30.0444, 31.2357, "Africa/Cairo"),
        City("مصر", "الجيزة", 30.0131, 31.2089, "Africa/Cairo"),
        City("مصر", "المنصورة", 31.0409, 31.3785, "Africa/Cairo"),
        City("مصر", "أسيوط", 27.1809, 31.1837, "Africa/Cairo"),
        City("مصر", "أسوان", 24.0889, 32.8998, "Africa/Cairo"),
        City("السعودية", "مكة المكرمة", 21.4225, 39.8262, "Asia/Riyadh"),
        City("السعودية", "المدينة المنورة", 24.4686, 39.6142, "Asia/Riyadh"),
        City("السعودية", "الرياض", 24.7136, 46.6753, "Asia/Riyadh"),
        City("السعودية", "جدة", 21.4858, 39.1925, "Asia/Riyadh"),
        City("الإمارات", "دبي", 25.2048, 55.2708, "Asia/Dubai"),
        City("الإمارات", "أبوظبي", 24.4539, 54.3773, "Asia/Dubai"),
        City("الكويت", "مدينة الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        City("قطر", "الدوحة", 25.2854, 51.5310, "Asia/Qatar"),
        City("البحرين", "المنامة", 26.2285, 50.5860, "Asia/Bahrain"),
        City("عمان", "مسقط", 23.5880, 58.3829, "Asia/Muscat"),
        City("الأردن", "عمّان", 31.9454, 35.9284, "Asia/Amman"),
        City("فلسطين", "القدس", 31.7683, 35.2137, "Asia/Jerusalem"),
        City("فلسطين", "غزة", 31.5017, 34.4668, "Asia/Gaza"),
        City("لبنان", "بيروت", 33.8938, 35.5018, "Asia/Beirut"),
        City("سوريا", "دمشق", 33.5138, 36.2765, "Asia/Damascus"),
        City("العراق", "بغداد", 33.3152, 44.3661, "Asia/Baghdad"),
        City("اليمن", "صنعاء", 15.3694, 44.1910, "Asia/Aden"),
        City("السودان", "الخرطوم", 15.5007, 32.5599, "Africa/Khartoum"),
        City("ليبيا", "طرابلس", 32.8872, 13.1913, "Africa/Tripoli"),
        City("تونس", "تونس", 36.8065, 10.1815, "Africa/Tunis"),
        City("الجزائر", "الجزائر", 36.7538, 3.0588, "Africa/Algiers"),
        City("المغرب", "الدار البيضاء", 33.5731, -7.5898, "Africa/Casablanca"),
        City("المغرب", "الرباط", 34.0209, -6.8416, "Africa/Casablanca"),
        City("موريتانيا", "نواكشوط", 18.0735, -15.9582, "Africa/Nouakchott"),
        City("الصومال", "مقديشو", 2.0469, 45.3182, "Africa/Mogadishu"),
        City("تركيا", "إسطنبول", 41.0082, 28.9784, "Europe/Istanbul"),
        City("تركيا", "أنقرة", 39.9334, 32.8597, "Europe/Istanbul"),
        City("باكستان", "كراتشي", 24.8607, 67.0011, "Asia/Karachi"),
        City("باكستان", "لاهور", 31.5204, 74.3587, "Asia/Karachi"),
        City("الهند", "دلهي", 28.6139, 77.2090, "Asia/Kolkata"),
        City("إندونيسيا", "جاكرتا", -6.2088, 106.8456, "Asia/Jakarta"),
        City("ماليزيا", "كوالالمبور", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        City("سنغافورة", "سنغافورة", 1.3521, 103.8198, "Asia/Singapore"),
        City("بريطانيا", "لندن", 51.5074, -0.1278, "Europe/London"),
        City("فرنسا", "باريس", 48.8566, 2.3522, "Europe/Paris"),
        City("ألمانيا", "برلين", 52.5200, 13.4050, "Europe/Berlin"),
        City("أمريكا", "نيويورك", 40.7128, -74.0060, "America/New_York"),
        City("أمريكا", "شيكاغو", 41.8781, -87.6298, "America/Chicago"),
        City("كندا", "تورونتو", 43.6532, -79.3832, "America/Toronto")
    )

    fun countries(): List<String> = all.map { it.country }.distinct()

    fun inCountry(country: String): List<City> = all.filter { it.country == country }

    fun default(): City = all.first()
}
