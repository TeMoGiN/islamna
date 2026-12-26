package com.temoogin.nadi

import android.content.Context
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import androidx.appcompat.app.AppCompatActivity

/**
 * الوضع الميسّر: one base for the screens this work touched. With the mode on, the whole
 * screen is laid out at a larger text scale, so every sp in every layout grows together —
 * no screen needs a second layout and nothing is re-measured by hand. Off, it is exactly
 * the app it was: the base does nothing at all.
 */
open class SimpleBase : AppCompatActivity() {

    override fun attachBaseContext(newBase: Context) {
        var base = newBase
        // الوضع الميسّر: a larger text scale, applied to the context itself.
        if (Prefs(newBase).simpleMode()) {
            val config = Configuration(newBase.resources.configuration)
            config.fontScale = 1.3f
            base = newBase.createConfigurationContext(config)
        }
        // السمة: the accent is a theme attribute, so the theme has to be on the activity
        // before AppCompat builds anything — a style applied later is overwritten when
        // the delegate sets its own theme in onCreate. Wrapping the base context with the
        // accent theme is the one place that runs before all of it.
        val accent = Prefs(newBase).accent()
        val accentTheme = when (accent) {
            1 -> R.style.Theme_Nadi_AccentTeal
            2 -> R.style.Theme_Nadi_AccentGold
            else -> 0
        }
        if (accentTheme != 0) base = ContextThemeWrapper(base, accentTheme)
        super.attachBaseContext(base)
    }

    /**
     * السمة: applied to the theme again here, because the wrapper above can be replaced
     * while the activity is created. This runs after that and before setContentView, so
     * the layouts below it read the accent he chose.
     */
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
    }

    /** السمة: rebuilt with the new accent when he comes back to a screen he left open. */
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }
}
