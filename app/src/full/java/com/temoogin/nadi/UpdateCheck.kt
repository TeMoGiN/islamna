package com.temoogin.nadi

import android.app.AlertDialog
import android.content.Context
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * التحقق من وجود تحديث: asks the release feed for the latest version, and when
 * there is a newer one it downloads that APK and hands it to Android's own
 * installer. Nothing is installed silently: the system install screen always
 * comes up and he taps install.
 *
 * The feed address is a string resource and is empty until the code is
 * published. With it empty the row says it cannot check, rather than pointing
 * at an address that does not exist.
 */
object UpdateCheck {

    private const val TAG = "IslamnaUpdate"

    private val main = Handler(Looper.getMainLooper())
    private const val TIMEOUT = 15000

    fun run(activity: AppCompatActivity) {
        // A check is a fresh read: nothing found by an earlier check survives it.
        foundTag = null
        foundApk = null
        // Asking again from التحديثات is the one way to be offered a file that was
        // already handed to the installer once.
        Prefs(activity).setUpdateOffered(null)
        val feed = activity.getString(R.string.update_check_url).trim()
        if (feed.isEmpty()) {
            message(activity, activity.getString(R.string.update_no_address))
            return
        }
        val current = versionName(activity)
        val note = Prefs(activity).updateCheckNote()
        if (note == "failed") {
            message(activity, activity.getString(R.string.update_check_last_failed))
        }
        val wait = busy(activity, activity.getString(R.string.update_checking))
        Thread {
            try {
                val list = fetch(feed)
                val found = newestOfThisApp(list, current)
                main.post {
                    wait.dismiss()
                    when {
                        found == null -> {
                            clearPending(activity)
                            Prefs(activity).setUpdateCheckNote("latest:" + current)
                            message(activity, activity.getString(R.string.update_latest, current))
                        }
                        compare(found.first, current) <= 0 -> {
                            clearPending(activity)
                            Prefs(activity).setUpdateCheckNote("latest:" + current)
                            message(activity, activity.getString(R.string.update_latest, current))
                        }
                        found.second == null ->
                            message(activity, activity.getString(R.string.update_no_apk, found.first))
                        else -> proceed(activity, found.first, found.second!!)
                    }
                }
            } catch (t: Throwable) {
                Prefs(activity).setUpdateCheckNote("failed")
                main.post {
                    wait.dismiss()
                    message(activity, activity.getString(R.string.update_failed))
                }
            }
        }.start()
    }

    // ---- the silent check on launch ----

    /** Six hours between silent checks, so a launch never means a request. */
    private const val QUIET_INTERVAL_MS = 6L * 60L * 60L * 1000L

    private var foundTag: String? = null
    private var foundApk: String? = null

    /**
     * The check that runs by itself when the app opens.
     *
     * Nothing about it is allowed to interrupt: it is a background thread, it
     * shows no dialog, it says nothing when it fails — no connection, no release,
     * a broken answer, all of it ends quietly — and it does nothing at all if the
     * last successful check was less than six hours ago. When it does find a
     * newer version it calls [found] on the main thread with that version, and
     * the screen decides how to say so. The version and its download link are
     * kept, so the tap that follows does not fetch the feed a second time.
     */
    fun quiet(activity: AppCompatActivity, found: (String) -> Unit) {
        val prefs = Prefs(activity)
        val now = System.currentTimeMillis()
        val last = prefs.lastUpdateCheck()
        if (last != 0L && now - last < QUIET_INTERVAL_MS) return
        val feed = activity.getString(R.string.update_check_url).trim()
        if (feed.isEmpty()) return
        val current = versionName(activity)
        Thread {
            try {
                val newest = newestOfThisApp(fetch(feed), current) ?: return@Thread
                val apk = newest.second ?: return@Thread
                prefs.setLastUpdateCheck(now)
                // What this check found, kept: on a slow connection the silent check
                // can fail with nothing on screen to say so, and then nothing shows at
                // all. The note is what the home screen reads to say «آخر فحص فشل».
                prefs.setUpdateCheckNote(
                    if (compare(newest.first, current) > 0) "newer:" + newest.first
                    else "latest:" + current
                )
                if (compare(newest.first, current) <= 0) return@Thread
                foundTag = newest.first
                foundApk = apk
                main.post { found(newest.first) }
            } catch (t: Throwable) {
                // A launch must never wait on the network, but it must not lie either:
                // the failure is written down and the home screen offers another try.
                Log.w(TAG, "the quiet update check failed: " + t.message)
                prefs.setUpdateCheckNote("failed")
            }
        }.start()
    }

