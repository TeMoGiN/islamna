package com.temoogin.nadi

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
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
 * It also asks by itself when the app opens, so he hears about a new version
 * without pressing anything. That check never blocks the screen: it runs on its
 * own thread, keeps the answer for the next open, asks at most once every six
 * hours, and says nothing at all when there is no connection.
 *
 * The feed address is a string resource and is empty until the code is
 * published. With it empty the row says it cannot check, rather than pointing
 * at an address that does not exist.
 */
object UpdateCheck {

    private val main = Handler(Looper.getMainLooper())
    private const val TIMEOUT = 15000

    fun run(activity: AppCompatActivity) {
        val feed = activity.getString(R.string.update_check_url).trim()
        if (feed.isEmpty()) {
            message(activity, activity.getString(R.string.update_no_address))
            return
        }
        val current = versionName(activity)
        val wait = busy(activity, activity.getString(R.string.update_checking))
        Thread {
            try {
                val json = fetch(feed)
                val tag = json.optString("tag_name").trim().removePrefix("v").removePrefix("V")
                val apk = firstApk(json)
                main.post {
                    wait.dismiss()
                    when {
                        tag.isEmpty() -> message(activity, activity.getString(R.string.update_failed))
                        compare(tag, current) <= 0 ->
                            message(activity, activity.getString(R.string.update_latest, current))
                        apk == null ->
                            message(activity, activity.getString(R.string.update_no_apk, tag))
                        else -> proceed(activity, tag, apk)
                    }
                }
            } catch (t: Throwable) {
                main.post {
                    wait.dismiss()
                    message(activity, activity.getString(R.string.update_failed))
                }
            }
        }.start()
    }

    // ---- the quiet check ----

    private const val PREFS = "update"
    private const val KEY_TAG = "newer_tag"
    private const val KEY_APK = "newer_apk"
    private const val KEY_AT = "checked_at"

    /** How long an answer stands before asking again. Six hours: often enough to
     *  hear about a release the same day, rare enough to leave the network alone. */
    private const val EVERY = 6L * 60L * 60L * 1000L

    /**
     * Asks the feed in the background and calls [onNewer] with the version when
     * there is a newer one than the one installed. Called with the last known
     * answer straight away, so the strip appears on the next open without the
     * network, and called again if the fresh answer is newer.
     *
     * Anything else, a missing connection included, is silence.
     */
    fun quiet(activity: AppCompatActivity, onNewer: (String) -> Unit) {
        val feed = activity.getString(R.string.update_check_url).trim()
        if (feed.isEmpty()) return
        val current = versionName(activity)
        val sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        val known = sp.getString(KEY_TAG, null)
        if (!known.isNullOrEmpty()) {
            if (compare(known, current) > 0) {
                onNewer(known)
            } else {
                // The version we were waiting on is the one now installed.
                sp.edit().remove(KEY_TAG).remove(KEY_APK).apply()
            }
        }

        val last = sp.getLong(KEY_AT, 0L)
        if (System.currentTimeMillis() - last < EVERY) return

        Thread {
            try {
                val json = fetch(feed)
                val tag = json.optString("tag_name").trim().removePrefix("v").removePrefix("V")
                val apk = firstApk(json)
                sp.edit().putLong(KEY_AT, System.currentTimeMillis()).apply()
                if (tag.isNotEmpty() && apk != null && compare(tag, current) > 0) {
                    sp.edit().putString(KEY_TAG, tag).putString(KEY_APK, apk).apply()
                    main.post {
                        if (!activity.isFinishing && !activity.isDestroyed) onNewer(tag)
                    }
                } else {
                    sp.edit().remove(KEY_TAG).remove(KEY_APK).apply()
                }
            } catch (t: Throwable) {
                // No connection, or the feed is down: the app carries on as if
                // it had never asked.
            }
        }.start()
    }

    /** The strip was tapped: the same download-and-install flow as the menu row. */
    fun open(activity: AppCompatActivity) {
        val sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val tag = sp.getString(KEY_TAG, null) ?: return
        val apk = sp.getString(KEY_APK, null) ?: return
        proceed(activity, tag, apk)
    }

    // ---- the feed ----

