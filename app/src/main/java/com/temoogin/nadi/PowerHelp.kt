package com.temoogin.nadi

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/**
 * Keeping the adhan on time when the phone is asleep.
 *
 * An exact alarm is only as good as the system's willingness to deliver it. On a
 * phone that manages its own background apps — ColorOS on OPPO, MIUI, EMUI and
 * others — an app that is not exempt from battery optimisation can have its
 * alarms held back, and a held-back adhan is a late adhan.
 *
 * This asks for the one thing Android exposes as a switch, and then says what
 * the manufacturer's own screen needs, because on those phones it is never one
 * switch.
 */
object PowerHelp {

    fun isExempt(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val manager = context.getSystemService(PowerManager::class.java) ?: return true
        return manager.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * Opens the best battery screen this phone actually has.
     *
     * Every candidate is checked for a resolving activity before it is started:
     * on an OEM build the generic battery screen often resolves to nothing, and a
     * button that silently does nothing is worse than a sentence telling him
     * where to tap. Returns false when none of them resolve, so the caller can
     * show the written path instead of leaving a dead button.
     */
    fun ask(activity: Activity): Boolean {
        val packageUri = Uri.parse("package:" + activity.packageName)
        val candidates = listOf(
            // The app's own page first: on OPPO, Xiaomi and the rest, the
            // background switches live there, not on the global battery screen.
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri),
            // The app used to be able to ask Android to exempt it outright. That
            // permission is gone, so it opens the battery screen and lets him set
            // it himself, which is also what the OEM phones need anyway.
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val resolves = intent.resolveActivity(activity.packageManager) != null
            if (!resolves) continue
            try {
                activity.startActivity(intent)
                return true
            } catch (t: Throwable) {
                // try the next one
            }
        }
        return false
    }

    /** The app's own page in Settings, where the manufacturer's switches live. */
    fun appDetails(activity: Activity) {
        try {
            activity.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + activity.packageName)
                )
            )
        } catch (t: Throwable) {
            // nothing else to open
        }
    }
}
