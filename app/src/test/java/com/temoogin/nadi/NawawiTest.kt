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

/** الأربعون النووية: القايمة، ثم حديث مفتوح (النص + الشرح). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NawawiTest {

    @Before
    fun setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("nadi", Context.MODE_PRIVATE)
            .edit().putInt("accent_theme", 1).commit()
    }

    @Test
    fun list() {
        val items = Nawawi.items(RuntimeEnvironment.getApplication())
        println("HADITHS=${items.size}")
        println("EMPTY_TEXT=" + items.count { it.text.isBlank() })
        println("EMPTY_SHARH=" + items.count { it.sharh.isBlank() })
        println("MIN_TEXT=" + (items.minOf { it.text.length }))
        ScreenShot.capture(NawawiActivity::class.java, "nawawi-list")
    }

    private fun open(n: Int, name: String) {
        val ctx = RuntimeEnvironment.getApplication()
        val intent = Intent(ctx, NawawiActivity::class.java)
            .putExtra(NawawiActivity.EXTRA_NUMBER, n)
        ScreenShot.captureWith(NawawiActivity::class.java, intent, name)
    }

    @Test
    fun first() = open(1, "nawawi-1")

    @Test
    fun last() = open(42, "nawawi-42")
}
