package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * القصص: the story he is in the middle of, then the rest. The counts and the minutes
 * are read from the lesson file; nothing on this screen is typed in by hand.
 */
class QasasActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_qasas)
        BottomNav.attach(this, BottomNav.SECTIONS)

        val book = Qasas.book(this)
        val featured = book.stories.firstOrNull()
        val card = findViewById<View>(R.id.cardFeatured)
        val list = findViewById<LinearLayout>(R.id.listStories)
        list.removeAllViews()

        if (featured == null || featured.lessons.isEmpty()) {
            card.visibility = View.GONE
            return
        }

        val first = featured.lessons.first()
        val minutes = Qasas.minutes(Qasas.totalWords(featured), book.wordsPerMinute)
        findViewById<TextView>(R.id.tvFeaturedTitle).text = featured.title
        findViewById<TextView>(R.id.tvFeaturedMeta).text = getString(
            R.string.qasas_meta,
            Qasas.lessonsLabel(featured.lessons.size),
            Qasas.minutesLabel(minutes)
        )
        findViewById<TextView>(R.id.tvFeaturedStart).text =
            getString(R.string.qasas_start, TimeFormat.arabic(first.n))
        card.setOnClickListener { open(featured.id, first.n) }

        // The rest of the stories: the same door shape, one under the other.
        for (story in book.stories.drop(1)) {
            val tile = LayoutInflater.from(this).inflate(R.layout.row_section_tile, list, false)
            tile.findViewById<TextView>(R.id.tileTitle).text = story.title
            val m = Qasas.minutes(Qasas.totalWords(story), book.wordsPerMinute)
            tile.findViewById<TextView>(R.id.tileSub).text = getString(
                R.string.qasas_meta,
                Qasas.lessonsLabel(story.lessons.size),
                Qasas.minutesLabel(m)
            )
            tile.setOnClickListener { story.lessons.firstOrNull()?.let { open(story.id, it.n) } }
            list.addView(
                tile,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (8 * resources.displayMetrics.density).toInt() }
            )
        }
    }

    private fun open(story: String, lesson: Int) {
        startActivity(
            Intent(this, QasasLessonActivity::class.java)
                .putExtra(QasasLessonActivity.EXTRA_STORY, story)
                .putExtra(QasasLessonActivity.EXTRA_LESSON, lesson)
        )
    }

    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }
}
