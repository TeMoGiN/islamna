package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** The surah list. Tapping one opens the reader at the last place read. */
class QuranActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quran)

        val prefs = Prefs(this)
        styleBand()
        val surahs = Quran.index(this)
        val list = findViewById<ListView>(R.id.listSurahs)
        val error = findViewById<TextView>(R.id.tvQuranError)

        if (surahs.isEmpty()) {
            // Say what went wrong instead of showing a dead screen.
            error.visibility = View.VISIBLE
            error.text = getString(R.string.quran_error) + "\n" + (Quran.indexError() ?: "")
            list.visibility = View.GONE
            return
        }
        error.visibility = View.GONE
        list.visibility = View.VISIBLE

        findViewById<android.view.View>(R.id.btnMushaf).setOnClickListener {
            startActivity(Intent(this, MushafActivity::class.java))
        }

        // «متابعة القراءة»: straight back to the verse he marked, if he marked one.
        val resume = findViewById<TextView>(R.id.rowResume)
        val mark = prefs.bookmark()
        if (mark != null) {
            val name = surahs.firstOrNull { it.number == mark.first }?.name ?: ""
            resume.text = getString(R.string.resume_title) + " · " +
                getString(R.string.resume_line, name, arabicNumber(mark.second))
            resume.visibility = View.VISIBLE
            resume.setOnClickListener {
                // Reading is paged by the printed mushaf, so the mark opens its page.
                val intent = Intent(this, MushafActivity::class.java)
                intent.putExtra(
                    MushafActivity.EXTRA_PAGE,
                    Mushaf.pageOf(this, mark.first, mark.second)
                )
                startActivity(intent)
            }
        } else {
            resume.visibility = View.GONE
        }

        val labels = surahs.map { "${it.name}  ·  ${it.ayahCount}" }
        list.adapter = ArrayAdapter(this, R.layout.row_surah, labels)
        list.setOnItemClickListener { _, _, position, _ ->
            // A surah opens on its own first printed page.
            val intent = Intent(this, MushafActivity::class.java)
            intent.putExtra(
                MushafActivity.EXTRA_PAGE,
                Mushaf.pageOf(this, surahs[position].number, 1)
            )
            startActivity(intent)
        }
    }

    private fun arabicNumber(n: Int): String {
        val sb = StringBuilder()
        for (c in n.toString()) sb.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        return sb.toString()
    }

    /** The band keeps its drawn proportions and its title fits inside it. */
    private fun styleBand() {
        val box = findViewById<android.view.View>(R.id.boxBand)
        val title = findViewById<TextView>(R.id.tvQuranTitle)
        box.post {
            val width = (box.parent as? android.view.View)?.width ?: box.width
            if (width <= 0) return@post
            val params = box.layoutParams
            params.height = (width * 0.15f).toInt()
            box.layoutParams = params
            val probe = android.text.TextPaint(title.paint)
            var size = width * 0.052f
            val maxWidth = width * 0.72f
            while (size > 8f) {
                probe.textSize = size
                if (probe.measureText(title.text.toString()) <= maxWidth) break
                size -= 0.5f
            }
            title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size)
        }
    }
}
