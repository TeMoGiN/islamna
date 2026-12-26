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

/** التفاسير الأربعة: القائمة، وعرض نص السعدي والبغوي. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TafsirFourTest {

    @Before
    fun setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("nadi", Context.MODE_PRIVATE)
            .edit().putInt("accent_theme", 1).commit()
    }

    @Test
    fun counts() {
        val ctx = RuntimeEnvironment.getApplication()
        val db = TafsirDb.ensure(ctx)
        println("TAFSIR_NAMES=" + TafsirDb.names.joinToString("|"))
        for (name in TafsirDb.names) {
            val n = db?.rawQuery("SELECT count(*) FROM tafsir WHERE name=?", arrayOf(name))
                ?.use { it.moveToFirst(); it.getInt(0) } ?: -1
            println("TAFSIR_ROWS_$name=$n")
        }
    }

    @Test
    fun screen() {
        val ctx = RuntimeEnvironment.getApplication()
        val intent = Intent(ctx, TafsirActivity::class.java)
            .putExtra(TafsirActivity.EXTRA_SURAH, 1)
            .putExtra(TafsirActivity.EXTRA_AYAH, 1)
        ScreenShot.captureWith(TafsirActivity::class.java, intent, "tafsir-four")
    }
}
