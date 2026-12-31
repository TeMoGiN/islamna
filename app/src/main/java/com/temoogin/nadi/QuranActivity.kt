package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ListView
import android.widget.TextView

/**
 * قائمة السور: the app's own band at the top, then the surahs set as a mushaf page —
 * the rosette and its number, the name in the mushaf face, the ayah count in gold,
 * and a gold rule between them. The surah he was last in carries «آخر قراءة» on its
 * own row, and the bookmark sits in the line under the title, so both are on screen
 * without a second screen.
 */
class QuranActivity : SimpleBase() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_quran)
        BottomNav.attach(this, BottomNav.QURAN)

        val prefs = Prefs(this)
        val surahs = Quran.index(this)
        val list = findViewById<ListView>(R.id.listSurahs)
        val error = findViewById<TextView>(R.id.tvQuranError)
        val subtitle = findViewById<TextView>(R.id.tvQuranSubtitle)

        if (surahs.isEmpty()) {
            // Say what went wrong instead of showing a dead screen.
            error.visibility = View.VISIBLE
            error.text = getString(R.string.quran_error) + "\n" + (Quran.indexError() ?: "")
            list.visibility = View.GONE
            subtitle.visibility = View.GONE
            return
        }
        error.visibility = View.GONE
        list.visibility = View.VISIBLE

        // The count is the app's own index, not a number typed into a string.
        subtitle.text = getString(R.string.surah_index_sub, arabicNumber(surahs.size))

        // The surah he was last in, taken from the page he last left off at.
        val lastPage = prefs.lastPage()
        val lastSurah = Mushaf.pages(this).firstOrNull { it.number == lastPage }?.firstSurah ?: 0

        // «متابعة القراءة»: his bookmark when there is one, and the way back into the
        // mushaf when there is not, so the page view is never more than one tap away.
        // «متابعة القراءة»: the mark he made last when there is one — a page mark or a
        // verse bookmark — and the place he stopped at when there is not. The same rule
        // the mushaf itself opens on, so the two never disagree.
        val resume = findViewById<TextView>(R.id.rowResume)
        val mark = prefs.bookmark()
        val newest = prefs.newestMarkPage()
        resume.visibility = View.VISIBLE
        if (newest > 0) {
            val markPage = mark?.let { Mushaf.pageOf(this, it.first, it.second) }
            if (markPage == newest) {
                val name = surahs.firstOrNull { it.number == mark!!.first }?.name ?: ""
                resume.text = getString(R.string.resume_title) + " · " +
                    getString(R.string.resume_line, name, arabicNumber(mark!!.second))
            } else {
                resume.text = getString(R.string.resume_title) + " · " +
                    getString(R.string.resume_page, arabicNumber(newest))
            }
            resume.setOnClickListener { openMushafAt(newest) }
        } else {
            resume.text = getString(R.string.resume_title) + " · " +
                getString(R.string.resume_page, arabicNumber(lastPage))
            resume.setOnClickListener { openMushafAt(lastPage) }
        }

        list.adapter = SurahAdapter(surahs, lastSurah)
        list.setOnItemClickListener { _, _, position, _ ->
            // A surah opens on its own first printed page.
            openMushafAt(Mushaf.pageOf(this, surahs[position].number, 1))
        }
    }

    private fun openMushafAt(page: Int) {
        startActivity(
            Intent(this, MushafActivity::class.java).putExtra(MushafActivity.EXTRA_PAGE, page)
        )
    }

    /** One surah row: the name, its ayah count, its number, and the last-read mark. */
    private inner class SurahAdapter(
        private val items: List<Quran.SurahInfo>,
        private val lastSurah: Int
    ) : BaseAdapter() {

        override fun getCount(): Int = items.size

        override fun getItem(position: Int): Quran.SurahInfo = items[position]

        override fun getItemId(position: Int): Long = items[position].number.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val row = convertView
                ?: LayoutInflater.from(parent.context).inflate(R.layout.row_surah_index, parent, false)
            val surah = items[position]
            val here = surah.number == lastSurah
            row.findViewById<TextView>(R.id.surahNameC).apply {
                text = getString(R.string.surah_name_prefixed, surah.name)
                setTextColor(if (here) Accent.color(this@QuranActivity, R.attr.nadiAccentDeep) else getColor(R.color.tezhip_ink))
            }
            // «مَكِّيَّة · ٧ آيَات» — the revelation from SurahRevelation, the count from
            // the index the app already carries. Nothing typed by hand.
            val place = getString(
                if (SurahRevelation.isMakki(surah.number)) R.string.surah_meta_makkiya
                else R.string.surah_meta_madaniya
            )
            row.findViewById<TextView>(R.id.surahCountC).text =
                getString(R.string.surah_meta_line, place, SurahLabels.ayahs(surah.ayahCount))
            row.findViewById<TextView>(R.id.surahNumberC).text = arabicNumber(surah.number)
            row.findViewById<TextView>(R.id.surahMarkC).visibility =
                if (here) View.VISIBLE else View.GONE
            val percent = SurahProgress.percent(this@QuranActivity, surah.number)
            row.findViewById<android.widget.ProgressBar>(R.id.surahProgressC).apply {
                visibility = if (percent > 0) View.VISIBLE else View.GONE
                progress = percent
            }
            return row
        }
    }

    private fun arabicNumber(n: Int): String {
        val sb = StringBuilder()
        for (c in n.toString()) sb.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        return sb.toString()
    }
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
