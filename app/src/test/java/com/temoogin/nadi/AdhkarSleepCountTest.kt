package com.temoogin.nadi

import android.content.Intent
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.button.MaterialButton
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class AdhkarSleepCountTest {
    @Test
    fun correctedCounterCompletesAfterOneTapAndLeavesOtherCountsIntact() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = Prefs(app)
        prefs.migrateAdhkarLayout()
        prefs.setDark(false)
        prefs.setCount(Adhkar.KIND_SLEEP, 8, 4)
        prefs.setCount(Adhkar.KIND_MORNING, 0, 1)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        val controller = Robolectric.buildActivity(AdhkarActivity::class.java,
            Intent(app, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_SLEEP)).setup()
        val activity = controller.get()
        val list = activity.findViewById<ViewGroup>(R.id.listAdhkar)
        val items = Adhkar.set(activity, Adhkar.KIND_SLEEP)
        assertEquals(16, items.size)
        assertEquals(1, items[11].repeat)
        val cardPosition = 11 + items.take(11).count { it.note.isNotEmpty() }
        val card = list.getChildAt(cardPosition) as ViewGroup
        val row = card.getChildAt(card.childCount - 1) as ViewGroup
        val button = row.getChildAt(0) as MaterialButton
        assertEquals(activity.getString(R.string.adhkar_counter, "٠", "١"), button.text.toString())
        button.performClick()
        assertEquals(activity.getString(R.string.adhkar_done, "١", "١"), button.text.toString())
        button.performClick()
        assertEquals(1, prefs.count(Adhkar.KIND_SLEEP, 11))
        assertEquals(4, prefs.count(Adhkar.KIND_SLEEP, 8))
        assertEquals(1, prefs.count(Adhkar.KIND_MORNING, 0))
        controller.pause().stop().destroy()
    }

}
