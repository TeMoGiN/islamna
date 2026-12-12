package com.temoogin.nadi

import android.content.Context
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat

/**
 * The faces the Quran can be read in.
 *
 * All three are SIL OFL 1.1 and ship unmodified: Amiri Quran (aliftype), which is
 * the default and the face the printed page is drawn in, Scheherazade New (SIL),
 * and Noto Naskh Arabic (Noto). The licence texts are in licences/ at the root of
 * the repository, and each one is credited on the sources screen.
 */
object QuranFonts {

    const val AMIRI = "amiri"
    const val SCHEHERAZADE = "scheherazade"
    const val NOTO = "noto"
    const val NEW = "new"
    const val AMIRI_REGULAR = "amiri-regular"
    const val LATEEF = "lateef"

    /** The face the IndoPak text is drawn in. Not offered in the face picker: it
     *  belongs to that script, and the Uthmani faces do not carry its marks. */
    const val INDOPAK_FACE = "indopak-face"

    val all = listOf(AMIRI, SCHEHERAZADE, NOTO, AMIRI_REGULAR, LATEEF, NEW)

    fun label(id: String): String = when (id) {
        SCHEHERAZADE -> "Scheherazade New"
        NOTO -> "Noto Naskh Arabic"
        NEW -> "new"
        AMIRI_REGULAR -> "Amiri"
        LATEEF -> "Lateef"
        else -> "Amiri Quran"
    }

    /**
     * The face's own name, as its maker named it: the picker shows that and
     * nothing else. «new» and «خط ١» told him nothing about what he was choosing.
     */
    fun nameRes(id: String): Int = when (id) {
        SCHEHERAZADE -> R.string.fonts_name_scheherazade
        NOTO -> R.string.fonts_name_noto
        AMIRI_REGULAR -> R.string.fonts_name_amiri_regular
        LATEEF -> R.string.fonts_name_lateef
        NEW -> R.string.fonts_name_kfgqpc
        else -> R.string.fonts_name_amiri_quran
    }

    fun res(id: String): Int = when (id) {
        INDOPAK_FACE -> R.font.digitalkhatt_indopak
        SCHEHERAZADE -> R.font.scheherazade_new
        NOTO -> R.font.noto_naskh_arabic
        NEW -> R.font.quran_face_new
        AMIRI_REGULAR -> R.font.amiri_regular
        LATEEF -> R.font.lateef
        else -> R.font.amiri_quran
    }

    /**
     * The face a given script must be drawn in. The IndoPak text carries marks
     * the Uthmani faces do not have (U+0615, U+06D9, U+06DA and others), so its
     * own face is not a preference — without it those marks would be boxes.
     */
    fun faceFor(context: Context, script: String, chosen: String): Typeface? =
        if (script == QuranScripts.INDOPAK) typeface(context, INDOPAK_FACE)
        else typeface(context, chosen)

    fun typeface(context: Context, id: String): Typeface? =
        runCatching { ResourcesCompat.getFont(context, res(id)) }.getOrNull()

    /** The stored id. A fresh install opens in the fourth face; anything unknown
     *  falls back to it too. Amiri stays available as خط ١. */
    fun of(id: String?): String = if (id != null && all.contains(id)) id else NEW
}
