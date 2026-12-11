package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File

/**
 * One surah, ayah by ayah, in a single TextView.
 *
 * Deliberately the simplest thing that can work: one TextView inside a
 * ScrollView, no list, no adapter, no custom view. The surah's text is built
 * once as one string, and the ayah starts are remembered as character offsets so
 * the bookmark can still follow the reading.
 *
 * Every failure is caught and shown on the screen, with a share button that
 * hands back the exact error, because the phone is the only place this can be
 * observed.
 */
class ReaderActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var scroll: ScrollView
    private lateinit var body: TextView
    private var surahNumber = 1
    private var ayahStarts: IntArray = IntArray(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reader)
        prefs = Prefs(this)
        scroll = findViewById(R.id.scrollReader)
        body = findViewById(R.id.tvAyahs)
        // The same Quran typeface as the page view, so both modes match.
        androidx.core.content.res.ResourcesCompat.getFont(this, R.font.amiri_quran)
            ?.let { body.typeface = it }

        surahNumber = intent.getIntExtra(EXTRA_SURAH, 1)

        try {
            open()
        } catch (t: Throwable) {
            showError(t)
        }
    }

    private fun open() {
        val info = Quran.index(this).firstOrNull { it.number == surahNumber }
        findViewById<TextView>(R.id.tvSurahTitle).text = info?.name ?: ""
        styleBand()

        findViewById<TextView>(R.id.btnFontUp).setOnClickListener {
            prefs.setFontStep(prefs.fontStep() + 1)
            recreate()
        }
        findViewById<TextView>(R.id.btnFontDown).setOnClickListener {
            prefs.setFontStep(prefs.fontStep() - 1)
            recreate()
        }

        val ayahs = Quran.ayahs(this, surahNumber)
            ?: throw IllegalStateException("asset read failed: " + (Quran.lastError ?: "unknown"))

        // One string for the whole surah, with each ayah's start offset kept.
        // The ayah number sits in the same rosette the page view uses, so both
        // modes mark a verse the same way.
        val builder = android.text.SpannableStringBuilder()
        ayahStarts = IntArray(ayahs.size)
        val narrow = androidx.core.content.ContextCompat.getDrawable(this, R.drawable.tezhip_rosette)
        val wide = androidx.core.content.ContextCompat.getDrawable(this, R.drawable.tezhip_rosette_wide)
        val ink = androidx.core.content.ContextCompat.getColor(this, R.color.tezhip_ink)
        ayahs.forEachIndexed { index, text ->
            ayahStarts[index] = builder.length
            builder.append(text)
            builder.append("  ")
            val number = arabic(index + 1)
            val start = builder.length
            builder.append(number)
            val source = if (number.length >= 3) wide else narrow
            if (source != null) {
                builder.setSpan(
                    AyahSpan(
                        source.constantState!!.newDrawable().mutate(),
                        number, ink, number.length
                    ),
                    start, builder.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            builder.append("  ")
            if (index != ayahs.lastIndex) builder.append("\n\n")
        }

        val bismillah = if (Quran.hasBasmalah(surahNumber)) {
            "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ\n\n"
        } else {
            ""
        }
        body.textSize = 21f + prefs.fontStep() * 2.5f
        val full = android.text.SpannableStringBuilder(bismillah)
        full.append(builder)
        // The basmalah is its own centred line, the same as in the adhkar and the
        // mushaf; the ayahs below keep the reader's own alignment.
        Basmalah.centre(full, 0, bismillah.indexOf('\n').coerceAtLeast(0))
        body.text = full

        restorePosition()

        scroll.setOnScrollChangeListener { _, _, top, _, _ ->
            val ayah = ayahAt(top)
            if (ayah > 0) prefs.setLastPosition(surahNumber, ayah)
        }
    }

    /** The band keeps its drawn proportions and its title fits inside it. */
    private fun styleBand() {
        val box = findViewById<android.view.View>(R.id.boxBand)
        val title = findViewById<TextView>(R.id.tvSurahTitle)
        box.post {
            val width = (box.parent as? android.view.View)?.width ?: box.width
            if (width <= 0) return@post
            val params = box.layoutParams
            params.height = (width * 0.15f).toInt()
            box.layoutParams = params
            val probe = android.text.TextPaint(title.paint)
            var size = width * 0.052f
            val maxWidth = width * 0.72f
            while (size > 8f) {
                probe.textSize = size
                if (probe.measureText(title.text.toString()) <= maxWidth) break
                size -= 0.5f
            }
            title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size)
        }
    }

    private fun restorePosition() {
        val last = prefs.lastPosition() ?: return
        if (last.first != surahNumber) return
        val index = (last.second - 1).coerceIn(0, ayahStarts.lastIndex.coerceAtLeast(0))
        if (ayahStarts.isEmpty()) return
        scroll.post {
            val layout = body.layout ?: return@post
            val line = layout.getLineForOffset(ayahStarts[index])
            scroll.scrollTo(0, (layout.getLineTop(line) - dp(6)).coerceAtLeast(0))
        }
    }

    /** Which ayah sits at the top of the viewport, from the character offset there. */
    private fun ayahAt(y: Int): Int {
        val layout = body.layout ?: return 0
        val line = layout.getLineForVertical(y.coerceAtLeast(0))
        val offset = layout.getLineStart(line)
        var result = 1
        for (i in ayahStarts.indices) {
            if (ayahStarts[i] <= offset) result = i + 1 else break
        }
        return result
    }

    private fun showError(t: Throwable) {
        val trace = buildString {
            val version = try {
                packageManager.getPackageInfo(packageName, 0).versionName
            } catch (e: Throwable) {
                "?"
            }
            append(getString(R.string.app_name)).append(' ').append(version).append(" · surah ").append(surahNumber).append("\n")
            append(t.javaClass.name).append(": ").append(t.message).append("\n\n")
            for (line in t.stackTrace.take(20)) append(line.toString()).append("\n")
        }
        body.textSize = 14f
        body.text = getString(R.string.quran_error) + "\n\n" + trace

        val button = findViewById<android.view.View>(R.id.btnShareTrace)
        button.visibility = android.view.View.VISIBLE
        button.setOnClickListener {
            try {
                val dir = getExternalFilesDir(null) ?: filesDir
                val file = File(dir, "nadi-quran-error.txt")
                file.writeText(trace)
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, trace)
                    putExtra(Intent.EXTRA_STREAM, android.net.Uri.fromFile(file))
                }
                startActivity(Intent.createChooser(share, getString(R.string.share_trace)))
            } catch (inner: Throwable) {
                // the text is already on screen, which is the important part
            }
        }
    }

    private fun arabic(n: Int): String = TimeFormat.arabic(n)

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_SURAH = "surah"
    }
}