    /** What the banner's tap does: the update the silent check already found. */
    fun resumeFound(activity: AppCompatActivity) {
        val tag = foundTag ?: return
        val apk = foundApk ?: return
        proceed(activity, tag, apk)
    }

    // ---- the feed ----

    private fun fetch(feed: String): JSONArray {
        val url = URL(feed)
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = TIMEOUT
        conn.readTimeout = TIMEOUT
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("User-Agent", "islamna-update-check")
        try {
            if (conn.responseCode !in 200..299) error("HTTP " + conn.responseCode)
            return JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }
    }

    /**
     * The newest release that belongs to THIS app, as (version, apk url), or null.
     *
     * The repository holds more than one line. The app is com.temoogin.nadi and its
     * versions are 0.x; the tags v1.0.x belong to the abandoned com.temoogin.islamna
     * package, and a couple of tags were used for one-off tests. Only 0.x tags are
     * this app, so only those are compared: anything that does not parse as a plain
     * 0-dot-something version is skipped, which also drops the islamna line and the
     * test tags without naming them.
     */
    internal fun newestOfThisApp(list: JSONArray, current: String): Pair<String, String?>? {
        val currentMajor = current.trim().removePrefix("v").substringBefore('.').toIntOrNull() ?: 0
        var best: String? = null
        var bestApk: String? = null
        for (i in 0 until list.length()) {
            val rel = list.optJSONObject(i) ?: continue
            if (rel.optBoolean("draft") || rel.optBoolean("prerelease")) continue
            val tag = rel.optString("tag_name").trim().removePrefix("v").removePrefix("V")
            if (tag.isEmpty()) continue
            // every part must be a number: 0.26.4 yes, 1.0.41 no, app-v1.0.0 no
            val parts = tag.split('.')
            if (parts.size < 2 || parts.any { it.isEmpty() || it.any { c -> !c.isDigit() } }) continue
            val major = parts.first().toIntOrNull() ?: continue
            // Only the installed app's own line: a 0.x install never offers a 1.x tag
            // (a different package, which could not install over it), and a frozen
            // 1.0.x install keeps updating inside its own line instead of being told
            // forever that it is up to date.
            if (major != currentMajor) continue
            if (best == null || compare(tag, best) > 0) {
                best = tag
                bestApk = firstApk(rel)
            }
        }
        return best?.let { it to bestApk }
    }

