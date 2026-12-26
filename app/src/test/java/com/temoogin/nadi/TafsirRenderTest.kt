package com.temoogin.nadi

import android.app.Activity
import android.content.Context
import android.os.SystemClock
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
import org.robolectric.shadows.ShadowLooper

/** patch31: the four tafsir editions, the sources screen, and the database unpack. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TafsirRenderTest {

    private val app get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis())
        app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
            .putBoolean("simple_mode", false).putInt("accent_theme", 0).commit()
    }

    /** Unpack the shipped database and read one passage from each edition. */
    @Test
    fun dbUnpack() {
        val t0 = System.currentTimeMillis()
        val db = TafsirDb.ensure(app)
        val unpacked = app.getDatabasePath("tafsir.db")
        println("DB open=${db != null} openMs=${System.currentTimeMillis() - t0} file=${unpacked.absolutePath} size=${unpacked.length()}")
        if (db != null) {
            val c = db.rawQuery("select count(*) from tafsir_passage", null)
            c.use { if (it.moveToFirst()) println("DB passages=${it.getInt(0)}") }
            val e = db.rawQuery("select count(distinct name) from tafsir_passage", null)
            e.use { if (it.moveToFirst()) println("DB editions=${it.getInt(0)}") }
        }
        for (name in TafsirDb.names) {
            val p = TafsirDb.passage(app, 1, 1, name)
            println("DB [$name] from=${p?.from} to=${p?.to} len=${p?.text?.length} head=${p?.text?.take(60)}")
        }
        // a passage that covers more than one verse
        val multi = TafsirDb.passage(app, 2, 1, TafsirDb.names[0])
        println("DB multi 2:1 from=${multi?.from} to=${multi?.to}")
    }

    @Test fun moyassarDay() = tafsir(TafsirDb.names[0], "moyassar-day", false)
    @Test fun moyassarNight() = tafsir(TafsirDb.names[0], "moyassar-night", true)
    @Test fun saadiDay() = tafsir(TafsirDb.names[1], "saadi-day", false)
    @Test fun saadiNight() = tafsir(TafsirDb.names[1], "saadi-night", true)
    @Test fun baghawyDay() = tafsir(TafsirDb.names[2], "baghawy-day", false)
    @Test fun baghawyNight() = tafsir(TafsirDb.names[2], "baghawy-night", true)
    @Test fun mukhtasarDay() = tafsir(TafsirDb.names[3], "mukhtasar-day", false)
    @Test fun mukhtasarNight() = tafsir(TafsirDb.names[3], "mukhtasar-night", true)

    @Test fun sourcesDay() { ScreenShot.capture(SourcesActivity::class.java, "r31-sources-day") { dump(it, "sources") } }
    @Test fun sourcesNight() { ScreenShot.capture(SourcesActivity::class.java, "r31-sources-night", night = true) { dump(it, "sources-night") } }

    private fun tafsir(edition: String, tag: String, night: Boolean) {
        val intent = android.content.Intent(app, TafsirActivity::class.java)
            .putExtra(TafsirActivity.EXTRA_SURAH, 2)
            .putExtra(TafsirActivity.EXTRA_AYAH, 255)
        ScreenShot.captureWith(TafsirActivity::class.java, intent, "r31-tafsir-$tag", night = night) { a ->
            // the first open unpacks the database off the UI thread
            var waited = 0
            var body = findBody(a)
            while ((body == null || body.text.isEmpty()) && waited < 60) {
                Thread.sleep(100); ShadowLooper.idleMainLooper(); waited += 100
                body = findBody(a)
            }
            println("TAFSIR [$tag] waited=${waited}ms bodyLen=${body?.text?.length}")
            if (edition != TafsirDb.names[0]) {
                var chip: View? = null
                walk(a.window.decorView) { v ->
                    if (chip == null && v is TextView && v.text?.toString() == edition) chip = v
                }
                println("TAFSIR [$tag] chip=${chip != null}")
                chip?.performClick()
                waited = 0
                var b2 = findBody(a)
                while ((b2 == null || b2.text.isEmpty()) && waited < 40) {
                    Thread.sleep(100); ShadowLooper.idleMainLooper(); waited += 100
                    b2 = findBody(a)
                }
                println("TAFSIR [$tag] switched waited=${waited}ms bodyLen=${b2?.text?.length} head=${b2?.text?.take(50)}")
            }
            dump(a, tag)
        }
    }

    private fun findBody(a: Activity): TextView? = a.findViewById(R.id.tvTafsirBody)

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
