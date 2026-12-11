package com.temoogin.nadi

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper

/**
 * One location fix, to choose the nearest bundled place.
 *
 * Everything happens on the phone: the coordinates are compared against the city
 * list in memory and are never sent anywhere. The app has no geocoding service
 * and makes no network call of its own.
 */
object Locator {

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** The freshest fix already on the phone, or null. Never waits. */
    fun lastFix(context: Context): Location? {
        if (!hasPermission(context)) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        var best: Location? = null
        for (provider in listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )) {
            val loc = try {
                if (manager.isProviderEnabled(provider)) manager.getLastKnownLocation(provider) else null
            } catch (t: Throwable) {
                null
            }
            if (loc != null && (best == null || loc.time > best.time)) best = loc
        }
        return best
    }

    /**
     * Asks for one fresh fix. [onResult] runs on the main thread with null if no
     * provider answers in time, so the caller always gets an answer.
     */
    fun requestFix(context: Context, timeoutMs: Long = 12_000, onResult: (Location?) -> Unit) {
        if (!hasPermission(context)) {
            onResult(null)
            return
        }
        val manager = context.getSystemService(LocationManager::class.java)
        if (manager == null) {
            onResult(null)
            return
        }
        val provider = when {
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> null
        }
        if (provider == null) {
            onResult(null)
            return
        }
        val main = Handler(Looper.getMainLooper())
        var answered = false
        fun answer(loc: Location?) {
            if (answered) return
            answered = true
            main.post { onResult(loc) }
        }
        main.postDelayed({ answer(null) }, timeoutMs)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                manager.getCurrentLocation(provider, null, context.mainExecutor) { loc -> answer(loc) }
            } else {
                @Suppress("DEPRECATION")
                manager.requestSingleUpdate(provider, { loc -> answer(loc) }, Looper.getMainLooper())
            }
        } catch (t: Throwable) {
            answer(null)
        }
    }
}
