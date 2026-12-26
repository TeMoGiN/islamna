package com.temoogin.nadi

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * المصادر: where every bundled text, sound and font came from, and what its
 * licence allows. Its own screen, reached from the المزيد drawer, so the home
 * screen stays short.
 */
class SourcesActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_sources)
        Sources.fill(this, findViewById<LinearLayout>(R.id.colSources))

        val box = findViewById<android.view.View>(R.id.boxBand)
        val title = findViewById<TextView>(R.id.tvTitle)
        box.post {
            val width = (box.parent as? android.view.View)?.width ?: box.width
            if (width <= 0) return@post
            val params = box.layoutParams
            params.height = (width * 0.15f).toInt()
            box.layoutParams = params
            val probe = android.text.TextPaint(title.paint)
            var size = width * 0.052f
            while (size > 8f) {
                probe.textSize = size
                if (probe.measureText(title.text.toString()) <= width * 0.72f) break
                size -= 0.5f
            }
            title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size)
        }
    }

    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }
}
