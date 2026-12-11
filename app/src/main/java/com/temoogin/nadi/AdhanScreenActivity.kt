package com.temoogin.nadi

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

/**
 * The adhan as a full screen, shown when the phone is locked or asleep: who is
 * calling, from where, at what time, with a way to stop it and a way in.
 *
 * It asks to be shown over the lock screen and to wake the screen; without those
 * two the system would only show the notification behind the keyguard.
 */
class AdhanScreenActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        setContentView(R.layout.activity_adhan_screen)

        findViewById<TextView>(R.id.tvPrayer).text =
            intent.getStringExtra(EXTRA_NAME).orEmpty()
        findViewById<TextView>(R.id.tvPlace).text =
            intent.getStringExtra(EXTRA_PLACE).orEmpty()
        findViewById<TextView>(R.id.tvTime).text =
            intent.getStringExtra(EXTRA_TIME).orEmpty()

        findViewById<MaterialButton>(R.id.btnStopAdhan).setOnClickListener {
            stopAdhan()
            finish()
        }
        findViewById<MaterialButton>(R.id.btnOpenApp).setOnClickListener {
            stopAdhan()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    /** Dismissed by the back gesture or the system: the adhan stops with it. */
    override fun onDestroy() {
        if (isFinishing) stopAdhan()
        super.onDestroy()
    }

    private fun stopAdhan() {
        try {
            startService(
                Intent(this, AdhanService::class.java).setAction(AdhanService.ACTION_STOP)
            )
        } catch (t: Throwable) {
            // the service is already gone; nothing is playing
        }
    }

    companion object {
        const val EXTRA_NAME = "name"
        const val EXTRA_PLACE = "place"
        const val EXTRA_TIME = "time"
    }
}