    private fun fetch(feed: String): JSONObject {
        val url = URL(feed)
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = TIMEOUT
        conn.readTimeout = TIMEOUT
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("User-Agent", "islamna-update-check")
        try {
            if (conn.responseCode !in 200..299) error("HTTP " + conn.responseCode)
            return JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }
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
    private fun compare(a: String, b: String): Int {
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
        if (canInstall(activity)) download(activity, tag, apkUrl)
        else askPermission(activity, tag, apkUrl)
    }

    private fun canInstall(activity: AppCompatActivity): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            activity.packageManager.canRequestPackageInstalls()

    /** First time only: Android will not hand an APK to the installer without this. */
    private fun askPermission(activity: AppCompatActivity, tag: String, apkUrl: String) {
        pendingTag = tag
        pendingUrl = apkUrl
        AlertDialog.Builder(activity)
            .setTitle(activity.getString(R.string.update_permission_title))
            .setMessage(activity.getString(R.string.update_permission_body))
            .setPositiveButton(activity.getString(R.string.update_open_settings)) { _, _ ->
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
            .setNegativeButton(activity.getString(R.string.update_close), null)
            .show()
    }

    /** Set while Android's install permission is being granted, so the download
     *  carries on by itself when he comes back to the app. */
    private var pendingTag: String? = null
    private var pendingUrl: String? = null

    fun resume(activity: AppCompatActivity) {
        val tag = pendingTag ?: return
        val url = pendingUrl ?: return
        if (!canInstall(activity)) return
        pendingTag = null
        pendingUrl = null
        download(activity, tag, url)
    }

    private fun download(activity: AppCompatActivity, tag: String, apkUrl: String) {
        val dir = File(activity.cacheDir, "updates").apply { mkdirs() }
        val target = File(dir, "islamna-$tag.apk")
        val bar = ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
        }
        val label = TextView(activity).apply {
            text = activity.getString(R.string.update_downloading, "0")
            setPadding(0, 0, 0, dp(activity, 8))
        }
        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(activity, 20), dp(activity, 12), dp(activity, 20), 0)
            addView(label)
            addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        val dialog = AlertDialog.Builder(activity)
            .setTitle(activity.getString(R.string.update_download_title, tag))
            .setView(box)
            .setCancelable(false)
            .setNegativeButton(activity.getString(R.string.update_cancel), null)
            .create()
        dialog.show()

        val cancelled = java.util.concurrent.atomic.AtomicBoolean(false)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setOnClickListener {
            cancelled.set(true)
            dialog.dismiss()
        }

        Thread {
            var failure: Int? = null
            try {
                val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = TIMEOUT
                    readTimeout = TIMEOUT
                    setRequestProperty("User-Agent", "islamna-update-check")
                }
                try {
                    if (conn.responseCode !in 200..299) error("HTTP " + conn.responseCode)
                    val total = conn.contentLengthLong
                    var read = 0L
                    conn.inputStream.use { input ->
                        target.outputStream().use { out ->
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                if (cancelled.get()) error("cancelled")
                                val n = input.read(buf)
                                if (n < 0) break
                                out.write(buf, 0, n)
                                read += n
                                if (total > 0) {
                                    val pct = (read * 100 / total).toInt()
                                    main.post {
                                        bar.progress = pct
                                        label.text = activity.getString(R.string.update_downloading, pct.toString())
                                    }
                                }
                            }
                        }
                    }
                    // A truncated file is worse than no file: check the length and
                    // then check that it really is this app's APK before offering it.
                    if (total > 0 && read != total) error("short")
                    if (!isOurApk(activity, target)) error("not ours")
                } finally {
                    conn.disconnect()
                }
            } catch (t: Throwable) {
                failure = if (t.message == "not ours") R.string.update_bad_file
                else R.string.update_download_failed
            }
            main.post {
                dialog.dismiss()
                if (cancelled.get()) return@post
                if (failure != null) {
                    target.delete()
                    message(activity, activity.getString(failure))
                } else {
                    install(activity, target)
                }
            }
        }.start()
    }

    private fun isOurApk(activity: AppCompatActivity, file: File): Boolean {
        if (!file.exists() || file.length() == 0L) return false
        val info = activity.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
            ?: return false
        return info.packageName == activity.packageName
    }

    private fun install(activity: AppCompatActivity, file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                activity, activity.packageName + ".updates", file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activity.startActivity(intent)
        } catch (t: Throwable) {
            message(activity, activity.getString(R.string.update_bad_file))
        }
    }

    // ---- small helpers ----

    private fun message(activity: AppCompatActivity, text: String) {
        AlertDialog.Builder(activity)
            .setMessage(text)
            .setPositiveButton(activity.getString(R.string.update_close), null)
            .show()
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
        return AlertDialog.Builder(activity).setView(box).setCancelable(false).create().also { it.show() }
    }

    private fun dp(activity: AppCompatActivity, v: Int): Int =
        (v * activity.resources.displayMetrics.density).toInt()
}
