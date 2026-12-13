package com.temoogin.nadi

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.TimeZone

/**
 * He changed the city to العين and the times stayed Alexandria's. The times on the
 * home screen must follow the place: the coordinates and the time zone both.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
class CityChangeTest {

    private fun timesOnScreen(root: View): List<String> {
        val out = ArrayList<String>()
        fun walk(v: View) {
            if (v is TextView) v.text?.toString()?.let { if (it.contains(":")) out.add(it) }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
        return out
    }

    @Test
    fun theTimesFollowTheCity() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setCity(Cities.default(app))
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val root = activity.findViewById<View>(android.R.id.content)
        val alexandria = timesOnScreen(root)
        println("ALEX $alexandria")
        assertTrue("no times on the screen", alexandria.size >= 5)

        val alAin = Cities.all(app).first { it.name == "العين" && it.code == "AE" }
        println("ALAin ${alAin.latitude},${alAin.longitude} ${alAin.timeZone}")
        prefs.setCity(alAin)
        prefs.setMethod(CalcMethod.forCountry(alAin.code))
        controller.pause().resume()
        shadowOf(Looper.getMainLooper()).idle()
        val after = timesOnScreen(root)
        println("ALAIN $after")

        assertNotEquals("the times did not change with the city", alexandria, after)

        // And the calculation itself must move: different coordinates, different offset.
        val cairo = TimeZone.getTimeZone("Africa/Cairo")
        val dubai = TimeZone.getTimeZone("Asia/Dubai")
        val alex = PrayerMath.forDate(2026, 12, 13, 31.2001, 29.9187,
            cairo.getOffset(System.currentTimeMillis()) / 3_600_000.0, PrayerMath.Settings())
        val ain = PrayerMath.forDate(2026, 12, 13, alAin.latitude, alAin.longitude,
            dubai.getOffset(System.currentTimeMillis()) / 3_600_000.0, PrayerMath.Settings())
        println("MAGHRIB alex=${alex.maghrib} ain=${ain.maghrib}")
        assertTrue("Al Ain's maghrib equals Alexandria's", kotlin.math.abs(alex.maghrib - ain.maghrib) > 0.2)
    }
}
