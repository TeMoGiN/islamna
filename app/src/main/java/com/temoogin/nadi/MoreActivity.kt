package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity

/** المزيد: the side drawer holding الإعدادات, المصادر and نبذة عننا. */
class MoreActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_more)

        findViewById<View>(R.id.scrim).setOnClickListener { close() }
        findViewById<View>(R.id.btnCloseMore).setOnClickListener { close() }
        findViewById<View>(R.id.rowAbout).setOnClickListener { openAbout() }
        findViewById<View>(R.id.rowQibla).setOnClickListener {
            startActivity(android.content.Intent(this, QiblaActivity::class.java))
            close()
        }
        findViewById<View>(R.id.rowWird).setOnClickListener {
            startActivity(android.content.Intent(this, WirdActivity::class.java))
            close()
        }
        findViewById<View>(R.id.rowFonts).setOnClickListener {
            startActivity(android.content.Intent(this, FontsActivity::class.java))
        }

        val resume = findViewById<android.widget.TextView>(R.id.rowResume)
        val mark = Prefs(this).bookmark()
        if (mark != null) {
            val name = Quran.index(this).firstOrNull { it.number == mark.first }?.name ?: ""
            val digits = StringBuilder()
            for (c in mark.second.toString()) digits.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
            resume.text = getString(R.string.resume_title) + " · " +
                getString(R.string.resume_line, name, digits.toString())
            resume.visibility = View.VISIBLE
            resume.setOnClickListener {
                val intent = Intent(this, MushafActivity::class.java)
                intent.putExtra(
                    MushafActivity.EXTRA_PAGE,
                    Mushaf.pageOf(this, mark.first, mark.second)
                )
                startActivity(intent)
                close()
            }
        }
        findViewById<View>(R.id.rowSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
            close()
        }
        findViewById<View>(R.id.rowUpdate).setOnClickListener { UpdateCheck.run(this) }
        findViewById<View>(R.id.rowSources).setOnClickListener {
            startActivity(Intent(this, SourcesActivity::class.java))
            close()
        }
    }

    override fun onResume() {
        super.onResume()
        // Coming back from Android's install-permission screen: carry on by itself.
        UpdateCheck.resume(this)
    }

    private fun openAbout() {
        startActivity(Intent(this, AboutActivity::class.java))
        close()
    }

    private fun close() {
        finish()
        overridePendingTransition(0, android.R.anim.fade_out)
    }

    companion object {
        fun open(from: AppCompatActivity) {
            from.startActivity(Intent(from, MoreActivity::class.java))
            from.overridePendingTransition(android.R.anim.fade_in, 0)
        }
    }
}
