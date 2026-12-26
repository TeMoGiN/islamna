package com.temoogin.nadi

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.PowerManager

/**
 * When the adhan may take over the screen, and when it may not.
 *
 * The decision is made at the moment the alarm fires, from what the phone is
 * actually doing: a locked or sleeping phone gets the full screen, a phone in his
 * hand gets a banner. The two overrides exist so the tests can stand in for a
 * screen and for the system's answer; nothing in the app sets them.
 */
object ScreenPolicy {

    internal var idleOverride: Boolean? = null
    /** True when nothing is being used: the screen is off, or the phone is locked. */
    fun isIdle(context: Context): Boolean {
        idleOverride?.let { return it }
        val keyguard = context.getSystemService(KeyguardManager::class.java)
        val power = context.getSystemService(PowerManager::class.java)
        val locked = keyguard?.isKeyguardLocked == true
        val interactive = power?.isInteractive != false
        return locked || !interactive
    }
}
