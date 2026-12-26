package com.temoogin.nadi

import android.content.Context
import android.content.Intent
import org.json.JSONObject
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** معاني الكلمات: تغطية الملفات، ثم رندر الشاشة على آية لها المعنى والغريب والتحليل. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MaanyTest {

    @Before
    fun setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("nadi", Context.MODE_PRIVATE)
            .edit().putInt("accent_theme", 1).commit()
    }

    @Test
    fun coverage() {
        val ctx = RuntimeEnvironment.getApplication()
        var verses = 0
        var meaning = 0
        var gharib = 0
        var words = 0
        for (s in 1..114) {
            val name = "content/maany/" + String.format(java.util.Locale.ROOT, "%03d", s) + ".json"
            val text = ctx.assets.open(name).bufferedReader().use { it.readText() }
            val o = JSONObject(text)
            verses += o.length()
            for (k in o.keys()) {
                val v = o.getJSONObject(k)
                if (v.optString("m").isNotBlank()) meaning++
                if (v.optString("g").isNotBlank()) gharib++
                if ((v.optJSONArray("w")?.length() ?: 0) > 0) words++
            }
        }
        println("MAANY_VERSES=$verses")
        println("MAANY_MEANING=$meaning")
        println("MAANY_GHARIB=$gharib")
        println("MAANY_WORDS=$words")
    }

    @Test
    fun screen() {
        val intent = Intent(RuntimeEnvironment.getApplication(), MaanyActivity::class.java)
            .putExtra(MaanyActivity.EXTRA_SURAH, 1)
            .putExtra(MaanyActivity.EXTRA_AYAH, 2)
        ScreenShot.captureWith(MaanyActivity::class.java, intent, "maany")
    }

    @Test
    fun screenWithoutMeaning() {
        val intent = Intent(RuntimeEnvironment.getApplication(), MaanyActivity::class.java)
            .putExtra(MaanyActivity.EXTRA_SURAH, 2)
            .putExtra(MaanyActivity.EXTRA_AYAH, 3)
        ScreenShot.captureWith(MaanyActivity::class.java, intent, "maany-empty")
    }

    @Test
    fun night() {
        val intent = Intent(RuntimeEnvironment.getApplication(), MaanyActivity::class.java)
            .putExtra(MaanyActivity.EXTRA_SURAH, 1)
            .putExtra(MaanyActivity.EXTRA_AYAH, 2)
        ScreenShot.captureWith(MaanyActivity::class.java, intent, "maany-night", night = true)
    }
}
