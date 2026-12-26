package com.temoogin.nadi

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * patch32: every screen in each of the three accents. The check is done on pixels after
 * the fact (a green accent left anywhere in a teal render is a place the theme missed),
 * so this class only renders; the measuring happens on the files.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThemeSweepTest {

    private val app get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis())
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putBoolean("simple_mode", false).commit()
    }

    private fun accent(a: Int) {
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit().putInt("accent_theme", a).commit()
    }

    private fun plain(cls: Class<out Activity>, name: String, a: Int, night: Boolean) {
        accent(a)
        ScreenShot.capture(cls, "sw-${aName(a)}-$name${if (night) "-night" else ""}", night = night)
    }

    private fun withIntent(cls: Class<out Activity>, intent: Intent, name: String, a: Int, night: Boolean) {
        accent(a)
        ScreenShot.captureWith(cls, intent, "sw-${aName(a)}-$name${if (night) "-night" else ""}", night = night)
    }

    private fun aName(a: Int) = when (a) { 1 -> "teal"; 2 -> "gold"; else -> "green" }

    private fun adhkar(kind: String) = Intent(app, AdhkarActivity::class.java)
        .putExtra(AdhkarActivity.EXTRA_KIND, kind)

    private fun tafsir(surah: Int, ayah: Int) = Intent(app, TafsirActivity::class.java)
        .putExtra(TafsirActivity.EXTRA_SURAH, surah)
        .putExtra(TafsirActivity.EXTRA_AYAH, ayah)

    // ---- green (baseline) ----
    @Test fun green() = sweep(0, false)

    // ---- teal ----
    @Test fun teal() = sweep(1, false)

    // ---- gold ----
    @Test fun gold() = sweep(2, false)

    // ---- gold at night ----
    @Test fun tealNight() = sweep(1, true)

    @Test fun goldNight() = sweep(2, true)

    private fun one(name: String, block: () -> Unit) {
        val r = runCatching { block() }
        if (r.isFailure) println("SWEEPERR [$name] " + r.exceptionOrNull()?.javaClass?.simpleName + ": " + r.exceptionOrNull()?.message?.take(140))
    }

    private fun sweep(a: Int, night: Boolean) {
        one("home") { plain(MainActivity::class.java, "home", a, night) }
        one("prayer") { plain(PrayerActivity::class.java, "prayer", a, night) }
        one("quran") { plain(QuranActivity::class.java, "quran", a, night) }
        one("adhkar") { withIntent(AdhkarActivity::class.java, adhkar(Adhkar.KIND_MORNING), "adhkar", a, night) }
        one("tasbih") { plain(TasbihActivity::class.java, "tasbih", a, night) }
        one("sections") { plain(SectionsActivity::class.java, "sections", a, night) }
        one("topics") { withIntent(StudyActivity::class.java, Intent(app, StudyActivity::class.java).putExtra(StudyActivity.EXTRA_MODE, StudyActivity.MODE_TOPICS), "topics", a, night) }
        one("backup") { plain(BackupActivity::class.java, "backup", a, night) }
        one("hijri") { plain(HijriCalendarActivity::class.java, "hijri", a, night) }
        one("ramadan") { plain(RamadanActivity::class.java, "ramadan", a, night) }
        one("custom") { plain(CustomAdhkarActivity::class.java, "custom", a, night) }
        one("favourites") { plain(FavouritesActivity::class.java, "favourites", a, night) }
        one("tafsir") { withIntent(TafsirActivity::class.java, tafsir(1, 1), "tafsir", a, night) }
        one("sources") { plain(SourcesActivity::class.java, "sources", a, night) }
        one("about") { plain(AboutActivity::class.java, "about", a, night) }
        one("settings") { plain(SettingsActivity::class.java, "settings", a, night) }
        one("more") { plain(MoreActivity::class.java, "more", a, night) }
        one("fonts") { plain(FontsActivity::class.java, "fonts", a, night) }
        one("khatma") { plain(KhatmaActivity::class.java, "khatma", a, night) }
        one("wird") { plain(WirdActivity::class.java, "wird", a, night) }
        one("qibla") { plain(QiblaActivity::class.java, "qibla", a, night) }
        one("adhansound") { plain(AdhanSoundActivity::class.java, "adhansound", a, night) }
        one("mushaf") { plain(MushafActivity::class.java, "mushaf", a, night) }
        one("ruqyah") { plain(RuqyahActivity::class.java, "ruqyah", a, night) }
    }
}
