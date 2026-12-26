package com.temoogin.nadi

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatActivity
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

/**
 * The five selection dialogs as they are drawn now, over the screen they belong to.
 * Same phone metrics as every other render: 411x891dp, xxhdpi, ar-rEG.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DialogStyleRenderTest {

    private fun shoot(activity: Activity, name: String) {
        val dialog = ShadowDialog.getLatestDialog()
        assertNotNull("no dialog for $name", dialog)
        val d = activity.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        val root = activity.window.decorView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val decor = dialog!!.window!!.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec((w * 0.92f).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST)
        )
        val dw = decor.measuredWidth
        val dh = decor.measuredHeight
        decor.layout(0, 0, dw, dh)

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(ScreenShot.DAY_PAPER)
        root.draw(c)
        c.drawColor(0x8A000000.toInt())
        c.save()
        c.translate(((w - dw) / 2f), ((h - dh) / 2f))
        decor.draw(c)
        c.restore()
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name dialog=${dw}x$dh screen=${w}x$h")
        runCatching { dialog.dismiss() }
    }

    private fun settings(): AppCompatActivity {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(false)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        return Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
    }

    @Test
    fun accent() {
        val a = settings()
        NadiDialog.choice(
            a,
            a.getString(R.string.accent_title),
            listOf(
                a.getString(R.string.accent_green),
                a.getString(R.string.accent_teal),
                a.getString(R.string.accent_gold)
            ),
            Prefs(a).accent()
        ) { }
        shoot(a, "dlg-1-accent")
        a.finish()
    }

    @Test
    fun city() {
        val a = settings()
        CityPicker.open(a, Prefs(a)) { }
        shoot(a, "dlg-2-city")
        a.finish()
    }

    @Test
    fun method() {
        val a = settings()
        SettingsDialogs.method(a, Prefs(a)) { }
        shoot(a, "dlg-3-method")
        a.finish()
    }

    @Test
    fun adjust() {
        val a = settings()
        SettingsDialogs.adjust(a, Prefs(a)) { }
        shoot(a, "dlg-4-adjust")
        a.finish()
    }

    @Test
    fun sound() {
        val a = settings()
        SettingsDialogs.sound(a, Prefs(a)) { }
        shoot(a, "dlg-5-sound")
        a.finish()
    }

    /** A converted chooser: the writing style, through the shared component. */
    @Test
    fun script() {
        val a = settings()
        SettingsDialogs.script(a, Prefs(a)) { }
        shoot(a, "dlg-8-script")
        a.finish()
    }

    /** A long title and long rows in RTL: nothing may be cut off. */
    @Test
    fun longLabels() {
        val a = settings()
        NadiDialog.choice(
            a,
            "طريقة الحساب المستخدمة في تحديد أوقات الصلاة لهذا البلد وكل البلدان المجاورة",
            listOf(
                "الهيئة المصرية العامة للمساحة — الطريقة الرسمية في مصر والسودان",
                "أم القرى — طريقة المملكة العربية السعودية الرسمية",
                "رابطة العالم الإسلامي — الأكثر استخدامًا في أوروبا وأمريكا الشمالية"
            ),
            1
        ) { }
        shoot(a, "dlg-6-long-labels")
        a.finish()
    }
}

/** The same component in the night colourway. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DialogStyleNightRenderTest {

    @Test
    fun methodAtNight() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setDark(true)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        val a = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        NadiDialog.choice(
            a,
            a.getString(R.string.accent_title),
            listOf(
                a.getString(R.string.accent_green),
                a.getString(R.string.accent_teal),
                a.getString(R.string.accent_gold)
            ),
            Prefs(a).accent()
        ) { }
        val dialog = ShadowDialog.getLatestDialog()
        assertNotNull("no night dialog", dialog)
        val d = a.resources.displayMetrics.density
        val w = (411 * d).toInt()
        val h = (891 * d).toInt()
        val root = a.window.decorView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        val decor = dialog!!.window!!.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec((w * 0.92f).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST)
        )
        decor.layout(0, 0, decor.measuredWidth, decor.measuredHeight)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(ScreenShot.NIGHT_PAPER)
        root.draw(c)
        c.drawColor(0x8A000000.toInt())
        c.save()
        c.translate((w - decor.measuredWidth) / 2f, (h - decor.measuredHeight) / 2f)
        decor.draw(c)
        c.restore()
        File("/tmp/render-test").apply { mkdirs() }.resolve("dlg-7-night.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT dlg-7-night ${decor.measuredWidth}x${decor.measuredHeight}")
        a.finish()
    }
}
