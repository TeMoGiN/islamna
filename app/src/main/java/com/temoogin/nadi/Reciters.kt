package com.temoogin.nadi

import android.content.Context

/**
 * الاستماع للقرآن: القراء وعناوين الملفات.
 *
 * Same sources as the listening app we compared with: per-ayah mp3 files from
 * everyayah.com for the reciters it carries, and the Islamic Network CDN for the rest.
 * No audio ships inside the app; a file is fetched when it is played or downloaded.
 */
object Reciters {

    data class Reciter(
        val id: String,
        val name: String,
        val bitrate: Int,
        val everyayah: String? = null
    )

    val all = listOf(
        Reciter("ar.alafasy", "مشاري العفاسي", 128),
        Reciter("ar.husary", "محمود خليل الحصري", 128),
        // مجوّد ١٩٢: his own id, so the folder of the old teacher recording can never
        // serve this voice, and his saved choice follows through legacyIds below.
        Reciter("ar.minshawi.mujawwad", "محمد صديق المنشاوي", 192, "Minshawy_Mujawwad_192kbps"),
        Reciter("ar.abdulbasitmurattal", "عبد الباسط عبد الصمد", 64),
        Reciter("ar.mahermuaiqly", "ماهر المعيقلي", 128),
        Reciter("ar.abdurrahmaansudais", "عبد الرحمن السديس", 64),
        Reciter("ar.saoodshuraym", "سعود الشريم", 64),
        Reciter("ar.hudhaify", "علي الحذيفي", 128),
        Reciter("ar.ahmedajamy", "أحمد العجمي", 128),
        Reciter("ar.muhammadayyoub", "محمد أيوب", 128, "Muhammad_Ayyoub_128kbps"),
        Reciter("warsh.yassin", "ياسين الجزائري (ورش)", 64, "warsh/warsh_yassin_al_jazaery_64kbps"),
        Reciter("warsh.dosary", "إبراهيم الدوسري (ورش)", 128, "warsh/warsh_ibrahim_aldosary_128kbps"),
        Reciter("warsh.abdulbasit", "عبد الباسط عبد الصمد (ورش)", 128, "warsh/warsh_Abdul_Basit_128kbps")
    )

    /** Ids that changed under a reciter, so a saved choice keeps meaning the same voice. */
    private val legacyIds = mapOf("ar.minshawi" to "ar.minshawi.mujawwad")

    fun byId(id: String?): Reciter {
        val resolved = legacyIds[id] ?: id
        return all.firstOrNull { it.id == resolved } ?: all.first()
    }

    private fun pad(n: Int): String = String.format(java.util.Locale.ROOT, "%03d", n)

    /** The address of one ayah's file for this reciter. */
    fun url(context: Context, reciter: Reciter, surah: Int, ayah: Int): String {
        val dir = reciter.everyayah
        if (dir != null) {
            return "https://everyayah.com/data/$dir/" + pad(surah) + pad(ayah) + ".mp3"
        }
        // The CDN numbers ayahs across the whole mushaf, not inside the surah.
        var before = 0
        for (info in Quran.index(context)) {
            if (info.number >= surah) break
            before += info.ayahCount
        }
        return "https://cdn.islamic.network/quran/audio/${reciter.bitrate}/${reciter.id}/${before + ayah}.mp3"
    }
}
