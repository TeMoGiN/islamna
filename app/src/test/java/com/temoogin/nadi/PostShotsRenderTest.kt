package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Shots of the app in daylight, at phone size, for a post.
 *
 * The frame he chose for publishing (21:03, «استخدم الصورة دي في النشر بعد كدة») is
 * homeTop(): the top of the home screen, from the du'a line down through the
 * countdown card to the button grid, trimmed at the gap under the last complete
 * row so the bottom edge lands on cream instead of cutting a button, then scaled
 * to 1080 wide. Use that framing by default for anything that goes out publicly.
 *
 * Two clean full-screen shots of the app in daylight, at phone size, for a post:
 * the home screen and a mushaf page. No comparison, no captions, one screen per
 * file. Also reports whether the Quran face actually loaded, because a fallback
 * face would go out in his name.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PostShotsRenderTest {

    private fun shoot(name: String, activity: android.app.Activity): Bitmap {
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        val root = activity.findViewById<View>(android.R.id.content)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }
            .resolve("post-$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${bmp.width}x${bmp.height}")
        return bmp
    }

    private fun day() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setCity(Cities.nearest(app, 31.20, 29.92)!!)
        prefs.setMethod(CalcMethod.forCountry(prefs.city().code))
        prefs.setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
    }

    @Test
    fun home() {
        day()
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        val root = activity.findViewById<View>(android.R.id.content)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)

        // The times block sits below the fold; scroll it to the top of the screen.
        val heading = findText(root, activity.getString(R.string.today))
        val scroll = findScroll(root)
        if (heading != null && scroll != null) {
            var y = 0
            var cur: View = heading
            while (cur !== scroll) {
                y += cur.top
                cur = cur.parent as? View ?: break
            }
            scroll.scrollTo(0, (y - (10 * d).toInt()).coerceAtLeast(0))
            // back off a little so the frame does not cut a button's text in half
            scroll.scrollTo(0, (scroll.scrollY - (34 * d).toInt()).coerceAtLeast(0))
            println("SCROLL to=" + scroll.scrollY + " heading=" + y)
        } else {
            println("SCROLL none heading=" + (heading != null) + " scroll=" + (scroll != null))
        }

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        File("/tmp/render-test").apply { mkdirs() }
            .resolve("post-home.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT home ${bmp.width}x${bmp.height}")
    }

    private fun findText(root: View, text: String): View? {
        if (root is TextView && root.text.toString() == text) return root
        if (root is android.view.ViewGroup) {
            for (i in 0 until root.childCount) findText(root.getChildAt(i), text)?.let { return it }
        }
        return null
    }

    private fun findScroll(root: View): android.widget.ScrollView? {
        if (root is android.widget.ScrollView) return root
        if (root is android.view.ViewGroup) {
            for (i in 0 until root.childCount) findScroll(root.getChildAt(i))?.let { return it }
        }
        return null
    }

    @Test
    fun homeTop() {
        day()
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        shoot("home-top", activity)
    }

    @Test
    fun mushaf() {
        day()
        // a full page rather than the short opening surah, so the shot shows the page itself
        Prefs(RuntimeEnvironment.getApplication()).setLastPage(2)
        val activity = Robolectric.buildActivity(MushafActivity::class.java).setup().get()
        shoot("mushaf", activity)

        // Is the Quran face the real one, or the system fallback?
        val body = activity.findViewById<TextView>(R.id.tvMushafBody)
        val sample = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
        val p1 = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 100f; typeface = body.typeface }
        val p2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 100f; typeface = Typeface.DEFAULT }
        println(
            "FONT body=" + body.typeface +
                " sameAsDefault=" + (body.typeface == Typeface.DEFAULT) +
                " widthCustom=" + p1.measureText(sample) +
                " widthDefault=" + p2.measureText(sample) +
                " size=" + body.textSize
        )
    }
}
