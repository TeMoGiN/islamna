package com.temoogin.nadi

/**
 * تلوين التجويد: قواعد ظاهرة تُستخرج من نص المصحف اللي عندنا نفسه (رسم تنزيل)،
 * مش من نص موسوم من حد تاني.
 *
 * منهج محافظ: بنلوّن القواعد اللي مفيش خلاف عليها من النص وحده — غنة المشدّد،
 * وإقلاب، وإخفاء، وإدغام، وقلقلة. الإظهار مش بنلوّنه (هو الأصل في القراءة،
 * وتلوينه بيلخبط العين)، والمدود الفرعية والتفخيم/الترقيق مش داخلين دلوقتي
 * لأنهم محتاجين ضبط أكتر من قواعد الرسم.
 */
object Tajweed {

    const val GHUNNAH = "غنة"
    const val IQLAB = "إقلاب"
    const val IKHFA = "إخفاء"
    const val IDGHAM = "إدغام"
    const val QALQALA = "قلقلة"

    /** المدى [start, end) في النص، والقاعدة. */
    data class Span(val start: Int, val end: Int, val rule: String)

    private val HARAKAT = setOf('\u064B', '\u064C', '\u064D')
    private val SUKUN = setOf('\u0652', '\u06E1')
    /** ۢ علامة الإقلاب في الرسم العثماني: ميم صغيرة فوق النون. */
    private const val IQLAB_MARK = '\u06E2' 
    private val SHADDA = '\u0651'
    private val IDGHAM_WITH_GHUNNA = setOf('ي', 'ن', 'م', 'و')
    private val IDGHAM_NO_GHUNNA = setOf('ل', 'ر')
    private val QALQALA_LETTERS = setOf('ق', 'ط', 'ب', 'ج', 'د')

    private fun isLetter(c: Char): Boolean =
        c in '\u0621'..'\u064A' || c == '\u0671'

    /** حرف + العلامات اللي عليه. */
    private class Unit(val base: Char, val start: Int, val end: Int, val marks: String)

    private fun units(text: String): List<Unit> {
        val out = ArrayList<Unit>(text.length)
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (!isLetter(c)) { i++; continue }
            var j = i + 1
            val marks = StringBuilder()
            while (j < text.length && !isLetter(text[j]) && text[j] != ' ') {
                marks.append(text[j]); j++
            }
            out.add(Unit(c, i, j, marks.toString()))
            i = j
        }
        return out
    }

    /**
     * الحرف اللي بيتنطق بعد النون الساكنة/التنوين. الرسم العثماني بيكتب التنوين
     * وبعده ألف أو ياء أو واو صامتة («هُدًى»، «كِتَٰبًا»)، والحكم بيتعلق بالحرف
     * اللي بعدها، فبنعدّي الحروف الصامتة اللي في نفس الكلمة.
     */
    private fun nextPronounced(text: String, units: List<Unit>, k: Int): Char? {
        var i = k + 1
        while (i < units.size) {
            val prevEnd = units[i - 1].end
            val gap = text.substring(prevEnd.coerceAtMost(text.length), units[i].start.coerceAtMost(text.length))
            val sameWord = !gap.contains(' ')
            if (sameWord && units[i].base in setOf('ا', 'ى', 'و') && units[i].marks.isEmpty()) {
                i++
                continue
            }
            return units[i].base
        }
        return null
    }

    fun spans(text: String): List<Span> {
        val u = units(text)
        if (u.isEmpty()) return emptyList()
        val out = ArrayList<Span>()
        for (k in u.indices) {
            val here = u[k]
            val marks = here.marks
            // غنة المشدّد: نّ أو مّ
            if ((here.base == 'ن' || here.base == 'م') && marks.contains(SHADDA)) {
                out.add(Span(here.start, here.end, GHUNNAH))
            }
            // قلقلة: ق ط ب ج د ساكنة
            if (here.base in QALQALA_LETTERS && marks.any { it in SUKUN }) {
                out.add(Span(here.start, here.end, QALQALA))
            }
            // أحكام النون الساكنة والتنوين
            val noonSakin = here.base == 'ن' &&
                (marks.any { it in SUKUN } || marks.contains(IQLAB_MARK))
            val tanween = marks.any { it in HARAKAT }
            if (!noonSakin && !tanween) continue
            val next = nextPronounced(text, u, k) ?: continue
            when {
                marks.contains(IQLAB_MARK) || next == 'ب' ->
                    out.add(Span(here.start, here.end, IQLAB))
                next in IDGHAM_WITH_GHUNNA || next in IDGHAM_NO_GHUNNA ->
                    out.add(Span(here.start, here.end, IDGHAM))
                next in setOf('ء', 'ه', 'ع', 'ح', 'غ', 'خ') -> Unit // إظهار: بدون تلوين
                else -> out.add(Span(here.start, here.end, IKHFA))
            }
        }
        return out
    }
}
