package com.temoogin.nadi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The bearing to the Kaaba, checked against the published values. */
class QiblaTest {

    private fun close(expected: Double, actual: Double, tolerance: Double = 1.5) {
        assertTrue("expected $expected, got $actual", Math.abs(expected - actual) <= tolerance)
    }

    @Test
    fun cairo() = close(136.1, Qibla.bearing(30.0444, 31.2357))

    @Test
    fun london() = close(118.9, Qibla.bearing(51.5072, -0.1276))

    @Test
    fun newYork() = close(58.5, Qibla.bearing(40.7128, -74.0060))

    @Test
    fun jakarta() = close(295.1, Qibla.bearing(-6.2088, 106.8456))

    @Test
    fun atTheKaabaItselfTheNumberIsStillACompassDirection() {
        val b = Qibla.bearing(Qibla.KAABA_LAT, Qibla.KAABA_LON)
        assertTrue(b.isNaN() || (b >= 0.0 && b < 360.0))
    }

    @Test
    fun theNeedleTakesTheShortWayRound() {
        assertEquals(10f, Qibla.turn(350f, 0f), 0.01f)
        assertEquals(-10f, Qibla.turn(10f, 0f), 0.01f)
        assertEquals(180f, Math.abs(Qibla.turn(0f, 180f)), 0.01f)
    }

    @Test
    fun facingItIsWithinFourDegrees() {
        assertTrue(Qibla.onQibla(134f, 136f))
        assertFalse(Qibla.onQibla(120f, 136f))
        // and across the zero line it still works
        assertTrue(Qibla.onQibla(358f, 2f))
    }
}
