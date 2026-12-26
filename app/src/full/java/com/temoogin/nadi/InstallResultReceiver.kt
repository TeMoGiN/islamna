package com.temoogin.nadi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.util.Log

/**
 * The answer from the install session the updater starts itself.
 *
 * The session hands back STATUS_PENDING_USER_ACTION with the system's own
 * confirmation screen inside it; that screen has to be started from here, which is
 * the one background start Android allows because the system is the sender. Every
 * other answer is written to the log, so a refused install says why.
 */
class InstallResultReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE
        )) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT) as? Intent
                if (confirm == null) {
                    Log.w(TAG, "install session asked for the user and sent no screen")
                    return
                }
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(confirm) }
                    .onFailure { Log.w(TAG, "the install screen did not open: ${it.message}") }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                Log.i(TAG, "install accepted")
                // The file has done its job: clear the offer and drop it.
                val prefs = Prefs(context)
                prefs.setUpdateOffered(null)
                prefs.setUpdateSessionId(-1)
                prefs.updateFilePath()?.let { path -> runCatching { java.io.File(path).delete() } }
                prefs.setUpdateFile(null, null)
            }
            else -> {
                Log.w(
                    TAG,
                    "install failed: status=$status " +
                        (intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "")
                )
                // He cancelled, or the install did not go through. The offer is spent:
                // the window must not come back by itself, and the file stays on disk
                // so التحديثات can hand it over again.
                val prefs = Prefs(context)
                prefs.setUpdateOffered(null)
                prefs.setUpdateSessionId(-1)
            }
        }
    }

    private companion object {
        const val TAG = "IslamnaUpdate"
    }
}
