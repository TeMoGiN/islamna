package com.temoogin.nadi

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

/**
 * Applies the saved theme before any screen is built, and keeps the last crash
 * on disk so the reader can send it back. There is no crash reporting service in
 * this app, by design, so the file is the only way a crash can be seen.
 */
open class NadiApp : Application() {

    override fun onCreate() {
        super.onCreate()
        installCrashHandler()
        Prefs(this).migrateAdhkarLayout()
        // The city list is 11,000 rows: read it off the main thread at startup so the
        // first screen never waits on it. By the time anyone opens the picker it is
        // already in memory; Cities.all() is safe to call from any thread.
        Thread {
            try {
                Cities.all(this)
            } catch (t: Throwable) {
                // an unreadable asset must not crash the app; the picker will show
                // what it can and the last resort place still works
            }
        }.start()
        val dark = Prefs(this).dark()
        AppCompatDelegate.setDefaultNightMode(
            if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val stamp = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
                    .format(java.util.Date())
                val version = try {
                    packageManager.getPackageInfo(packageName, 0).versionName
                } catch (t: Throwable) {
                    "?"
                }
                val text = buildString {
                    append(getString(R.string.app_name)).append(' ').append(version).append("  ").append(stamp).append("\n")
                    append(android.os.Build.MANUFACTURER).append(" ").append(android.os.Build.MODEL)
                    append("  Android ").append(android.os.Build.VERSION.RELEASE).append("\n\n")
                    append(error.javaClass.name).append(": ").append(error.message).append("\n\n")
                    for (line in error.stackTrace.take(40)) append(line.toString()).append("\n")
                }
                java.io.File(filesDir, CRASH_FILE).writeText(text)
            } catch (t: Throwable) {
                // nothing else to do; the system handler still runs
            }
            previous?.uncaughtException(thread, error)
        }
    }

    companion object {
        const val CRASH_FILE = "last-crash.txt"
    }
}
