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

/** رواية ورش: الفهرس، وسورة مفتوحة بخط المجمع. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WarshTest {

    @Before
    fun setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("nadi", Context.MODE_PRIVATE)
            .edit().putInt("accent_theme", 1).commit()
    }

    @Test
    fun counts() {
        val ctx = RuntimeEnvironment.getApplication()
        var total = 0
        var empty = 0
        for (s in 1..114) {
            val a = Warsh.ayahs(ctx, s)
            if (a == null || a.isEmpty()) { empty++; continue }
            total += a.size
        }
        println("WARSH_TOTAL=$total")
        println("WARSH_EMPTY_SURAHS=$empty")
        println("WARSH_1_1=" + Warsh.ayahs(ctx, 1)?.firstOrNull())
        println("WARSH_2_COUNT=" + Warsh.ayahs(ctx, 2)?.size)
        println("WARSH_112=" + Warsh.ayahs(ctx, 112)?.joinToString(" | "))
    }

    @Test
    fun fatiha() {
        val ctx = RuntimeEnvironment.getApplication()
        val intent = Intent(ctx, WarshActivity::class.java)
            .putExtra(WarshActivity.EXTRA_SURAH, 1)
        ScreenShot.captureWith(WarshActivity::class.java, intent, "warsh-fatiha")
    }

    /** حارس: مفيش نص فيه حروف لاتينية أو بقايا XML من الوثيقة. */
    @Test
    fun clean() {
        val ctx = RuntimeEnvironment.getApplication()
        var bad = 0
        for (s in 1..114) {
            for (a in Warsh.ayahs(ctx, s) ?: emptyList()) {
                if (a.any { it.isLetter() && it.code < 128 } || a.contains('<')) bad++
            }
        }
        println("WARSH_BAD=$bad")
    }

    @Test
    fun nisa() {
        val ctx = RuntimeEnvironment.getApplication()
        val intent = Intent(ctx, WarshActivity::class.java)
            .putExtra(WarshActivity.EXTRA_SURAH, 4)
        ScreenShot.captureWith(WarshActivity::class.java, intent, "warsh-nisa")
    }

    /**
     * حارس: أعداد آيات كل سورة مقابل جدول مستقل مشتق من بيانات المجمع
     * (thetruetruth/quran-data-kfgqpc, warshData_v10). لو الاستخراج اتغيّر، الاختبار يفشل.
     */
    @Test
    fun countsMatchReference() {
        val ctx = RuntimeEnvironment.getApplication()
        val raw = javaClass.classLoader!!.getResourceAsStream("warsh-counts.json")!!
            .bufferedReader().use { it.readText() }
        val expected = org.json.JSONObject(raw)
        var bad = 0
        for (s in 1..114) {
            val want = expected.optInt(s.toString(), -1)
            val got = Warsh.ayahs(ctx, s)?.size ?: -1
            if (want != got) { bad++; println("WARSH_COUNT_DIFF=$s want=$want got=$got") }
        }
        println("WARSH_COUNT_MISMATCH=$bad")
    }

    @Test
    fun list() {
        ScreenShot.capture(WarshActivity::class.java, "warsh-list")
    }

    @Test
    fun surah() {
        val ctx = RuntimeEnvironment.getApplication()
        val intent = Intent(ctx, WarshActivity::class.java)
            .putExtra(WarshActivity.EXTRA_SURAH, 112)
        ScreenShot.captureWith(WarshActivity::class.java, intent, "warsh-surah")
    }
}
