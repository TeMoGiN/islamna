package com.temoogin.nadi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

/**
 * The adhkar said after the prayer: the cards the book really has, the number each
 * one is said, the book's timing notes under the cards, and the two that belong to a
 * particular prayer.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-440dpi")
class AfterPrayerAdhkarTest {

    private val app get() = RuntimeEnvironment.getApplication()

    /** The text without its marks, so an assertion is about the words, not the harakat. */
    private fun bare(s: String) = s.replace(Regex("[\\u0610-\\u061a\\u064b-\\u065f\\u0670\\u06d6-\\u06ed]"), "")

    @Test
    fun everySupplicationIsItsOwnCardWithItsOwnCount() {
        val cards = Adhkar.set(app, Adhkar.KIND_AFTER_PRAYER, "fajr")
        val counts = cards.map { it.repeat }
        println("CARDS " + cards.size + " counts=" + counts)
        assertEquals("the section is not the cards the book has", 14, cards.size)
        assertEquals(
            "the counts are not one per supplication",
            listOf(3, 1, 1, 1, 33, 33, 33, 1, 1, 1, 1, 1, 10, 1),
            counts
        )
        // the استغفار is the three; the salutation after it is said once
        assertTrue(bare(cards[0].text).contains(bare("أستغفر الله")))
        assertTrue(bare(cards[1].text).startsWith(bare("اللهم أنت السلام")))
        // the tasbih is a card each, and the hundred closes with one declaration
        assertTrue(bare(cards[4].text).contains(bare("سبحان الله")))
        assertTrue(bare(cards[5].text).contains(bare("والحمد لله")))
        assertTrue(bare(cards[6].text).contains(bare("والله أكبر")))
        assertTrue(bare(cards[7].text).contains(bare("لا إله إلا الله وحده")))
    }

    @Test
    fun theBooksTimingNotesSitUnderTheCardNotInsideTheWords() {
        val cards = Adhkar.set(app, Adhkar.KIND_AFTER_PRAYER, "fajr")
        val kursi = cards[11]
        val hayyu = cards[12]
        val ilm = cards[13]
        assertTrue("the Ayat al-Kursi note is missing: '${kursi.note}'", bare(kursi.note).contains("عقب"))
        assertTrue("the يحيي ويميت note is missing: '${hayyu.note}'", bare(hayyu.note).contains("المغرب"))
        assertTrue("the اللهم إني أسألك note is missing: '${ilm.note}'", bare(ilm.note).contains("الفجر"))
        // and none of them still reads inside the dhikr itself
        assertTrue("the note is still inside the Ayat al-Kursi text", !bare(kursi.text).contains("عقب"))
        assertTrue("the note is still inside the يحيي ويميت text", !bare(hayyu.text).contains(bare("بعد صلاة المغرب")))
        assertTrue("the note is still inside the اللهم إني أسألك text", !bare(ilm.text).contains(bare("بعد السلام")))
        // every other card carries no note
        assertEquals(3, cards.count { it.note.isNotEmpty() })
    }

    @Test
    fun theTwoPrayerSpecificOnesAppearOnlyAfterTheirOwnPrayer() {
        val fajr = Adhkar.set(app, Adhkar.KIND_AFTER_PRAYER, "fajr")
        val dhuhr = Adhkar.set(app, Adhkar.KIND_AFTER_PRAYER, "dhuhr")
        val asr = Adhkar.set(app, Adhkar.KIND_AFTER_PRAYER, "asr")
        val maghrib = Adhkar.set(app, Adhkar.KIND_AFTER_PRAYER, "maghrib")
        val isha = Adhkar.set(app, Adhkar.KIND_AFTER_PRAYER, "isha")
        println("SIZES fajr=${fajr.size} dhuhr=${dhuhr.size} asr=${asr.size} maghrib=${maghrib.size} isha=${isha.size}")
        assertEquals("after fajr the section is not whole", 14, fajr.size)
        assertEquals("after maghrib one card too many or too few", 13, maghrib.size)
        for (other in listOf(dhuhr, asr, isha)) {
            assertEquals("a prayer-specific card appeared after the wrong prayer", 12, other.size)
        }
        // nothing is claimed when no prayer is known
        assertEquals(12, Adhkar.set(app, Adhkar.KIND_AFTER_PRAYER, "").size)
    }

    @Test
    fun theAppKnowsWhichPrayerJustPassed() {
        val prefs = Prefs(app)
        prefs.setCity(Cities.default(app))
        val city = prefs.city()
        val tz = TimeZone.getTimeZone(city.timeZone)
        val day = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 14, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offset = tz.getOffset(day.timeInMillis) / 3_600_000.0
        val times = PrayerMath.forDate(
            2026, 12, 14, city.latitude, city.longitude, offset, PrayerMath.Settings()
        )
        val midnight = day.timeInMillis
        val at = listOf(times.fajr, times.dhuhr, times.asr, times.maghrib, times.isha)
            .map { midnight + Math.round(it * 3_600_000.0) }
        val keys = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        for (i in keys.indices) {
            // a minute after each prayer begins, that is the prayer that just passed
            assertEquals(
                "after ${keys[i]} began the app says another prayer passed",
                keys[i],
                LastPrayer.key(app, at[i] + 60_000L)
            )
            // and a minute before it, the one in front of it is still the last one
            if (i > 0) {
                assertEquals(
                    "before ${keys[i]} began the app does not say ${keys[i - 1]}",
                    keys[i - 1],
                    LastPrayer.key(app, at[i] - 60_000L)
                )
            }
        }
        // before fajr, yesterday's isha is the prayer that just passed
        assertEquals("before dawn the app does not fall back to the night before", "isha",
            LastPrayer.key(app, at[0] - 60_000L))
    }
}
