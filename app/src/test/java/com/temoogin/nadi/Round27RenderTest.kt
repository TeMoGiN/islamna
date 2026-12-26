package com.temoogin.nadi

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlertDialog
import java.io.File
import java.io.FileOutputStream

/**
 * patch27: رمضان، أذكاري، وصورة مشاركة الآية. Renders the new screens in both modes and
 * prints the numbers a picture cannot: clipped lines, the calculator's answer after
 * Arabic-Indic digits are typed, and the size of the generated share image.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Round27RenderTest {

    private val app get() = RuntimeEnvironment.getApplication()
    private val out = File("/tmp/render-test")

    @Before
    fun setUp() {
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis())
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putBoolean("simple_mode", false)
            .putInt("accent_theme", 0)
            .commit()
    }

    // ---- رمضان ----

    @Test fun ramadanDay() = ramadan("day", false, false)
    @Test fun ramadanDayEnd() = ramadan("day-end", false, true)
    @Test fun ramadanNight() = ramadan("night", true, false)
    @Test fun ramadanNightEnd() = ramadan("night-end", true, true)

    private fun ramadan(tag: String, night: Boolean, end: Boolean) {
        ScreenShot.capture(RamadanActivity::class.java, "r27-ramadan-$tag", night = night) { a ->
            if (end) scrollEnd(a)
            dump(a, "ramadan-$tag")
        }
    }

    /** The three calculators, fed Arabic-Indic digits: what comes out? */
    @Test
    fun ramadanCalculators() {
        ScreenShot.capture(RamadanActivity::class.java, "r27-ramadan-calc") { a ->
            val inputs = ArrayList<EditText>()
            walk(a.window.decorView) { if (it is EditText) inputs.add(it) }
            println("CALC inputs=${inputs.size}")
            inputs.forEachIndexed { i, e ->
                e.setText(if (i % 2 == 0) "١٢٣٤" else "٥")
                println("CALC input[$i] hint=[${e.hint}] now=[${e.text}]")
            }
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            val results = ArrayList<String>()
            walk(a.window.decorView) { v ->
                if (v is TextView && v !is EditText) {
                    val t = v.text?.toString() ?: ""
                    if (t.contains("ج.م") || t.contains("جنيه") || t.contains("زكاة") || t.contains("فطرة") || t.contains("كفارة"))
                        results.add(t)
                }
            }
            results.forEach { println("CALC result=[$it]") }
            dump(a, "ramadan-calc")
        }
    }


    /** جدول الشهر opened up: the whole month in one column, and its end above the bar. */
    @Test fun ramadanTableDay() = table("day", false, false)
    @Test fun ramadanTableEndDay() = table("day-end", false, true)
    @Test fun ramadanTableNight() = table("night", true, false)
    @Test fun ramadanTableEndNight() = table("night-end", true, true)

    private fun table(tag: String, night: Boolean, end: Boolean) {
        ScreenShot.capture(RamadanActivity::class.java, "r27-table-$tag", night = night) { a ->
            var head: View? = null
            walk(a.window.decorView) { v ->
                if (head == null && v is TextView && v.text?.toString() == a.getString(R.string.ramadan_table_open)) head = v
            }
            println("TABLE head=${head != null}")
            head?.performClick()
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            val sv = find(a.window.decorView) { it is ScrollView } as? ScrollView
            if (sv != null) {
                if (end) {
                    val child = sv.getChildAt(0)
                    sv.scrollTo(0, maxOf(0, child.height - (sv.height - sv.paddingTop - sv.paddingBottom)))
                } else if (head != null) {
                    val loc = IntArray(2); head!!.getLocationInWindow(loc)
                    sv.scrollTo(0, maxOf(0, loc[1] - 200))
                }
                println("TABLE scroll=${sv.scrollY} childH=${sv.getChildAt(0).height} viewH=${sv.height}")
            }
            dump(a, "table-$tag")
        }
    }


    /** The last row of the month table, sitting above the bar. */
    @Test fun ramadanTableLastDay() = tableLast("day", false)
    @Test fun ramadanTableLastNight() = tableLast("night", true)

    private fun tableLast(tag: String, night: Boolean) {
        ScreenShot.capture(RamadanActivity::class.java, "r27-tablelast-$tag", night = night) { a ->
            var head: View? = null
            walk(a.window.decorView) { v ->
                if (head == null && v is TextView && v.text?.toString() == a.getString(R.string.ramadan_table_open)) head = v
            }
            head?.performClick()
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            val sv = find(a.window.decorView) { it is ScrollView } as? ScrollView ?: return@capture
            val root = sv.getChildAt(0)
            val parent = head?.parent as? ViewGroup
            val idx = parent?.indexOfChild(head) ?: -1
            val body = if (idx >= 0) parent!!.getChildAt(idx + 1) else null
            var y = 0
            var v: View? = body
            while (v != null && v !== root) { y += v.top; v = v.parent as? View }
            y += body?.height ?: 0
            val target = maxOf(0, y - sv.height + 230)
            sv.scrollTo(0, target)
            println("TABLELAST scroll=$target bodyH=${body?.height} bodyLines=${(body as? TextView)?.layout?.lineCount} svH=${sv.height}")
            dump(a, "tablelast-$tag")
        }
    }

    // ---- أذكاري ----

    @Test fun customEmptyDay() = customEmpty("day", false)
    @Test fun customEmptyNight() = customEmpty("night", true)

    private fun customEmpty(tag: String, night: Boolean) {
        clearCustom()
        ScreenShot.capture(CustomAdhkarActivity::class.java, "r27-custom-empty-$tag", night = night) { a ->
            dump(a, "custom-empty-$tag")
        }
    }

    @Test fun customFilledDay() = customFilled("day", false)
    @Test fun customFilledNight() = customFilled("night", true)

    private fun customFilled(tag: String, night: Boolean) {
        seedCustom()
        ScreenShot.capture(CustomAdhkarActivity::class.java, "r27-custom-filled-$tag", night = night) { a ->
            dump(a, "custom-filled-$tag")
        }
    }

    /** The delete confirmation, captured from the dialog window itself. */
    @Test
    fun customDeleteDialog() {
        seedCustom()
        ScreenShot.capture(CustomAdhkarActivity::class.java, "r27-custom-before-delete") { a ->
            var clicked = false
            walk(a.window.decorView) { v ->
                if (!clicked && v is TextView && v.text?.toString() == a.getString(R.string.custom_delete)) {
                    clicked = true
                    v.performClick()
                }
            }
            println("DELETE clicked=$clicked")
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            val d = ShadowAlertDialog.getLatestAlertDialog()
            println("DELETE dialog=${d != null}")
            if (d != null) captureWindow(d, "r27-custom-delete-dialog")
        }
    }

    /** The counter screen opened from أذكاري. */
    @Test fun customCounterDay() = customCounter("day", false)
    @Test fun customCounterNight() = customCounter("night", true)

    private fun customCounter(tag: String, night: Boolean) {
        seedCustom()
        val intent = android.content.Intent(app, AdhkarActivity::class.java)
            .putExtra(AdhkarActivity.EXTRA_KIND, Adhkar.KIND_CUSTOM)
        ScreenShot.captureWith(AdhkarActivity::class.java, intent, "r27-custom-counter-$tag", night = night) { a ->
            dump(a, "custom-counter-$tag")
        }
    }

    // ---- مشاركة الآية ----

    @Test
    fun shareImage() {
        val a = ScreenShot.launch(MainActivity::class.java)
        runCatching { ShareVerse.share(a, 1, 1) }
        val dir = File(a.cacheDir, "shared")
        val f = dir.listFiles()?.firstOrNull()
        println("SHARE file=${f?.absolutePath} size=${f?.length()}")
        if (f != null) {
            val img = android.graphics.BitmapFactory.decodeFile(f.absolutePath)
            println("SHARE bitmap=${img?.width}x${img?.height}")
            if (img != null) {
                out.mkdirs()
                FileOutputStream(File(out, "r27-share-1080.png")).use {
                    img.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
    }

    // ---- helpers ----

    private fun clearCustom() {
        val n = CustomAdhkar.items(app).size
        for (i in n - 1 downTo 0) CustomAdhkar.remove(app, i)
    }

    private fun seedCustom() {
        clearCustom()
        CustomAdhkar.add(app, "سبحان الله وبحمده، سبحان الله العظيم.", 33)
        CustomAdhkar.add(
            app,
            "اللهم إنك عفوٌّ تحب العفو فاعفُ عني، واغفر لي ذنبي كله، دقه وجله، وأوله وآخره، " +
                "وسره وعلانيته، واجعلني من عبادك الصالحين الذين لا خوف عليهم ولا هم يحزنون.",
            100
        )
    }

    private fun scrollEnd(a: Activity) {
        val sv = find(a.window.decorView) { it is ScrollView } as? ScrollView ?: return
        val child = sv.getChildAt(0)
        val max = maxOf(0, child.height - (sv.height - sv.paddingTop - sv.paddingBottom))
        sv.scrollTo(0, max)
        println("SCROLL ${a.javaClass.simpleName} max=$max childH=${child.height} viewH=${sv.height}")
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

    private fun captureWindow(d: android.app.AlertDialog, name: String) {
        val root = d.window?.decorView ?: return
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
