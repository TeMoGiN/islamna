package com.temoogin.nadi

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * The direction to the Kaaba from a place on Earth, and the turn from the
 * phone's own heading to it.
 *
 * The Kaaba is at 21.4225°N, 39.8262°E. The bearing is the great-circle initial
 * bearing, which is what a compass rose on a flat map cannot give: from Cairo it
 * is south-east, and the number is what the screen shows.
 */
object Qibla {

    const val KAABA_LAT = 21.4225
    const val KAABA_LON = 39.8262

    /** Degrees clockwise from true north, 0..360. */
    fun bearing(lat: Double, lon: Double): Double {
        val phi1 = Math.toRadians(lat)
        val phi2 = Math.toRadians(KAABA_LAT)
        val dLon = Math.toRadians(KAABA_LON - lon)
        val y = sin(dLon) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLon)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    /** How far the needle has to turn from the phone's heading to the qibla, -180..180. */
    fun turn(heading: Float, qibla: Float): Float {
        var d = (qibla - heading) % 360f
        if (d > 180f) d -= 360f
        if (d < -180f) d += 360f
        return d
    }

    /** «على القبلة» once he is within this many degrees. */
    const val ON_QIBLA_DEGREES = 4f

    fun onQibla(heading: Float, qibla: Float): Boolean =
        abs(turn(heading, qibla)) <= ON_QIBLA_DEGREES
}
