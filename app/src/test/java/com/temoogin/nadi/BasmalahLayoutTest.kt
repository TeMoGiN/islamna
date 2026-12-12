package com.temoogin.nadi

import android.text.Spanned
import android.text.style.AlignmentSpan
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * The basmalah always stands on its own line, centred, and nothing else moves.
 *
 * The sleep adhkar quote the three surahs inside one hadith, and the source text
 * glued each surah's basmalah to the end of the verse before it, so it read as
 * part of that verse and wrapped wherever the width left it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BasmalahLayoutTest {

    private val basmalah = Basmalah.TEXT

    private fun centredLines(body: CharSequence): List<String> {
        val sp = body as Spanned
        return sp.getSpans(0, sp.length, AlignmentSpan::class.java).map { span ->
            val s = sp.getSpanStart(span)
            val e = sp.getSpanEnd(span)
            sp.subSequence(s, e).toString()
        }
    }

    @Test
    fun gluedBasmalahIsLiftedOntoItsOwnCentredLine() {
        val body = "قُلْ هُوَ ٱللَّهُ أَحَدٌ﴾ $basmalah\n﴿قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ"
        val out = Basmalah.layout(body)
        val lines = out.toString().split("\n")
        assertEquals(3, lines.size)
        assertTrue(lines[0].endsWith("أَحَدٌ﴾"))
        assertEquals(basmalah, lines[1])
        assertEquals("﴿قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ", lines[2])
        assertEquals(listOf(basmalah), centredLines(out))
    }

    @Test
    fun basmalahAfterARecitationVerbIsAlsoItsOwnLine() {
        val body = "فَيَقْرَأُ $basmalah\n﴿قُلْ هُوَ ٱللَّهُ أَحَدٌ"
        val lines = Basmalah.layout(body).toString().split("\n")
        assertEquals(3, lines.size)
        assertEquals("فَيَقْرَأُ", lines[0])
        assertEquals(basmalah, lines[1])
    }

    @Test
    fun basmalahQuotedInsideProseIsLeftAlone() {
        val body = "وَيَقُولُ $basmalah ثُمَّ يَذْكُرُ ٱللَّهَ فِي كُلِّ حَالٍ"
        val out = Basmalah.layout(body)
        assertEquals(body, out.toString())
        assertTrue(centredLines(out).isEmpty())
    }

    @Test
    fun leadingBasmalahKeepsItsOwnLine() {
        val body = "$basmalah\n﴿ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلْحَىُّ ٱلْقَيُّومُ"
        val out = Basmalah.layout(body)
        assertEquals(body, out.toString())
        assertEquals(listOf(basmalah), centredLines(out))
    }

    @Test
    fun aSecondSentenceStartsOnItsOwnLine() {
        val body = "اللَّهُمَّ عَافِنِي فِي بَدَنِي، لاَ إِلَهَ إِلاَّ أَنْتَ. اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْكُفْرِ"
        val lines = Basmalah.layout(body, plain = true).toString().split("\n")
        assertEquals(2, lines.size)
        assertTrue(lines[0].endsWith("أَنْتَ."))
        assertTrue(lines[1].startsWith("اللَّهُمَّ إِنِّي"))
    }

    @Test
    fun theRealMorningEntryIsOneItemWithTwoLines() {
        val json = org.json.JSONObject(File("src/main/assets/adhkar.json").readText())
        val text = json.getJSONArray("morning").getJSONObject(9).getString("text")
        val out = Basmalah.layout(text, plain = true).toString()
        assertEquals(2, out.split("\n").size)
        assertTrue(out.split("\n")[1].contains("أَعُوذُ"))
    }

    @Test
    fun explanationAfterAPassageStartsOnItsOwnLine() {
        val body = "\uFD3Fقُلْ هُوَ ٱللَّهُ أَحَدٌ\uFD3E ثُمَّ قَالَ وَذَلِكَ فِي كُلِّ لَيْلَةٍ"
        val lines = Basmalah.layout(body).toString().split("\n")
        assertEquals(2, lines.size)
        assertEquals("\uFD3Fقُلْ هُوَ ٱللَّهُ أَحَدٌ\uFD3E", lines[0])
        assertEquals("ثُمَّ قَالَ وَذَلِكَ فِي كُلِّ لَيْلَةٍ", lines[1])
    }

    @Test
    fun plainTakesTheOrnateBracketsOff() {
        val body = "\uFD3Fقُلْ هُوَ ٱللَّهُ أَحَدٌ\uFD3E"
        assertEquals("قُلْ هُوَ ٱللَّهُ أَحَدٌ", Basmalah.layout(body, plain = true).toString())
        assertEquals(body, Basmalah.layout(body).toString())
    }

    @Test
    fun everySleepAdhkarBasmalahStandsAlone() {
        val json = JSONObject(File("src/main/assets/adhkar.json").readText())
        val sleep = json.getJSONArray("sleep")
        var found = 0
        for (i in 0 until sleep.length()) {
            val text = sleep.getJSONObject(i).getString("text")
            val out = Basmalah.layout(text).toString()
            for (line in out.split("\n")) {
                val trimmed = line.trim()
                if (trimmed.isEmpty()) continue
                val isBasmalah = Basmalah.skeleton(trimmed) == Basmalah.skeleton(basmalah)
                if (isBasmalah) found++
                assertTrue(
                    "basmalah glued to other text in sleep[$i]: $trimmed",
                    !trimmed.contains(basmalah) || isBasmalah
                )
            }
        }
        assertTrue("no basmalah found in the sleep set", found >= 3)
    }
}
