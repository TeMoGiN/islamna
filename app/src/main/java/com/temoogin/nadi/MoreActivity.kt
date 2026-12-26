package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity

/**
 * المزيد: the side drawer. It carries الإعدادات only — everything that used to open from
 * here (عن التطبيق، المصادر، الخطوط، التحديث، متابعة القراءة، الوضع الميسّر، ألوان التطبيق)
 * is a row inside الإعدادات now, so each one still has exactly one door.
 */
class MoreActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_more)

        findViewById<View>(R.id.scrim).setOnClickListener { close() }
        findViewById<View>(R.id.btnCloseMore).setOnClickListener { close() }
        findViewById<View>(R.id.rowSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
            close()
        }
    }

    override fun onResume() {
        super.onResume()
        Accent.check(this)
        // Coming back from Android's install-permission screen: carry on by itself.
        UpdateFeature.resume(this)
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
