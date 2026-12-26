package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/**
 * دروس التجويد: قائمة الدروس، وبالضغط على درس يفتح نصه وأمثلته من المصحف.
 */
class TajweedLessonsActivity : SimpleBase() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_study)
        BottomNav.attach(this, BottomNav.SECTIONS)

        val id = intent.getStringExtra(EXTRA_LESSON)
        if (id != null) showLesson(id) else showList()
    }

    private fun showList() {
        findViewById<TextView>(R.id.tvStudyTitle).setText(R.string.tajweed_lessons_title)
        findViewById<TextView>(R.id.tvSampleNote).apply {
            text = getString(R.string.tajweed_lessons_note)
            visibility = View.VISIBLE
        }
        val list = findViewById<LinearLayout>(R.id.listStudy)
        list.removeAllViews()
        val lessons = TajweedLessons.all(this)
        if (lessons.isEmpty()) {
            list.addView(note(getString(R.string.study_empty)))
            return
        }
        for ((i, lesson) in lessons.withIndex()) {
            val card = card(
                TimeFormat.arabic(i + 1) + ". " + lesson.title,
                getString(R.string.tajweed_lesson_examples, TimeFormat.arabic(lesson.examples.size))
            )
            card.setOnClickListener {
                startActivity(
                    Intent(this, TajweedLessonsActivity::class.java)
                        .putExtra(EXTRA_LESSON, lesson.id)
                )
            }
            list.addView(card)
        }
    }

    private fun showLesson(id: String) {
        val lesson = TajweedLessons.byId(this, id)
        if (lesson == null) { showList(); return }
        findViewById<TextView>(R.id.tvStudyTitle).text = lesson.title
        findViewById<TextView>(R.id.tvSampleNote).visibility = View.GONE
        val list = findViewById<LinearLayout>(R.id.listStudy)
        list.removeAllViews()

        val body = TextView(this)
        body.text = lesson.body
        body.textSize = 17f
        body.setLineSpacing(dp(8).toFloat(), 1f)
        body.setTextColor(getColor(R.color.tezhip_ink))
        val bodyBox = LinearLayout(this)
        bodyBox.orientation = LinearLayout.VERTICAL
        bodyBox.setBackgroundResource(R.drawable.bg_section_tile)
        bodyBox.setPadding(dp(14), dp(12), dp(14), dp(12))
        bodyBox.addView(body)
        list.addView(bodyBox)

        if (lesson.examples.isNotEmpty()) {
            val head = TextView(this)
            head.text = getString(R.string.tajweed_examples_head)
            head.textSize = 13f
            head.setTypeface(head.typeface, android.graphics.Typeface.BOLD)
            head.setTextColor(getColor(R.color.nadi_text_secondary))
            head.setPadding(0, dp(14), 0, 0)
            list.addView(head)
        }
        for ((ref, text) in lesson.examples) {
            val box = LinearLayout(this)
            box.orientation = LinearLayout.VERTICAL
            box.setBackgroundResource(R.drawable.bg_section_tile)
            box.setPadding(dp(14), dp(12), dp(14), dp(12))
            val tv = TextView(this)
            tv.text = text
            tv.textSize = 22f
            tv.setTypeface(android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL))
            tv.setTextColor(getColor(R.color.tezhip_ink))
            val r = TextView(this)
            r.text = ref
            r.textSize = 11f
            r.setTextColor(getColor(R.color.nadi_text_secondary))
            r.setPadding(0, dp(6), 0, 0)
            box.addView(tv)
            box.addView(r)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(8)
            list.addView(box, lp)
        }

        val back = note(getString(R.string.tajweed_back))
        back.isClickable = true
        back.setOnClickListener { finish() }
        list.addView(back)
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

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_LESSON = "lesson_id"
    }
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
