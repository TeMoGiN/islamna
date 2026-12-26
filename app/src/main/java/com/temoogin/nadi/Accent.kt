package com.temoogin.nadi

import android.app.Activity
import android.content.Context
import android.util.TypedValue
import androidx.core.content.ContextCompat

/**
 * لون السمة: the one place code asks for the accent, so a filled button, a ticked pill
 * and a prayer time all take the theme's own colour and the theme's own text colour on
 * top of it — never a fixed green.
 */
object Accent {

    /**
     * Put the chosen accent on the activity's theme, after super.onCreate and before
     * setContentView. AppCompat installs the activity's own theme while the activity is
     * being created, and a theme wrapped in at attachBaseContext can be replaced there;
     * applying the accent here runs after that and before any layout is inflated, so
     * every ?attr/nadiAccent in the screen resolves to the theme he picked.
     */
    /** Which accent each live activity was built with, so a change can be noticed. */
    private val applied = java.util.WeakHashMap<Activity, Int>()

    fun apply(activity: Activity) {
        val accent = Prefs(activity).accent()
        val style = when (accent) {
            1 -> R.style.Theme_Nadi_AccentTeal
            2 -> R.style.Theme_Nadi_AccentGold
            else -> 0
        }
        if (style != 0) activity.theme.applyStyle(style, true)
        applied[activity] = accent
    }

    /**
     * السمة: a screen already open when the accent changes rebuilds itself the moment he
     * comes back to it, instead of keeping the colour it was drawn with until the app is
     * closed. Every activity calls this from onResume.
     */
    fun check(activity: Activity) {
        if (applied[activity] != Prefs(activity).accent()) activity.recreate()
    }

    fun color(context: Context, attr: Int = R.attr.nadiAccent): Int {
        val value = TypedValue()
        // A theme that does not carry the attribute at all still gets a colour: the app's
        // own green, never transparent and never black.
        if (!context.theme.resolveAttribute(attr, value, true)) {
            return ContextCompat.getColor(context, R.color.nadi_accent)
        }
        return if (value.resourceId != 0) ContextCompat.getColor(context, value.resourceId)
        else value.data
    }
}
