package com.temoogin.nadi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The needle must point at the qibla from true north, and the compass reports magnetic
 * north. Qibla.trueHeading is where the local declination is added; these tests hold it
 * to that, and to the wrapping that keeps a heading inside one turn.
 *
 * The model is Android's GeomagneticField (the World Magnetic Model, computed on the
 * device, offline). The assertions are deliberately loose enough to survive a model
 * epoch change — a degree or two — because the point is that the correction is applied
 * and lands in the right range, not that this device's model is a particular edition.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QiblaDeclinationTest {

    private val when2026 = 1_800_000_000_000L // mid-2027, inside any current model epoch

    @Test
    fun seattleNeedsAboutFifteenDegreesEast() {
        // Seattle sits where the declination is large and well known, so a correction
        // that is missing shows up plainly: the needle would be ~15° off.
        val trueNorth = Qibla.trueHeading(0.0, 47.6062, -122.3321, when2026)
        assertTrue("expected 8..22 degrees of correction, got $trueNorth", trueNorth in 8.0..22.0)
    }

    @Test
    fun cairoIsASmallEastwardCorrection() {
        val trueNorth = Qibla.trueHeading(0.0, 30.0444, 31.2357, when2026)
        assertTrue("expected a small positive correction, got $trueNorth", trueNorth in 0.0..12.0)
    }

    @Test
    fun theCorrectionDependsOnWhereHeIs() {
        // Seattle sits well east of magnetic north and Cape Town well west of it, so the
        // same compass reading has to give different true headings — which it cannot do
        // if the correction is a constant, or is not applied at all.
        val seattle = Qibla.trueHeading(0.0, 47.6062, -122.3321, when2026)
        val capeTown = Qibla.trueHeading(0.0, -33.9249, 18.4241, when2026)
        assertTrue("Seattle should be east of magnetic north, got $seattle", seattle > 5.0)
        assertTrue("Cape Town should be west of it, got $capeTown", capeTown > 300.0)
        // Shortest angular distance, so the wrap at north does not hide the difference.
        val apart = ((seattle - capeTown + 540.0) % 360.0) - 180.0
        assertTrue(
            "the two must differ by more than thirty degrees, got $seattle and $capeTown",
            apart > 30.0
        )
    }

    @Test
    fun aHeadingNearNorthWrapsIntoOneTurn() {
        val wrapped = Qibla.trueHeading(355.0, 47.6062, -122.3321, when2026)
        assertTrue("expected a heading inside 0..360, got $wrapped", wrapped in 0.0..360.0)
        assertTrue("355 + a positive declination has to cross north, got $wrapped", wrapped < 40.0)
    }
}
