package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Ten more real screens from the published build, for the promotion: one surface
 * each, drawn by the app's own activities at a phone's width, Arabic, daylight,
 * with no device frame around them.
 *
 * Nothing here is drawn by hand: each picture is an activity laid out and drawn.
 * The qibla screen is left out on purpose, because the published build still draws
 * the plain square marker, and the fix for it is not in this build.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PromoShotsRenderTest {

    private val paper = 0xFFFBF4E3.toInt()

    /**
     * Let the main looper finish what it has. Robolectric can hand the queue a frame
     * the looper has already taken down; a second pass finishes the same work, so a
     * spent frame is retried instead of failing the shot.
     */
    private fun pump(times: Int = 4) {
        val looper = Looper.getMainLooper()
        repeat(times) {
            try {
                shadowOf(looper).idle()
            } catch (e: IllegalStateException) {
                // the frame was already gone; the next pass settles the view tree
            }
        }
    }

    private fun light() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.setCity(Cities.nearest(app, 31.20, 29.92)!!)
        prefs.setMethod(CalcMethod.forCountry(prefs.city().code))
        prefs.setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
    }

    private fun findScroll(root: View): android.widget.ScrollView? {
        if (root is android.widget.ScrollView) return root
        if (root is android.view.ViewGroup) {
            for (i in 0 until root.childCount) findScroll(root.getChildAt(i))?.let { return it }
        }
        return null
    }

    /** Lay the activity out at a phone's size, draw it, write it out, then let it go. */
    private fun shot(name: String, controller: ActivityController<out android.app.Activity>, scrollDp: Int = 0) {
        val activity = controller.get()
        pump()
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        val root = activity.findViewById<View>(android.R.id.content)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        pump()
        if (scrollDp > 0) {
            val scroll = findScroll(root)
            scroll?.scrollTo(0, (scrollDp * d).toInt())
            println("PROMO $name scrollY=" + (scroll?.scrollY ?: -1))
            pump()
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(paper)
        root.draw(canvas)
        File("/downloads").mkdirs()
        File("/downloads/$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("PROMO $name ${bmp.width}x${bmp.height} layoutDir=" + root.layoutDirection)
        try {
            controller.destroy()
        } catch (t: Throwable) {
            // the picture is already on disk; a stuck teardown must not fail the shot
        }
    }

    private fun adhkar(name: String, kind: String) {
        light()
        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(app, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, kind)
        shot(name, Robolectric.buildActivity(AdhkarActivity::class.java, intent).setup())
    }

    private fun dayString(daysAgo: Int): String {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_MONTH, -daysAgo)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(c.timeInMillis))
    }

    /**
     * The daily wird screen: a five-page goal, three days in a row behind it, and
     * three of today's five pages read.
     */
    @Test
    fun wird() {
        light()
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("wird", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        Wird.setTarget(app, 5)
        // Four days behind today already finished, so the streak line has something
        // to say while today is still part-read.
        app.getSharedPreferences("wird", android.content.Context.MODE_PRIVATE).edit()
            .putInt("streak", 4)
            .putString("last_done", dayString(1))
            .commit()
        for (p in listOf(1, 2, 3)) Wird.record(app, p)
        println("PROMO wird target=" + Wird.target(app) + " read=" + Wird.readToday(app) +
            " streak=" + Wird.streak(app))
        shot("promo-01-wird", Robolectric.buildActivity(WirdActivity::class.java).setup())
    }

    /** The surah list of the whole Quran. */
    @Test
    fun surahList() {
        light()
        shot("promo-02-surah-list", Robolectric.buildActivity(QuranActivity::class.java).setup())
    }

    /** The ruqyah screen. */
    @Test
    fun ruqyah() {
        light()
        shot("promo-03-ruqyah", Robolectric.buildActivity(RuqyahActivity::class.java).setup())
    }

    /** Waking adhkar. */
    @Test
    fun waking() = adhkar("promo-04-waking", Adhkar.KIND_WAKING)

    /** Evening adhkar. */
    @Test
    fun evening() = adhkar("promo-05-evening", Adhkar.KIND_EVENING)

    /** The jawami' al-du'a set. */
    @Test
    fun jawami() = adhkar("promo-06-jawami", Adhkar.KIND_JAWAMI)

    /** The prophetic du'as. */
    @Test
    fun prophetic() = adhkar("promo-07-prophetic", Adhkar.KIND_PROPHETIC)

    /** After-prayer adhkar, tied to whichever prayer has just passed. */
    @Test
    fun afterPrayer() {
        light()
        val app = RuntimeEnvironment.getApplication()
        println("PROMO after-prayer lastPrayer=" + LastPrayer.key(app))
        adhkar("promo-08-after-prayer", Adhkar.KIND_AFTER_PRAYER)
    }

    /** The khatma with the juz grid part filled. */
    @Test
    fun khatmaPartFilled() {
        light()
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("khatma", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        Khatma.setTarget(app, 1)
        for (p in 1..350) Khatma.recordPage(app, p)
        shot("promo-09-khatma", Robolectric.buildActivity(KhatmaActivity::class.java).setup())
    }

    /** Settings: city, calculation method, adhan sound and the adhkar reminders. */
    @Test
    fun settings() {
        light()
        shot(
            "promo-10-settings",
            Robolectric.buildActivity(SettingsActivity::class.java).setup(),
            scrollDp = 250
        )
    }
}
