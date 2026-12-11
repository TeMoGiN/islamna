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

    val all = listOf(AMIRI, SCHEHERAZADE, NOTO, NEW)

    fun label(id: String): String = when (id) {
        SCHEHERAZADE -> "Scheherazade New"
        NOTO -> "Noto Naskh Arabic"
        NEW -> "new"
        else -> "Amiri Quran"
    }

    fun res(id: String): Int = when (id) {
        SCHEHERAZADE -> R.font.scheherazade_new
        NOTO -> R.font.noto_naskh_arabic
        NEW -> R.font.quran_face_new
        else -> R.font.amiri_quran
    }

    fun typeface(context: Context, id: String): Typeface? =
        runCatching { ResourcesCompat.getFont(context, res(id)) }.getOrNull()

    /** The stored id. A fresh install opens in the fourth face; anything unknown
     *  falls back to it too. Amiri stays available as خط ١. */
    fun of(id: String?): String = if (id != null && all.contains(id)) id else NEW
}
