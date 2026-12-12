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

    /** The system's own "don't optimise this app" dialog. */
    fun ask(activity: Activity) {
        try {
            activity.startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + activity.packageName)
                )
            )
        } catch (t: Throwable) {
            try {
                activity.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (t2: Throwable) {
                appDetails(activity)
            }
        }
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
