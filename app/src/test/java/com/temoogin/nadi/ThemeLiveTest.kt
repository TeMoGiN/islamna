package com.temoogin.nadi

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * السمة: changing the accent while a screen is open. The screen is left and returned
 * to the way the framework does it, and the accent the activity resolves afterwards
 * is printed, so the change can be seen without closing the app.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThemeLiveTest {

    @Test
    fun accentAppliesOnReturn() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setAccent(0)
        val controller = Robolectric.buildActivity(SectionsActivity::class.java).setup()
        println("THEME before=%06X".format(Accent.color(controller.get()) and 0xFFFFFF))

        Prefs(app).setAccent(1)
        val a1 = controller.get()
        Accent.check(a1)
        val a2 = controller.get()
        println("THEME same-instance=${a1 === a2} accentNow=%06X".format(Accent.color(a2) and 0xFFFFFF))
        controller.recreate()
        val a3 = controller.get()
        println("THEME after-controller-recreate=%06X same=${a2 === a3}".format(Accent.color(a3) and 0xFFFFFF))

        Prefs(app).setAccent(2)
        controller.pause().resume()
        println("THEME after-gold=%06X".format(Accent.color(controller.get()) and 0xFFFFFF))

        Prefs(app).setAccent(0)
    }
}