    private fun firstApk(json: JSONObject): String? {
        val assets = json.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val a = assets.optJSONObject(i) ?: continue
            val name = a.optString("name")
            val link = a.optString("browser_download_url")
            if (name.endsWith(".apk", true) && link.isNotEmpty()) return link
        }
        return null
    }

    private fun versionName(activity: AppCompatActivity): String = runCatching {
        activity.packageManager.getPackageInfo(activity.packageName, 0).versionName ?: ""
    }.getOrDefault("")

    /** Compares dotted versions numerically; a non-numeric part counts as zero. */
    internal fun compare(a: String, b: String): Int {
        val x = a.split('.', '-', '+')
        val y = b.split('.', '-', '+')
        for (i in 0 until maxOf(x.size, y.size)) {
            val l = x.getOrNull(i)?.takeWhile { it.isDigit() }?.toIntOrNull() ?: 0
            val r = y.getOrNull(i)?.takeWhile { it.isDigit() }?.toIntOrNull() ?: 0
            if (l != r) return if (l > r) 1 else -1
        }
        return 0
    }

    // ---- the flow ----

    /**
     * The whole point: one tap on the row and the update starts. Nothing else is
     * asked. The only stop is Android's own install permission, the first time.
     */
    private fun proceed(activity: AppCompatActivity, tag: String, apkUrl: String) {
        if (canInstallNow(activity)) download(activity, tag, apkUrl)
        else askPermission(activity, tag, apkUrl)
    }

    /** A download from an older check is stale the moment the feed says otherwise. */
    private fun clearPending(activity: AppCompatActivity) {
        val path = Prefs(activity).updateFilePath()
        if (path != null) runCatching { File(path).delete() }
        Prefs(activity).setUpdateFile(null, null)
        // No file, nothing offered: the next download gets its own single offer.
        Prefs(activity).setUpdateOffered(null)
        Prefs(activity).setUpdateSessionId(-1)
    }

    internal fun canInstallNow(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    /**
     * First time only: Android will not hand an APK to the installer without this.
     * The system's own switch is opened directly, with no dialog of ours in front of
     * it: he asked for Android's screens and nothing else when an update installs.
     */
    /**
     * The same system switch, opened from a service: the download finishes with no
     * screen in front, and the one thing that can stop the install is this grant.
     */
    fun openUnknownSources(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                android.net.Uri.parse("package:" + context.packageName)
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun askPermission(activity: AppCompatActivity, tag: String, apkUrl: String) {
        pendingTag = tag
        pendingUrl = apkUrl
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                android.net.Uri.parse("package:" + activity.packageName)
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
        runCatching { activity.startActivity(intent) }
    }

    /** Set while Android's install permission is being granted, so the download
     *  carries on by itself when he comes back to the app. */
    private var pendingTag: String? = null
    private var pendingUrl: String? = null

    fun resume(activity: AppCompatActivity) {
        val tag = pendingTag ?: return
        if (!canInstallNow(activity)) return
        val url = pendingUrl
        pendingTag = null
        pendingUrl = null
        // Coming back from the install-permission screen after a download that already
        // finished carries no address: the file is on disk and verified, so the next
        // step is to offer it, not to fetch it again from nothing.
        if (url.isNullOrBlank()) {
            offerInstall(activity)
            return
        }
        download(activity, tag, url)
    }

    /**
     * Hands the APK to Android's downloader, which keeps going when the screen is
     * closed or the phone is locked. The screen only says so and gets out of the way.
     */
    private fun download(activity: AppCompatActivity, tag: String, apkUrl: String) {
        // Ours, not the system downloader: it follows GitHub's redirects itself and
        // verifies the bytes before anything is offered for install.
        runCatching { UpdateService.start(activity, tag, apkUrl) }.onFailure {
            message(activity, activity.getString(R.string.update_download_failed))
            return
        }
        // No dialog: the banner's own progress line is the whole feedback, and the
        // app telling him he may close it is telling him what he already knows.
    }

    /**
     * Called when the app comes back: if the download finished while he was away,
     * it is checked and offered. Nothing happens while it is still running.
     */
    fun offerInstall(activity: AppCompatActivity) {
        val path = Prefs(activity).updateFilePath() ?: return
        val file = File(path)
        val verdict = UpdateVerify.check(activity, file)
        if (!verdict.ok) {
            val installed = versionName(activity)
            Log.i(TAG, "a downloaded update did not pass: " + verdict.detail)
            if (verdict.detail.startsWith("versionCode")) {
                // The file is the build he has just installed: the install went
                // through, so the copy on disk has done its job.
                file.delete()
                Prefs(activity).setUpdateFile(null, null)
                // The usual case is the file he just installed: after the update the app
                // comes back once with the same version still on disk, and a dialog
                // saying "you are on the latest version" reads as if nothing happened.
                Log.i(TAG, "cleared the installed update file: " + verdict.detail)
            } else {
                // Any other refusal is not his doing and not the file's fault yet: it
                // stays on disk so «افتح ملف التحديث» can still hand it over, and the
                // reason is written where it can be read instead of vanishing with it.
                Prefs(activity).setUpdateLastError(verdict.detail)
                badDownload(activity, verdict.detail)
            }
            return
        }
        val tag = Prefs(activity).updateFileTag() ?: ""
        // This exact file has already been handed to the installer. Offering it again
        // would put Android's window back in front of him on every return to the app,
        // and cancelling it would only make it come back. He can ask again from
        // التحديثات, which is the one place that clears this.
        if (Prefs(activity).updateOffered() == offerKey(activity, file)) return
        // Nothing of ours stands between the file and Android's installer: a verified
        // download goes straight there, and the only screen left is the system's own.
        if (canInstallNow(activity)) install(activity, file)
        else askPermission(activity, tag, "")
    }

    /**
     * The file downloaded was not the next version of this app. Nothing is handed
     * to the installer; the release page is opened instead so he can install it
     * himself, which is the only path that works when the download went wrong.
     */
    private fun badDownload(activity: AppCompatActivity, detail: String) {
        AppDialog.show(
            activity,
            activity.getString(R.string.update_bad_file_title),
            // The technical line is there so a screenshot of this dialog says which
            // check failed; it is also written to the log.
            activity.getString(R.string.update_bad_file_body),
            activity.getString(R.string.update_open_page)
        ) {
            runCatching {
                activity.startActivity(
                    Intent(Intent.ACTION_VIEW, android.net.Uri.parse(
                        activity.getString(R.string.update_releases_page)
                    ))
                )
            }
        }
    }

    /**
     * The whole hand-off, usable from the download service as well as from a screen:
     * the verified file is committed to Android's installer with nothing of ours in
     * between. Returns false when this device has not allowed installs from here.
     */
    fun installNow(context: Context, file: File): Boolean {
        if (!canInstallNow(context)) return false
        install(context, file)
        return true
    }

    private fun install(context: Context, file: File) {
        if (installThroughSession(context, file)) return
        // The session path failed for some reason; the plain installer screen still works.
        try {
            val uri = FileProvider.getUriForFile(
                context, context.packageName + ".updates", file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (t: Throwable) {
            // The file was already checked and accepted; what failed here is the
            // hand-off to Android. Saying "not a valid copy" would be a lie.
            android.util.Log.w("IslamnaUpdate", "the install could not start: " + t)
            Prefs(context).setUpdateLastError(
                context.getString(R.string.update_err_no_screen) + " — " + (t.message ?: t.javaClass.simpleName)
            )
            if (context is AppCompatActivity) installHelp(context)
        }
    }

    /**
     * The state the installer should leave the full-screen grant in: what he chose,
     * kept. Granted stays granted, and anything else stays the device default, so the
     * app never grants a permission he did not choose himself.
     */
    /**
     * Installs the downloaded file through our own PackageInstaller session instead of
     * handing it to the file viewer. From Android 14 the full-screen grant is special
     * app access, and the installer is what sets its state at install time; through the
     * file viewer the state resets to the device default on every update, which is why
     * he had to allow it again each time. This is the one place it can be carried over.
     */
    private fun installThroughSession(context: Context, file: File): Boolean {
        try {
            val installer = context.packageManager.packageInstaller
            // One session at a time: while the installer still holds ours, a second
            // commit is a second window in front of the first.
            val live = Prefs(context).updateSessionId()
            if (live >= 0) {
                val stillThere = runCatching { installer.getSessionInfo(live) != null }
                    .getOrDefault(false)
                if (stillThere) {
                    Log.i("IslamnaUpdate", "install session $live is still live")
                    Prefs(context).setUpdateOffered(offerKey(context, file))
                    return true
                }
                Prefs(context).setUpdateSessionId(-1)
            }
            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL
            )
            params.setAppPackageName(context.packageName)
            val id = installer.createSession(params)
            installer.openSession(id).use { session ->
                file.inputStream().use { input ->
                    session.openWrite("islamna-update", 0, file.length()).use { out ->
                        input.copyTo(out)
                        session.fsync(out)
                    }
                }
                // The answer goes to an activity, not a broadcast: a broadcast that
                // starts the system's confirmation screen is refused on newer Android,
                // which is how an update could download and then simply vanish.
                val result = Intent(context, InstallPromptActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val pending = PendingIntent.getActivity(context, id, result, flags)
                session.commit(pending.intentSender)
            }
            Log.i("IslamnaUpdate", "install session $id committed")
            Prefs(context).setUpdateSessionId(id)
            Prefs(context).setUpdateOffered(offerKey(context, file))
            return true
        } catch (t: Throwable) {
            Log.w("IslamnaUpdate", "install session failed, falling back: ${t.message}")
            Prefs(context).setUpdateLastError(
                context.getString(R.string.update_err_other) + " — " + (t.message ?: t.javaClass.simpleName)
            )
            return false
        }
    }

    // ---- small helpers ----

    /** The identity of one downloaded update: where it is and which build it carries. */
    private fun offerKey(context: Context, file: File): String {
        val tag = runCatching { Prefs(context).updateFileTag() }.getOrNull() ?: ""
        return file.absolutePath + "#" + tag
    }

    /**
     * The install could not start. He gets the reason and the two things that can
     * fix it: the system's own «تثبيت تطبيقات غير معروفة» screen for this app, and
     * the downloaded file itself so the system installer can still take it.
     */
    internal fun installHelp(activity: AppCompatActivity) {
        val reason = Prefs(activity).updateLastError()
        val body = buildString {
            append(activity.getString(R.string.update_install_help_body))
            if (!reason.isNullOrBlank()) {
                append("\n\n")
                append(activity.getString(R.string.update_last_error_label))
                append(": ")
                append(reason)
            }
        }
        // Two ways out, both of them the system's own: the permission screen, and the
        // file itself. Nothing here decides for him, and nothing fails in silence.
        android.app.AlertDialog.Builder(activity)
            .setTitle(activity.getString(R.string.update_install_help_title))
            .setMessage(body)
            .setPositiveButton(activity.getString(R.string.update_install_allow)) { d, _ ->
                d.dismiss()
                openUnknownSources(activity)
            }
            .setNegativeButton(activity.getString(R.string.update_install_open_file)) { d, _ ->
                d.dismiss()
                openDownloadedApk(activity)
            }
            .setNeutralButton(activity.getString(R.string.mark_close)) { d, _ -> d.dismiss() }
            .show()
    }

    /** The file on disk, handed to whatever app takes APK files. */
    internal fun openDownloadedApk(activity: AppCompatActivity): Boolean {
        val path = Prefs(activity).updateFilePath()
        if (path.isNullOrBlank()) {
            Prefs(activity).setUpdateLastError(activity.getString(R.string.update_err_no_file))
            return false
        }
        val file = File(path)
        if (!file.exists()) {
            Prefs(activity).setUpdateLastError(activity.getString(R.string.update_err_no_file))
            return false
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(activity, activity.packageName + ".updates", file)
            activity.startActivity(
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            )
            true
        }.getOrElse {
            Prefs(activity).setUpdateLastError(
                activity.getString(R.string.update_err_no_screen) + " — " + (it.message ?: "")
            )
            false
        }
    }

    private fun message(activity: AppCompatActivity, text: String) {
        AppDialog.show(
            activity,
            null,
            text,
            activity.getString(R.string.update_close)
        )
    }

    private fun busy(activity: AppCompatActivity, text: String): AlertDialog {
        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(activity, 20), dp(activity, 16), dp(activity, 20), dp(activity, 4))
            addView(ProgressBar(activity).apply {
                isIndeterminate = true
                layoutParams = LinearLayout.LayoutParams(dp(activity, 28), dp(activity, 28))
            })
            addView(TextView(activity).apply {
                this.text = text
                setPadding(dp(activity, 14), 0, 0, 0)
            })
        }
        return AlertDialog.Builder(activity).setView(box).setCancelable(false).create()
            .also { runCatching { it.show() } }
    }

    private fun dp(activity: AppCompatActivity, v: Int): Int =
        (v * activity.resources.displayMetrics.density).toInt()
}
