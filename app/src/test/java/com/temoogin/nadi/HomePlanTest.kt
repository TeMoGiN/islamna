package com.temoogin.nadi

import android.content.Context
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** كارت خطة الحفظ في الرئيسية: مفيش خطة، وفيه خطة. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomePlanTest {

    private fun app() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        app().getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putInt("accent_theme", 1).commit()
        // نبدأ من غير أي خطة
        app().getSharedPreferences("nadi_memorise", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun findScroll(v: android.view.View): android.widget.ScrollView? {
        if (v is android.widget.ScrollView) return v
        if (v is android.view.ViewGroup) {
            for (i in 0 until v.childCount) findScroll(v.getChildAt(i))?.let { return it }
        }
        return null
    }

    /** ينزل بالصفحة لكارت الخطة قبل التصوير. */
    private fun scrollToPlan(activity: android.app.Activity) {
        // اختبار بس: نخفي الكروت اللي فوق علشان كارت الخطة يبان كامل في الصورة.
        for (id in intArrayOf(R.id.cardAyah, R.id.cardDua, R.id.cardNextPrayer,
                              R.id.cardPrayerLog, R.id.tvHijri, R.id.cardRamadan)) {
            activity.findViewById<android.view.View>(id)?.visibility = android.view.View.GONE
        }
        val card = activity.findViewById<android.view.View>(R.id.cardPlan)
        card?.requestFocus()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
    }

    @Test
    fun noPlan() {
        ScreenShot.capture(MainActivity::class.java, "home-plan-empty") { scrollToPlan(it) }
    }

    @Test
    fun withPlan() {
        val ctx = app()
        Memorise.savePlan(ctx, Memorise.Plan(surah = 2, from = 1, to = 286, perDay = 5, hour = 20, minute = 0, remind = true))
        ScreenShot.capture(MainActivity::class.java, "home-plan-set") { scrollToPlan(it) }
    }
}
