package com.temoogin.nadi

import android.content.Context
import android.content.Intent
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** محرك التجويد: عدّ المواضع لكل قاعدة، وعيّنات للمراجعة، وصفحة مصحف ملوّنة. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TajweedTest {

    @Before
    fun setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("nadi", Context.MODE_PRIVATE)
            .edit().putInt("accent_theme", 1).commit()
    }

    @Test
    fun counts() {
        val ctx = RuntimeEnvironment.getApplication()
        val tally = HashMap<String, Int>()
        var total = 0
        for (surah in 1..114) {
            val ayahs = Quran.ayahs(ctx, surah) ?: continue
            for (text in ayahs) {
                for (span in Tajweed.spans(text)) {
                    tally[span.rule] = (tally[span.rule] ?: 0) + 1
                    total++
                }
            }
        }
        println("TAJWEED_TOTAL=$total")
        for ((rule, n) in tally) println("TAJWEED_$rule=$n")
        // عيّنات معروفة للمراجعة اليدوية
        for ((s, a) in listOf(2 to 2, 2 to 4, 2 to 26, 2 to 27, 114 to 1, 1 to 7)) {
            val text = Quran.ayahs(ctx, s)?.getOrNull(a - 1) ?: continue
            val marks = Tajweed.spans(text).joinToString(",") {
                "$s:$a[${it.start},${it.end})${it.rule}=${text.substring(it.start, it.end)}"
            }
            println("SAMPLE $s:$a -> $marks")
        }
    }

    @Test
    fun page() {
        Prefs(RuntimeEnvironment.getApplication()).setTajweed(true)
        val intent = Intent(RuntimeEnvironment.getApplication(), MushafActivity::class.java)
            .putExtra(MushafActivity.EXTRA_PAGE, 3)
        ScreenShot.captureWith(MushafActivity::class.java, intent, "tajweed-page")
    }
}
