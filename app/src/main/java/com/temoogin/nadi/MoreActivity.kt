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
        findViewById<View>(R.id.rowUpdate).setOnClickListener { UpdateCheck.run(this) }
        findViewById<View>(R.id.rowSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
            close()
        }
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
