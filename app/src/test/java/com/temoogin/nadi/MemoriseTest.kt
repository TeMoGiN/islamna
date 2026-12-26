package com.temoogin.nadi

import android.content.Context
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** خطة الحفظ: شاشة البداية، ثم خطة شغالة فيها ورد جديد ومراجعة مستحقة. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MemoriseTest {

    private val app get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit().putInt("accent_theme", 1).commit()
        app.getSharedPreferences("nadi_memorise", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun setup() {
        ScreenShot.capture(MemoriseActivity::class.java, "memorise-setup")
    }

    @Test
    fun activePlan() {
        Memorise.savePlan(app, Memorise.Plan(surah = 94, from = 1, to = 8, perDay = 3, hour = 20, minute = 0, remind = true))
        val day = Memorise.dayKey()
        app.getSharedPreferences("nadi_memorise", Context.MODE_PRIVATE).edit()
            .putString("marks", "1:0:${day - 3},2:0:${day - 3},3:0:${day - 3}")
            .putInt("streak", 3)
            .commit()
        println("DUE=${Memorise.due(app, Memorise.plan(app)!!)} PORTION=${Memorise.portion(app, Memorise.plan(app)!!)}")
        ScreenShot.capture(MemoriseActivity::class.java, "memorise-plan")
    }
}
