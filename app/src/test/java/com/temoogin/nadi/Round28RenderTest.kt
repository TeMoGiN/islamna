package com.temoogin.nadi

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** patch28: المفضلة and the verse action menu. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Round28RenderTest {

    private val app get() = RuntimeEnvironment.getApplication()
    private val out = File("/tmp/render-test")

    @Before
    fun setUp() {
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis())
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putBoolean("simple_mode", false).putInt("accent_theme", 0).commit()
    }

    @Test fun favouritesEmptyDay() = favourites("empty-day", false, false)
    @Test fun favouritesEmptyNight() = favourites("empty-night", true, false)
    @Test fun favouritesFilledDay() = favourites("filled-day", false, true)
    @Test fun favouritesFilledNight() = favourites("filled-night", true, true)

    private fun favourites(tag: String, night: Boolean, filled: Boolean) {
        val now = Favourites.list(app)
        for ((s, a) in now) Favourites.remove(app, s, a)
        if (filled) {
            Favourites.toggle(app, 1, 1)
            Favourites.toggle(app, 2, 255)
            Favourites.toggle(app, 18, 10)
        }
        ScreenShot.capture(FavouritesActivity::class.java, "r28-fav-$tag", night = night) { a ->
            dump(a, "fav-$tag")
        }
    }

    /** The verse action card, captured from the popup window the app opens. */
    @Test fun verseMenu() {
        ScreenShot.capture(MainActivity::class.java, "r28-verse-menu-host") { a ->
            val act = a as AppCompatActivity
            MarkPopup.show(
                act,
                a.window.decorView,
                120f,
                420f,
                listOf(
                    act.getString(R.string.bookmark_put) to {},
                    act.getString(R.string.favourite_add) to {},
                    act.getString(R.string.share_verse_as_image) to {}
                )
            )
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            val wmg = Class.forName("android.view.WindowManagerGlobal").getMethod("getInstance").invoke(null)!!
            val views = wmg.javaClass.getDeclaredField("mViews").apply { isAccessible = true }.get(wmg) as List<*>
            println("MENU windowViews=${views.size}")
            val content = views.filterIsInstance<View>().lastOrNull { it !== a.window.decorView } ?: return@capture
            captureView(content, "r28-verse-menu")
            // what the rows say
            walk(content) { v ->
                if (v is TextView && v.text.isNotEmpty()) println("MENU row=[${v.text}] h=${v.height} need=${v.layout?.height}")
            }
        }
    }

    private fun captureView(root: View, name: String) {
        val dm = app.resources.displayMetrics
        root.measure(
            View.MeasureSpec.makeMeasureSpec((411 * dm.density).toInt(), View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec((891 * dm.density).toInt(), View.MeasureSpec.AT_MOST)
        )
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        val bmp = Bitmap.createBitmap(root.measuredWidth, root.measuredHeight, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFBF4E3.toInt())
        root.draw(c)
        out.mkdirs()
        FileOutputStream(File(out, "$name.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${bmp.width}x${bmp.height}")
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
}
