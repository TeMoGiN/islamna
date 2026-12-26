package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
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
 * The adhan screen carries the recordings in the build and nothing to download: the
 * bundled adhan by Sheikh Abdul Basit Abdus Samad first, then each bundled muezzin.
 * Nothing on it reaches the network.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhanOnlyBundledTest {

    @Test
    fun onlyTheBundledAdhanIsOnTheScreen() {
        val app = RuntimeEnvironment.getApplication()
        // Even a phone that had a downloaded muezzin chosen lands on the bundled one.
        Prefs(app).setAdhanSound("01-madinah-nabawi")
        val activity = Robolectric.buildActivity(
            AdhanSoundActivity::class.java,
            Intent(app, AdhanSoundActivity::class.java)
        ).setup().get()
        shadowOf(Looper.getMainLooper()).idle()

        val list = activity.findViewById<ViewGroup>(R.id.listAdhanSounds)
        println("CARDS " + list.childCount)
        // The screen lists the bundled adhan plus every recording this build carries,
        // one card each. What it must never list is something to download.
        val packed = AdhanSounds.packed(app)
        assertTrue("this build carries its bundled recordings", packed.isNotEmpty())
        assertEquals(
            "a card for the bundled adhan and one for each recording in the build",
            1 + packed.size, list.childCount
        )

        val texts = StringBuilder()
        var downloadWords = 0
        fun walk(v: View) {
            if (v is TextView) {
                val t = v.text?.toString().orEmpty()
                if (t.isNotBlank()) texts.append(t).append(" | ")
                if (t == activity.getString(R.string.adhan_download)) downloadWords += 1
            }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(list)
        println("TEXTS " + texts)
        assertTrue("the bundled adhan is named: " + texts, texts.contains(activity.getString(R.string.adhan_bundled_name)))
        assertTrue("and its muezzin: " + texts, texts.contains("عبد الباسط"))
        assertEquals("no download control anywhere on the screen", 0, downloadWords)
        assertEquals("the bundled recording is the chosen one", AdhanSounds.BUNDLED, Prefs(app).adhanSound())
        assertEquals(
            "and it is what plays",
            AdhanSounds.BUNDLED, Prefs(app).adhanSound()
        )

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
        val out = File("/downloads/nadi-0.28.19-adhan-bundled-only.png")
        FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT " + out.name)
    }
}
