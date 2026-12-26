package com.temoogin.nadi

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * كل آية في المصحف، في كل تفسير من الأربعة، من خلال كود التطبيق نفسه:
 * TafsirDb.passage يعطي مقطعًا غير فارغ، يغطي الآية المطلوبة، ونصه هو نص
 * المقطع الذي يبدأ عند أول آية فيه — لا نص آية مجاورة.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TafsirAuditTest {

    private fun verseCounts(): Map<Int, Int> =
        Quran.index(RuntimeEnvironment.getApplication()).associate { it.number to it.ayahCount }

    @Test
    fun everyVerseEveryTafsir() {
        val app = RuntimeEnvironment.getApplication()
        val db = TafsirDb.ensure(app) ?: throw AssertionError("db did not open")
        val counts = verseCounts()
        println("AUDIT surahs=${counts.size} verses=${counts.values.sum()}")

        var checked = 0
        val failures = ArrayList<String>()

        for (name in TafsirDb.names) {
            var nulls = 0
            var empty = 0
            var outOfRange = 0
            var mismatched = 0
            for ((surah, last) in counts) {
                for (ayah in 1..last) {
                    checked++
                    val passage = TafsirDb.passage(app, surah, ayah, name)
                    if (passage == null) { nulls++; if (failures.size < 12) failures.add("$name $surah:$ayah null"); continue }
                    if (passage.text.isBlank()) { empty++; if (failures.size < 12) failures.add("$name $surah:$ayah empty") }
                    if (ayah < passage.from || ayah > passage.to) {
                        outOfRange++
                        if (failures.size < 12) failures.add("$name $surah:$ayah range ${passage.from}..${passage.to}")
                    }
                    // the text must be the row that starts this passage
                    val expected = db.rawQuery(
                        "SELECT text FROM tafsir_passage WHERE sura=? AND from_aya=? AND name=? LIMIT 1",
                        arrayOf(surah.toString(), passage.from.toString(), name)
                    ).use { if (it.moveToFirst()) it.getString(0) else null }
                    if (expected != null && expected != passage.text) {
                        mismatched++
                        if (failures.size < 12) failures.add("$name $surah:$ayah text differs from passage start")
                    }
                }
            }
            println("AUDIT $name nulls=$nulls empty=$empty outOfRange=$outOfRange mismatched=$mismatched")
        }
        println("AUDIT total_checked=$checked failures=${failures.size}")
        failures.take(12).forEach { println("AUDIT FAIL $it") }
        if (failures.isNotEmpty()) throw AssertionError("tafsir audit failed: ${failures.first()}")
    }
}
