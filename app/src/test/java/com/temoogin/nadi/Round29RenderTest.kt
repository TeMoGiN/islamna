package com.temoogin.nadi

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.TextView
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** patch29: the adhkar doors on الأقسام, the cleaned home, and the three adhkar kinds. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Round29RenderTest {

    private val app get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis())
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putBoolean("simple_mode", false).putInt("accent_theme", 0).commit()
    }

    @Test fun homeDay() = shot(MainActivity::class.java, null, "home-day", false, false)
    @Test fun homeNight() = shot(MainActivity::class.java, null, "home-night", true, false)
    @Test fun sectionsDay() = shot(SectionsActivity::class.java, null, "sections-day", false, false)
    @Test fun sectionsNight() = shot(SectionsActivity::class.java, null, "sections-night", true, false)
    @Test fun sectionsAdhkarDay() = shot(SectionsActivity::class.java, null, "sections-adhkar-day", false, true)
    @Test fun sectionsAdhkarNight() = shot(SectionsActivity::class.java, null, "sections-adhkar-night", true, true)
    @Test fun sleepDay() = shot(AdhkarActivity::class.java, Adhkar.KIND_SLEEP, "sleep-day", false, false)
    @Test fun sleepNight() = shot(AdhkarActivity::class.java, Adhkar.KIND_SLEEP, "sleep-night", true, false)
    @Test fun wakingDay() = shot(AdhkarActivity::class.java, Adhkar.KIND_WAKING, "waking-day", false, false)
    @Test fun wakingNight() = shot(AdhkarActivity::class.java, Adhkar.KIND_WAKING, "waking-night", true, false)
    @Test fun afterPrayerDay() = shot(AdhkarActivity::class.java, Adhkar.KIND_AFTER_PRAYER, "afterprayer-day", false, false)
    @Test fun afterPrayerNight() = shot(AdhkarActivity::class.java, Adhkar.KIND_AFTER_PRAYER, "afterprayer-night", true, false)

    private fun shot(cls: Class<out Activity>, kind: String?, tag: String, night: Boolean, toAdhkar: Boolean) {
        val name = "r29-$tag"
        if (kind != null) {
            val intent = Intent(app, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, kind)
            ScreenShot.captureWith(AdhkarActivity::class.java, intent, name, night = night) { a ->
                if (toAdhkar) scrollToAdhkar(a)
                dump(a, tag)
            }
        } else {
            ScreenShot.capture(cls, name, night = night) { a ->
                if (toAdhkar) scrollToAdhkar(a)
                dump(a, tag)
            }
        }
    }

    /** Scroll the sections list so the adhkar doors are on screen. */
    private fun scrollToAdhkar(a: Activity) {
        val sv = find(a.window.decorView) { it is ScrollView } as? ScrollView ?: return
        var target: View? = null
        walk(a.window.decorView) { v ->
            if (target == null && v is TextView && v.text?.toString() == a.getString(R.string.sleep_adhkar)) target = v
        }
        val root = sv.getChildAt(0)
        var y = 0
        var v: View? = target
        while (v != null && v !== root) { y += v.top; v = v.parent as? View }
        val to = maxOf(0, y - 120)
        sv.scrollTo(0, to)
        println("SCROLL adhkar=$to childH=${root.height} viewH=${sv.height}")
    }

    private fun dump(a: Activity, label: String) {
        var problems = 0
        var texts = 0
        walk(a.window.decorView) { v ->
            if (v is TextView && v.visibility == View.VISIBLE && v.text.isNotEmpty()) {
                texts++
                val l = v.layout
                if (l != null) {
                    val avail = v.height - v.paddingTop - v.paddingBottom
                    val ell = (0 until l.lineCount).sumOf { l.getEllipsisCount(it) }
                    if (l.height > avail + 1 || ell > 0) {
                        problems++
                        println("CLIP [$label] ${v.javaClass.simpleName} need=${l.height} avail=$avail ellipsis=$ell text=[${v.text.toString().take(40)}]")
                    }
                }
            }
        }
        println("CHECK [$label] texts=$texts clipped=$problems")
    }

    private fun walk(v: View, visit: (View) -> Unit) {
        visit(v)
        if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i), visit)
    }

    private fun find(v: View, pred: (View) -> Boolean): View? {
        if (pred(v)) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i), pred)?.let { return it }
        return null
    }
}
