package com.temoogin.nadi

import android.content.Context
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** عرض نص السعدي والبغوي في شاشة التفسير. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TafsirSaadiTest {

    @Before
    fun setUp() {
        RuntimeEnvironment.getApplication().getSharedPreferences("nadi", Context.MODE_PRIVATE)
            .edit().putInt("accent_theme", 1).commit()
    }

    private fun clickText(root: View, label: String): Boolean {
        if (root is TextView && root.text?.toString()?.trim() == label) {
            return root.performClick()
        }
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) if (clickText(root.getChildAt(i), label)) return true
        }
        return false
    }

    @Test
    fun saadi() {
        val ctx = RuntimeEnvironment.getApplication()
        val intent = Intent(ctx, TafsirActivity::class.java)
            .putExtra(TafsirActivity.EXTRA_SURAH, 112)
            .putExtra(TafsirActivity.EXTRA_AYAH, 1)
        ScreenShot.captureWith(TafsirActivity::class.java, intent, "tafsir-saadi") { activity ->
            val ok = clickText(activity.window.decorView, "تفسير السعدي")
            println("CLICKED_SAADI=$ok")
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
        }
    }

    @Test
    fun baghawy() {
        val ctx = RuntimeEnvironment.getApplication()
        val intent = Intent(ctx, TafsirActivity::class.java)
            .putExtra(TafsirActivity.EXTRA_SURAH, 112)
            .putExtra(TafsirActivity.EXTRA_AYAH, 1)
        ScreenShot.captureWith(TafsirActivity::class.java, intent, "tafsir-baghawy") { activity ->
            val ok = clickText(activity.window.decorView, "تفسير البغوي")
            println("CLICKED_BAGHAWY=$ok")
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
        }
    }
}
