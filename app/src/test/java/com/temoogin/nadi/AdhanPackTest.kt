package com.temoogin.nadi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The app must read the nine-recording catalogue out of its own assets. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdhanPackTest {

    @Test
    fun nineRecordingsAreReadable() {
        val sounds = AdhanSounds.all(RuntimeEnvironment.getApplication())
        assertEquals("the catalogue must hold the nine recordings", 9, sounds.size)
        for (s in sounds) {
            assertTrue("${s.id}: no download url", s.url.startsWith("https://"))
            assertTrue("${s.id}: no size", s.bytes > 0L)
            assertTrue("${s.id}: bad digest", s.sha256.length == 64)
            assertTrue("${s.id}: not hex", s.sha256.all { it in "0123456789abcdef" })
            assertTrue("${s.id}: no place", s.mosque.isNotBlank())
        }
        assertEquals(9, sounds.map { it.id }.toSet().size)
    }
}
