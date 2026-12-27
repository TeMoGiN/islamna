package com.temoogin.nadi

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.Bundle
import android.util.Log
import java.io.File

/**
 * The one screen that turns the installer's answer into something he can see.
 *
 * The install session used to answer a broadcast, and a broadcast starting the
 * system's confirmation screen is refused on newer Android: the download finished,
 * nothing appeared, and the file sat there. The session now answers this activity
 * instead — the system itself starts it, which is always allowed — and it hands the
 * confirmation screen straight on. A refusal is written down and kept, never dropped
 * in silence.
 */
class InstallPromptActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, Int.MIN_VALUE)
        when {
            status == PackageInstaller.STATUS_PENDING_USER_ACTION -> showConfirm()
            status == PackageInstaller.STATUS_SUCCESS -> {
                Log.i(TAG, "install accepted")
                val prefs = Prefs(this)
                prefs.setUpdateOffered(null)
                prefs.setUpdateSessionId(-1)
                prefs.updateFilePath()?.let { path -> runCatching { File(path).delete() } }
                prefs.setUpdateFile(null, null)
                prefs.setUpdateLastError(null)
            }
            status == Int.MIN_VALUE -> {
                // Started with nothing to answer: nothing to do but get out of the way.
                Log.w(TAG, "install prompt with no status")
            }
            else -> {
                val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: ""
                Log.w(TAG, "install failed: status=$status $message")
                // He cancelled, or the install did not go through. The file stays on
                // disk so «التحديثات» can hand it over again, and the reason is kept
                // where it can be read instead of guessed at.
                val prefs = Prefs(this)
                prefs.setUpdateOffered(null)
                prefs.setUpdateSessionId(-1)
                prefs.setUpdateLastError(describe(status, message))
            }
        }
        finish()
    }

    private fun showConfirm() {
        val confirm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_INTENT) as? Intent
        }
        if (confirm == null) {
            Prefs(this).setUpdateLastError(getString(R.string.update_err_no_screen))
            return
        }
        confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(confirm) }.onFailure {
            Log.w(TAG, "the install screen did not open: ${it.message}")
            Prefs(this).setUpdateLastError(getString(R.string.update_err_no_screen) + " — " + it.message)
        }
    }

    private fun describe(status: Int, message: String): String = when (status) {
        PackageInstaller.STATUS_FAILURE_ABORTED -> getString(R.string.update_err_cancelled)
        PackageInstaller.STATUS_FAILURE_BLOCKED -> getString(R.string.update_err_blocked)
        PackageInstaller.STATUS_FAILURE_CONFLICT -> getString(R.string.update_err_conflict)
        PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> getString(R.string.update_err_incompatible)
        PackageInstaller.STATUS_FAILURE_INVALID -> getString(R.string.update_err_invalid)
        PackageInstaller.STATUS_FAILURE_STORAGE -> getString(R.string.update_err_storage)
        else -> getString(R.string.update_err_other) + if (message.isNotEmpty()) " — $message" else ""
    }

    private companion object {
        const val TAG = "IslamnaUpdate"
    }
}
