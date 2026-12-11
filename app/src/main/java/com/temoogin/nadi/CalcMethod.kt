package com.temoogin.nadi

import android.content.Context
import androidx.annotation.StringRes

/**
 * The calculation methods people actually ask for, each with the twilight
 * angles its authority publishes. The user picks one; the maths is the same.
 */
enum class CalcMethod(
    val id: String,
    @StringRes val labelRes: Int,
    val fajrAngle: Double,
    val ishaAngle: Double
) {
    EGYPTIAN("egyptian", R.string.method_egyptian, 19.5, 17.5),
    UMM_AL_QURA("umm_al_qura", R.string.method_umm_al_qura, 18.5, 0.0),
    MUSLIM_WORLD_LEAGUE("mwl", R.string.method_mwl, 18.0, 17.0),
    ISNA("isna", R.string.method_isna, 15.0, 15.0),
    KARACHI("karachi", R.string.method_karachi, 18.0, 18.0),
    DUBAI("dubai", R.string.method_dubai, 18.2, 18.2),
    KUWAIT("kuwait", R.string.method_kuwait, 18.0, 17.5),
    QATAR("qatar", R.string.method_qatar, 18.0, 0.0),
    SINGAPORE("singapore", R.string.method_singapore, 20.0, 18.0),
    TURKEY("turkey", R.string.method_turkey, 18.0, 17.0);

    /** The method's name in the interface language. */
    fun label(context: Context): String = context.getString(labelRes)

    companion object {
        fun byId(id: String?): CalcMethod = values().firstOrNull { it.id == id } ?: EGYPTIAN

        /**
         * The method a country follows, used once when the app works out where it
         * is. Every one of these stays changeable in the settings row.
         */
        fun forCountry(code: String): CalcMethod = when (code) {
            "SA", "BH" -> UMM_AL_QURA
            "AE" -> DUBAI
            "KW" -> KUWAIT
            "QA" -> QATAR
            "TR" -> TURKEY
            "PK", "IN", "BD", "AF", "LK", "NP", "MV" -> KARACHI
            "ID", "MY", "BN", "SG", "TH", "PH" -> SINGAPORE
            "US", "CA", "MX" -> ISNA
            "EG", "SD", "LY", "SY", "IQ", "JO", "LB", "PS", "YE" -> EGYPTIAN
            else -> MUSLIM_WORLD_LEAGUE
        }
    }
}
