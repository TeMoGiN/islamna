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
     * Asks for one fresh fix from every provider the phone has on, at the same
     * time, and answers with the freshest one that arrives inside [timeoutMs].
     *
     * Asking one provider at a time was the reason a phone in Alexandria landed on
     * Cairo: indoors the network provider answers nothing and the GPS fix never came
     * within the old window, so the caller fell back to the time zone. The freshest
     * fix already on the phone is used as the floor, and [onResult] runs on the main
     * thread with null only when nothing at all is available.
     */
    fun requestFix(context: Context, timeoutMs: Long = 20_000, onResult: (Location?) -> Unit) {
        if (!hasPermission(context)) {
            onResult(null)
            return
        }
        val manager = context.getSystemService(LocationManager::class.java)
        if (manager == null) {
            onResult(null)
            return
        }
        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
        if (providers.isEmpty()) {
            onResult(null)
            return
        }

        val main = Handler(Looper.getMainLooper())
        val lock = Any()
        var best: Location? = lastFix(context)
        var settled = false
        var waiting = providers.size

        fun deliver() {
            val answer: Location?
            synchronized(lock) {
                if (settled) return
                settled = true
                answer = best
            }
            main.post { onResult(answer) }
        }

        fun got(loc: Location?) {
            synchronized(lock) {
                if (loc != null && (best == null || loc.time > (best?.time ?: Long.MIN_VALUE))) {
                    best = loc
                }
                waiting -= 1
                // A fix ends the wait at once; a provider that gave nothing only ends
                // it when every provider has given nothing.
                if (loc == null && waiting > 0) return
            }
            deliver()
        }

        main.postDelayed({ deliver() }, timeoutMs)
        for (provider in providers) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    manager.getCurrentLocation(provider, null, context.mainExecutor) { loc -> got(loc) }
                } else {
                    @Suppress("DEPRECATION")
                    manager.requestSingleUpdate(provider, { loc -> got(loc) }, Looper.getMainLooper())
                }
            } catch (t: Throwable) {
                got(null)
            }
        }
    }
}
