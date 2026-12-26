package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import org.json.JSONObject

/**
 * معاني الكلمات: المعنى المفرداتي للآية، وغريب ألفاظها، والتحليل الصرفي كلمة كلمة.
 *
 * The three come from one file per surah in assets/content/maany, so the screen opens
 * with no database and no network: the surah's file is at most a few hundred kilobytes.
 */
class MaanyActivity : SimpleBase() {

    companion object {
        const val EXTRA_SURAH = "surah"
        const val EXTRA_AYAH = "ayah"
    }

    private var surah = 1
    private var ayah = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_maany)
        BottomNav.attach(this, BottomNav.SECTIONS)

        surah = intent.getIntExtra(EXTRA_SURAH, 0)
        ayah = intent.getIntExtra(EXTRA_AYAH, 0)
        if (surah <= 0 || ayah <= 0) {
            val today = DailyVerse.today(this)?.second
            surah = today?.surah ?: 1
            ayah = today?.ayah ?: 1
        }

        val index = Quran.index(this).firstOrNull { it.number == surah }
        findViewById<TextView>(R.id.tvMaanyRef).text =
            getString(R.string.tafsir_ref, index?.name ?: "", TimeFormat.arabic(ayah))

        findViewById<View>(R.id.btnMaanyMushaf).setOnClickListener {
            startActivity(
                Intent(this, MushafActivity::class.java)
                    .putExtra(MushafActivity.EXTRA_PAGE, Mushaf.pageOf(this, surah, ayah))
            )
        }

        render()
    }

    private fun render() {
        val meaning = findViewById<TextView>(R.id.tvMaanyMeaning)
        val gharib = findViewById<TextView>(R.id.tvMaanyGharib)
        val words = findViewById<TextView>(R.id.tvMaanyWords)

        val verse = verse(this, surah, ayah)

        meaning.text = verse?.optString("m")?.takeIf { it.isNotBlank() }
            ?: getString(R.string.maany_no_meaning)
        gharib.text = verse?.optString("g")?.takeIf { it.isNotBlank() }
            ?: getString(R.string.maany_no_gharib)

        val list = verse?.optJSONArray("w")
        if (list == null || list.length() == 0) {
            words.text = getString(R.string.maany_no_words)
        } else {
            val lines = ArrayList<String>(list.length())
            for (i in 0 until list.length()) {
                val row = list.optJSONArray(i) ?: continue
                val analysis = digits(row.optString(0))
                val root = row.optString(1)
                lines.add(
                    if (root.isNotBlank()) getString(R.string.maany_word_line, analysis, root)
                    else analysis
                )
            }
            words.text = lines.joinToString("\n")
        }
    }

    /** The analysis text carries Latin digits; the screen is Arabic throughout. */
    private fun digits(text: String): String {
        if (text.isEmpty()) return text
        val out = StringBuilder(text.length)
        for (c in text) out.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        return out.toString()
    }

    /** One verse's entry from its surah's file, or null when that verse has none. */
    internal fun verse(activity: android.content.Context, surah: Int, ayah: Int): JSONObject? = try {
        val text = activity.assets.open("content/maany/" + String.format(java.util.Locale.ROOT, "%03d", surah) + ".json")
            .bufferedReader(Charsets.UTF_8).use { it.readText() }
        JSONObject(text).optJSONObject(ayah.toString())
    } catch (t: Throwable) {
        null
    }
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
