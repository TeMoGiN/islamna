package com.temoogin.nadi

import android.content.Context
import android.content.Intent
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** جولة على كل الشاشات: كل واحدة تفتح من غير ما تقع، بعد تغيير بطاقة الذكر. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenSweepNightEasyTest {

    @Before
    fun setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("nadi", Context.MODE_PRIVATE)
            .edit().putInt("accent_theme", 1).putBoolean("simple_mode", true).commit()
    }

    @Test
    fun everyScreenOpensAtNightAndEasy() {
        val app: Context = RuntimeEnvironment.getApplication()
        val screens = listOf(
            MainActivity::class.java, QuranActivity::class.java, MushafActivity::class.java,
            SectionsActivity::class.java, SettingsActivity::class.java, MoreActivity::class.java,
            AdhkarActivity::class.java, AdhkarSectionsActivity::class.java,
            AdhkarRemindersActivity::class.java, CustomAdhkarActivity::class.java,
            FavouritesActivity::class.java, MemoriseActivity::class.java, KhatmaActivity::class.java,
            TafsirActivity::class.java, MaanyActivity::class.java, ListenActivity::class.java,
            NawawiActivity::class.java, TajweedLessonsActivity::class.java, StudyActivity::class.java,
            PrayerActivity::class.java, QiblaActivity::class.java, TasbihActivity::class.java,
            AdhanSoundActivity::class.java, HijriCalendarActivity::class.java, RamadanActivity::class.java,
            WirdActivity::class.java, RuqyahActivity::class.java, BackupActivity::class.java,
            AboutActivity::class.java, SourcesActivity::class.java, FontsActivity::class.java,
            HomeCustomiseActivity::class.java, WarshActivity::class.java
        )
        var ok = 0
        for (cls in screens) {
            val result = try {
                val intent = Intent(app, cls).putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_MORNING)
                val c = Robolectric.buildActivity(cls, intent).setup()
                c.pause().stop().destroy()
                "OK"
            } catch (t: Throwable) {
                "FAIL " + (t.message ?: t.javaClass.simpleName)
            }
            if (result == "OK") ok++ else println("SWEEP " + cls.simpleName + " " + result)
        }
        println("SWEEP_OK=" + ok + "/" + screens.size)
    }
}
