package com.temoogin.nadi

import android.content.Context
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** حديث اليوم على الرئيسية: المحتوى بيتغيّر باليوم وبيفتح الحديث الصحيح. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DailyHadithTest {

    @Before
    fun setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("nadi", Context.MODE_PRIVATE)
            .edit().putInt("accent_theme", 1).putString("home_order", "").commit()
    }

    @Test
    fun today() {
        val ctx = RuntimeEnvironment.getApplication()
        val item = DailyHadith.today(ctx)
        println("HADITH_TODAY=" + (item?.n ?: -1) + "|" + (item?.title ?: ""))
        println("HADITH_ITEMS=" + Nawawi.items(ctx).size)
    }

    @Test
    fun card() {
        val item = DailyHadith.today(RuntimeEnvironment.getApplication())
        ScreenShot.capture(MainActivity::class.java, "home-hadith") { activity ->
            for (id in intArrayOf(R.id.cardAyah, R.id.cardDua, R.id.cardNextPrayer,
                                  R.id.cardPrayerLog, R.id.tvHijri, R.id.cardRamadan, R.id.cardPlan)) {
                activity.findViewById<android.view.View>(id)?.visibility = android.view.View.GONE
            }
            println("SHOWN_HADITH=" + item?.n)
        }
    }
}
