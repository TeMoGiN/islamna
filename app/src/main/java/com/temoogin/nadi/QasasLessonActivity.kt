package com.temoogin.nadi

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * درس واحد: the text as it stands in the lesson file, the minutes its own words fill,
 * and the verse frame at the foot. Text only — no verses inside the body.
 */
class QasasLessonActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_STORY = "story"
        const val EXTRA_LESSON = "lesson"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_qasas_lesson)

        val storyId = intent.getStringExtra(EXTRA_STORY)
        val lessonNumber = intent.getIntExtra(EXTRA_LESSON, 1)
        val book = Qasas.book(this)
        val story = book.stories.firstOrNull { it.id == storyId } ?: return finish()
        val lesson = story.lessons.firstOrNull { it.n == lessonNumber } ?: return finish()

        findViewById<TextView>(R.id.tvLessonTitle).text = lesson.title
        findViewById<TextView>(R.id.tvLessonMeta).text = getString(
            R.string.qasas_lesson_meta,
            TimeFormat.arabic(lesson.n),
            Qasas.minutesLabel(Qasas.minutes(lesson.words, book.wordsPerMinute))
        )
        findViewById<TextView>(R.id.tvLessonBody).text = lesson.body.joinToString("\n\n")
        findViewById<TextView>(R.id.tvLessonRefs).text =
            if (lesson.refs.isBlank()) "" else getString(R.string.qasas_refs, lesson.refs)
    }

    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }
}
