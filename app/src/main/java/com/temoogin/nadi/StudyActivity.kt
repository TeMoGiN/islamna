package com.temoogin.nadi

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Study: one screen for both the topics index and the tafsir view, because the two are
 * the same shape — a heading, a sample banner, then text read out of the Quran the app
 * already carries. The text behind it comes from [Content.source], so the sample can be
 * replaced without touching this file.
 */
class StudyActivity : SimpleBase() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_study)
        BottomNav.attach(this, BottomNav.SECTIONS)

        // الأقسام opens the topics index; التفسير has its own screen now.
        showTopics(Content.source())
    }

    private fun showTopics(source: Content.Source) {
        findViewById<TextView>(R.id.tvStudyTitle).setText(R.string.study_topics_title)
        findViewById<TextView>(R.id.tvSampleNote).apply {
            if (visibility == View.GONE) {
                text = getString(R.string.study_index_note)
                visibility = View.VISIBLE
            }
        }
        val list = findViewById<LinearLayout>(R.id.listStudy)
        list.removeAllViews()
        val topics = source.topics(this)
        if (topics.isEmpty()) {
            list.addView(note(getString(R.string.study_empty)))
            return
        }
        for (topic in topics) {
            // «٣ آيات» من ٣ لـ١٠، وغير كده «٣٠ آية» — قواعد العدد في العربية.
            val n = topic.verses.size
            val countText = if (n in 3..10)
                getString(R.string.study_topic_count_few, arabic(n))
            else getString(R.string.study_topic_count, arabic(n))
            val card = card(topic.title, countText)
            card.setOnClickListener { showTopic(source, topic) }
            list.addView(card)
        }
    }

    private fun showTopic(source: Content.Source, topic: Content.Topic) {
        findViewById<TextView>(R.id.tvStudyTitle).text = topic.title
        val list = findViewById<LinearLayout>(R.id.listStudy)
        list.removeAllViews()
        val index = Quran.index(this)
        for (verse in topic.verses) {
            val name = index.firstOrNull { it.number == verse.surah }?.name ?: ""
            val text = Quran.ayahs(this, verse.surah)?.getOrNull(verse.ayah - 1) ?: continue
            val block = LinearLayout(this)
            block.orientation = LinearLayout.VERTICAL
            block.setBackgroundResource(R.drawable.bg_section_tile)
            block.setPadding(dp(14), dp(12), dp(14), dp(12))
            val body = TextView(this)
            body.text = text
            body.textSize = 18f
            body.setTypeface(android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL))
            body.setTextColor(getColor(R.color.tezhip_ink))
            val ref = TextView(this)
            ref.text = getString(R.string.study_ref, name, arabic(verse.ayah))
            ref.textSize = 11f
            ref.setTextColor(getColor(R.color.nadi_text_secondary))
            ref.setPadding(0, dp(6), 0, 0)
            block.addView(body)
            block.addView(ref)
            // الآية بتفتح في المصحف على صفحتها، زي ما الموضوع بيفتح على آياته.
            block.isClickable = true
            block.setOnClickListener {
                startActivity(
                    android.content.Intent(this, MushafActivity::class.java)
                        .putExtra(MushafActivity.EXTRA_PAGE, Mushaf.pageOf(this, verse.surah, verse.ayah))
                )
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(8)
            list.addView(block, lp)
        }
        list.addView(note(getString(R.string.study_topic_hint)))
    }

    private fun card(title: String, sub: String): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setBackgroundResource(R.drawable.bg_section_tile)
        box.setPadding(dp(14), dp(13), dp(14), dp(13))
        val head = TextView(this)
        head.text = title
        head.textSize = 16f
        head.setTypeface(head.typeface, android.graphics.Typeface.BOLD)
        head.setTextColor(getColor(R.color.tezhip_ink))
        val line = TextView(this)
        line.text = sub
        line.textSize = 11f
        line.setTextColor(getColor(R.color.nadi_text_secondary))
        line.setPadding(0, dp(3), 0, 0)
        box.addView(head)
        box.addView(line)
        box.isClickable = true
        box.isFocusable = true
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = dp(8)
        box.layoutParams = lp
        return box
    }

    private fun note(text: String): TextView {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = 15f
        tv.setTextColor(getColor(R.color.tezhip_ink))
        tv.setPadding(0, dp(10), 0, dp(6))
        return tv
    }

    private fun arabic(n: Int): String {
        val sb = StringBuilder()
        for (c in n.toString()) sb.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        return sb.toString()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_MODE = "mode"
        const val MODE_TOPICS = "topics"
    }
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
