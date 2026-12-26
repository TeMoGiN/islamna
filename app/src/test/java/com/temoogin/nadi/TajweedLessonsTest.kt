package com.temoogin.nadi

import android.content.Context
import android.content.Intent
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** دروس التجويد: القائمة، ودرس مفتوح بأمثلته. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TajweedLessonsTest {

    @Before
    fun setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("nadi", Context.MODE_PRIVATE)
            .edit().putInt("accent_theme", 1).commit()
    }

    @Test
    fun counts() {
        val ctx = RuntimeEnvironment.getApplication()
        val lessons = TajweedLessons.all(ctx)
        println("LESSONS=" + lessons.size)
        println("LESSON_TITLES=" + lessons.joinToString("|") { it.title })
        println("LESSON_EXAMPLES=" + lessons.sumOf { it.examples.size })
        println("LESSON_EMPTY_BODY=" + lessons.count { it.body.isBlank() })
    }

    @Test
    fun list() {
        ScreenShot.capture(TajweedLessonsActivity::class.java, "tajweed-lessons")
    }

    @Test
    fun noon() {
        val ctx = RuntimeEnvironment.getApplication()
        val intent = Intent(ctx, TajweedLessonsActivity::class.java)
            .putExtra(TajweedLessonsActivity.EXTRA_LESSON, "noon")
        ScreenShot.captureWith(TajweedLessonsActivity::class.java, intent, "tajweed-lesson-noon")
    }
}
