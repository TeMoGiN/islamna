package com.temoogin.nadi

/** Prayer times are read on a 12-hour clock, in Arabic-Indic digits with ص/م. */
object TimeFormat {

    fun twelve(hours: Double): String {
        val total = Math.round(hours * 60.0).toInt()
        val h24 = (total / 60) % 24
        val minutes = total % 60
        val suffix = if (h24 < 12) "ص" else "م"
        val english = !java.util.Locale.getDefault().language.startsWith("ar")
        var h12 = h24 % 12
        if (h12 == 0) h12 = 12
        val suffixShown = if (english) (if (h24 < 12) "AM" else "PM") else suffix
        val pad = if (minutes < 10) (if (english) "0" else "٠") else ""
        return arabic(h12) + ":" + pad + arabic(minutes) + " " + suffixShown
    }

    /** The clock the reader chose, 12-hour with ص/م or 24-hour without. */
    fun clock(hours: Double, hour24: Boolean): String {
        if (!hour24) return twelve(hours)
        val total = Math.round(hours * 60.0).toInt()
        val h = (total / 60) % 24
        val m = total % 60
        val english = !java.util.Locale.getDefault().language.startsWith("ar")
        return arabic(h) + ":" + (if (m < 10) (if (english) "0" else "٠") else "") + arabic(m)
    }

    /** A whole phrase in the interface's digits, for dates and counts built from text. */
    fun arabicDigits(text: String): String {
        if (!java.util.Locale.getDefault().language.startsWith("ar")) return text
        val sb = StringBuilder()
        for (c in text) sb.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        return sb.toString()
    }

    /** Digits in the script of the interface: Arabic-Indic in Arabic, Western otherwise. */
    fun arabic(n: Int): String {
        val sb = StringBuilder()
        val arabicDigits = java.util.Locale.getDefault().language.startsWith("ar")
        for (c in n.toString()) {
            sb.append(
                if (c in '0'..'9' && arabicDigits) ('\u0660' + (c - '0')) else c
            )
        }
        return sb.toString()
    }
}
