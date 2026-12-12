package com.temoogin.nadi

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * «خط المصحف»: the face the Quran is read in, each one shown with a real ayah
 * from the app's own text so the difference is seen, not described.
 */
class FontsActivity : AppCompatActivity() {

    private val rows = listOf(
        Triple(QuranFonts.AMIRI, R.id.fontAmiri, R.id.previewAmiri),
        Triple(QuranFonts.SCHEHERAZADE, R.id.fontScheherazade, R.id.previewScheherazade),
        Triple(QuranFonts.NOTO, R.id.fontNoto, R.id.previewNoto),
        Triple(QuranFonts.AMIRI_REGULAR, R.id.fontAmiriRegular, R.id.previewAmiriRegular),
        Triple(QuranFonts.LATEEF, R.id.fontLateef, R.id.previewLateef),
        Triple(QuranFonts.NEW, R.id.fontNew, R.id.previewNew)
    )

    private val names = listOf(
        R.id.nameAmiri to QuranFonts.AMIRI,
        R.id.nameScheherazade to QuranFonts.SCHEHERAZADE,
        R.id.nameNoto to QuranFonts.NOTO,
        R.id.nameAmiriRegular to QuranFonts.AMIRI_REGULAR,
        R.id.nameLateef to QuranFonts.LATEEF,
        R.id.nameNew to QuranFonts.NEW
    )

    private val picked = listOf(
        R.id.pickedAmiri to QuranFonts.AMIRI,
        R.id.pickedScheherazade to QuranFonts.SCHEHERAZADE,
        R.id.pickedNoto to QuranFonts.NOTO,
        R.id.pickedAmiriRegular to QuranFonts.AMIRI_REGULAR,
        R.id.pickedLateef to QuranFonts.LATEEF,
        R.id.pickedNew to QuranFonts.NEW
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fonts)
        val prefs = Prefs(this)
        val ayah = getString(R.string.home_ayah)

        for ((id, rowId, previewId) in rows) {
            val face = QuranFonts.typeface(this, id)
            val preview = findViewById<TextView>(previewId)
            preview.text = ayah
            if (face != null) preview.typeface = face
            findViewById<View>(rowId).setOnClickListener {
                prefs.setQuranFont(id)
                showPicked(prefs.quranFont())
            }
        }

        // The cards are named by number only: the face itself is the thing to
        // look at, and a name in the preview only gets in the way of that.
        for ((index, pair) in names.withIndex()) {
            val view = findViewById<TextView>(pair.first)
            view.text = if (pair.second == QuranFonts.NEW) getString(R.string.fonts_label_new)
            else getString(R.string.fonts_label, TimeFormat.arabic(index + 1))
        }

        showPicked(prefs.quranFont())

        findViewById<View>(R.id.btnCloseFonts).setOnClickListener { finish() }
    }

    private fun showPicked(id: String) {
        for ((viewId, fontId) in picked) {
            findViewById<View>(viewId).visibility = if (fontId == id) View.VISIBLE else View.GONE
        }
    }
}
