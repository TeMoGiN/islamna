package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * The two screens he reported: a city found from a real fix anywhere in the world,
 * and a ruqyah page whose text is centred like the adhkar pages.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AutoPlaceAndRuqyahCentreTest {

    /** Alexandria, the coordinates the auto path has to resolve. */
    @Test
    fun alexandriaResolvesToAlexandria() {
        val app = RuntimeEnvironment.getApplication()
        val city = Cities.nearest(app, 31.2001, 29.9187)
        println("ALEXANDRIA ${city?.latin} ${city?.name} ${city?.code}")
        assertEquals("Alexandria", city?.latin)
    }

    /** The same path outside Egypt, so it is not an Egypt-only table. */
    @Test
    fun theSamePathWorksOutsideEgypt() {
        val app = RuntimeEnvironment.getApplication()
        val london = Cities.nearest(app, 51.5074, -0.1278)
        val istanbul = Cities.nearest(app, 41.0082, 28.9784)
        val jeddah = Cities.nearest(app, 21.4858, 39.1925)
        println("LONDON ${london?.latin} / ISTANBUL ${istanbul?.latin} / JEDDAH ${jeddah?.latin}")
        assertEquals("London", london?.latin)
        assertEquals("Istanbul", istanbul?.latin)
        assertEquals("Jeddah", jeddah?.latin)
    }

    /** A place he picked by hand is marked, and the automatic path leaves it alone. */
    @Test
    fun aHandPickedPlaceSticks() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        val alex = Cities.all(app).first { it.latin == "Alexandria" }
        prefs.setCityManual(alex)
        assertTrue("marked as his own choice", prefs.cityIsManual())
        // The automatic path must not run at all once the place is his.
        val activity = Robolectric.buildActivity(
            MainActivity::class.java,
            Intent(app, MainActivity::class.java)
        ).setup().get()
        shadowOf(Looper.getMainLooper()).idle()
        println("CITY_AFTER ${prefs.city().latin} manual=${prefs.cityIsManual()}")
        assertEquals("Alexandria", prefs.city().latin)
        assertTrue(prefs.cityIsManual())
        activity.finish()
    }

    /** Every text on the ruqyah page is centred, the way the adhkar pages are. */
    @Test
    fun theRuqyahTextIsCentred() {
        val app = RuntimeEnvironment.getApplication()
        val activity = Robolectric.buildActivity(
            RuqyahActivity::class.java,
            Intent(app, RuqyahActivity::class.java)
        ).setup().get()
        shadowOf(Looper.getMainLooper()).idle()
        val column = activity.findViewById<ViewGroup>(R.id.columnRuqyah)
        var texts = 0
        var centred = 0
        fun walk(v: View) {
            if (v is TextView && v.text.isNotBlank()) {
                texts += 1
                if (v.gravity and Gravity.HORIZONTAL_GRAVITY_MASK == Gravity.CENTER_HORIZONTAL) centred += 1
                else println("NOT_CENTRED " + v.text.take(40) + " gravity=" + v.gravity)
            }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(column)
        println("TEXTS $texts CENTRED $centred")
        assertTrue("the page has text", texts > 0)
        assertEquals("every text on the page is centred", texts, centred)

        val root = activity.findViewById<View>(android.R.id.content)
        val w = activity.resources.displayMetrics.widthPixels
        val h = activity.resources.displayMetrics.heightPixels
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        val out = File("/downloads/nadi-0.28.19-ruqyah-centred.png")
        FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT " + out.name)
    }
}
