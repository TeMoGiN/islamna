package com.temoogin.nadi

import android.content.Context
import org.json.JSONObject

/**
 * القصص: قصص الأنبياء والسير, read from assets/qasas.json.
 *
 * A lesson is text only — no verses inside the body; the verse frame and the tafsir
 * it rests on sit in `refs` at the foot of the lesson. The reading minutes are never
 * typed: they are the lesson's own word count divided by the reading speed in the
 * same file, so a lesson can never claim a time its words do not fill.
 */
object Qasas {

    data class Lesson(
        val n: Int,
        val title: String,
        val words: Int,
        val body: List<String>,
        val refs: String
    )

    data class Story(val id: String, val title: String, val lessons: List<Lesson>)

    data class Book(val wordsPerMinute: Int, val stories: List<Story>)

    fun book(context: Context): Book {
        val text = context.assets.open("qasas.json").bufferedReader().use { it.readText() }
        val root = JSONObject(text)
        val wpm = root.optInt("readingWordsPerMinute", 150).coerceAtLeast(1)
        val arr = root.getJSONArray("stories")
        val stories = ArrayList<Story>(arr.length())
        for (i in 0 until arr.length()) {
            val s = arr.getJSONObject(i)
            val la = s.getJSONArray("lessons")
            val lessons = ArrayList<Lesson>(la.length())
            for (j in 0 until la.length()) {
                val l = la.getJSONObject(j)
                val body = l.getJSONArray("body")
                val paras = ArrayList<String>(body.length())
                for (k in 0 until body.length()) paras.add(body.getString(k))
                lessons.add(
                    Lesson(
                        l.optInt("n", j + 1),
                        l.getString("title"),
                        l.optInt("words", 0),
                        paras,
                        l.optString("refs", "")
                    )
                )
            }
            stories.add(Story(s.getString("id"), s.getString("title"), lessons))
        }
        return Book(wpm, stories)
    }

    /** Minutes for a word count at the book's own reading speed, rounded up. */
    fun minutes(words: Int, wordsPerMinute: Int): Int {
        if (words <= 0) return 0
        return (words + wordsPerMinute - 1) / wordsPerMinute
    }

    fun totalWords(story: Story): Int = story.lessons.sumOf { it.words }

    /** «دقيقة» · «دقيقتان» · «٥ دقائق» · «١١ دقيقة», with Arabic-Indic digits. */
    fun minutesLabel(minutes: Int): String = when {
        minutes <= 0 -> "أقل من دقيقة"
        minutes == 1 -> "دقيقة"
        minutes == 2 -> "دقيقتان"
        minutes in 3..10 -> TimeFormat.arabic(minutes) + " دقائق"
        else -> TimeFormat.arabic(minutes) + " دقيقة"
    }

    /** «٣ دروس» · «درس واحد» · «١٢ درسًا». */
    fun lessonsLabel(count: Int): String = when {
        count <= 0 -> "لا دروس بعد"
        count == 1 -> "درس واحد"
        count == 2 -> "درسان"
        count in 3..10 -> TimeFormat.arabic(count) + " دروس"
        else -> TimeFormat.arabic(count) + " درسًا"
    }
}
