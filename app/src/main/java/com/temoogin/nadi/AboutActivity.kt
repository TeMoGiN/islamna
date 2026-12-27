package com.temoogin.nadi

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * نبذة عننا: a dedication, a credit and the installed version, centred inside
 * the frame. No links and no boilerplate.
 */
class AboutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_about)

        // The version comes from the installed package, never from a constant, so
        // it cannot drift from the file he installed.
        val version = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName
        }.getOrNull()
        if (!version.isNullOrEmpty()) {
            findViewById<TextView>(R.id.tvVersion).text =
                getString(R.string.about_version, version)
        }

        // The last update attempt, when it did not go through: the reason he can read
        // instead of guessing why nothing happened.
        Prefs(this).updateLastError()?.takeIf { it.isNotBlank() }?.let { reason ->
            findViewById<TextView>(R.id.tvUpdateNote).apply {
                visibility = android.view.View.VISIBLE
                text = getString(R.string.update_last_error_label) + ": " + reason
            }
        }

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
