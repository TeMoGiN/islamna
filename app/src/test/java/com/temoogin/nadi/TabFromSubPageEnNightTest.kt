package com.temoogin.nadi

import android.content.Intent
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** A bottom-bar press must always reach that tab's own root, from a sub-page too. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-night-xxhdpi")
class TabFromSubPageEnNightTest {

    private val rows = listOf(
        "home" to R.id.navHome,
        "prayer" to R.id.navPrayer,
        "quran" to R.id.navQuran,
        "adhkar" to R.id.navAdhkar,
        "sections" to R.id.navSections
    )

    @Test fun everyTabReachesItsRootFromAnAdhkarCard() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(true)
        val c = Robolectric.buildActivity(
            AdhkarActivity::class.java,
            Intent(app, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_PROPHETIC)
        ).setup()
        val a = c.get()
        for ((label, id) in rows) {
            val row = a.findViewById<View>(id)
            println("TAB $label clickable=${row.hasOnClickListeners()}")
            row.performClick()
            val started = shadowOf(a).nextStartedActivity
            println("TAB $label -> ${started?.component?.className ?: "NOTHING"} clearTop=${started?.flags?.and(Intent.FLAG_ACTIVITY_CLEAR_TOP) != 0}")
        }
        c.pause().stop().destroy()
    }

    @Test fun theSameTabAtItsRootStaysPut() {
        val app = RuntimeEnvironment.getApplication()
        val c = Robolectric.buildActivity(AdhkarSectionsActivity::class.java).setup()
        val a = c.get()
        a.findViewById<View>(R.id.navAdhkar).performClick()
        val started = shadowOf(a).nextStartedActivity
        println("ROOT adhkar -> ${started?.component?.className ?: "NOTHING"} singleTop=${started?.flags?.and(Intent.FLAG_ACTIVITY_SINGLE_TOP) != 0}")
        c.pause().stop().destroy()
    }
}
