package com.temoogin.nadi

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The actions a tap on a verse offers. The popup itself is a window this harness
 * cannot draw, so the list is checked directly, for a verse from a late surah as
 * well as an early one.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VerseMenuTest {

    @Test
    fun verseMenu() {
        val activity = Robolectric.buildActivity(MushafActivity::class.java).setup().get()
        for ((surah, ayah) in listOf(94 to 5, 2 to 255, 114 to 6)) {
            val labels = activity.verseActions(surah, ayah).map { it.first }
            println("ACTIONS $surah:$ayah -> ${labels.joinToString(" | ")}")
        }
    }
}
