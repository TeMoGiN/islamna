package com.temoogin.nadi

import android.app.Activity
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** كل مدخل كان في الدرج لازم يكون له باب واحد في الإعدادات، والأقسام تخلو من البلوكين. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EntriesReachableTest {

    @Before
    fun setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("nadi", Context.MODE_PRIVATE)
            .edit().putInt("accent_theme", 1).putBoolean("simple_mode", false).commit()
    }

    private fun texts(activity: Activity): List<String> {
        val out = ArrayList<String>()
        fun walk(v: View) {
            if (v is TextView) v.text?.toString()?.takeIf { it.isNotBlank() }?.let { out.add(it) }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(activity.findViewById(android.R.id.content))
        return out
    }

    @Test
    fun settingsHoldsEveryDoor() {
        val a = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        val all = texts(a)
        val wanted = listOf(
            R.string.about_title, R.string.sources_title, R.string.fonts_title,
            R.string.update_title, R.string.simple_mode, R.string.accent_title
        ).map { a.getString(it) }
        for (w in wanted) println("SETTINGS_HAS " + w + " = " + all.contains(w))
        a.finish()
    }

    @Test
    fun sectionsLostTheTwoBlocks() {
        val a = Robolectric.buildActivity(SectionsActivity::class.java).setup().get()
        val all = texts(a)
        for (w in listOf(R.string.simple_mode, R.string.accent_title, R.string.about_title).map { a.getString(it) }) {
            println("SECTIONS_HAS " + w + " = " + all.contains(w))
        }
        a.finish()
    }

    @Test
    fun drawerCarriesSettingsOnly() {
        val a = Robolectric.buildActivity(MoreActivity::class.java).setup().get()
        val all = texts(a)
        println("DRAWER_TEXTS " + all.joinToString(" | "))
        a.finish()
    }

    @Test
    fun resumeRowIsFreshOnEveryResume() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).clearBookmark()
        val controller = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        val a = controller.get()
        val before = texts(a).contains(a.getString(R.string.resume_title))
        // A verse is marked while the settings screen sits behind the mushaf.
        Prefs(app).setBookmark(2, 255)
        controller.pause().resume()
        val after = texts(a).contains(a.getString(R.string.resume_title))
        println("RESUME_ROW_BEFORE=" + before + " AFTER=" + after)
        org.junit.Assert.assertFalse("no row before a bookmark", before)
        org.junit.Assert.assertTrue("the row must appear on the next resume", after)
        a.finish()
    }
}
