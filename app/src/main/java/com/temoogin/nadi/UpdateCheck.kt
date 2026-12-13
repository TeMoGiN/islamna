package com.temoogin.nadi

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * التحقق من وجود تحديث: reads the release feed and says whether a newer version
 * exists.
 *
 * The app no longer installs anything itself. It reads the feed, compares it with
 * its own version, and when there is something newer it offers to open the release
 * page; the download and the install belong to the browser and to Android. That is
 * why there is no install permission in the manifest and no download service in the
 * app: there is nothing left to install with.
 */
object UpdateCheck {

    private const val TAG = "IslamnaUpdate"

    private val main = Handler(Looper.getMainLooper())
    private const val TIMEOUT = 15000

    /** Six hours between silent checks, so a launch never means a request. */
    private const val QUIET_INTERVAL_MS = 6L * 60L * 60L * 1000L

    private var foundVersion: String? = null

    /** The row in المزيد: a fresh read, then either "you are current" or the page. */
    fun run(activity: AppCompatActivity) {
        foundVersion = null
        val feed = activity.getString(R.string.update_check_url).trim()
        if (feed.isEmpty()) {
            message(activity, activity.getString(R.string.update_no_address))
            return
        }
        val current = versionName(activity)
        val wait = busy(activity, activity.getString(R.string.update_checking))
        Thread {
            try {
                val found = newestOfThisApp(fetch(feed), current)
                main.post {
                    wait.dismiss()
                    if (found == null || compare(found, current) <= 0) {
                        message(activity, activity.getString(R.string.update_latest, current))
                    } else {
                        foundVersion = found
                        offer(activity, found)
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

    /**
     * The check that runs by itself when the app opens.
     *
     * Nothing about it may interrupt: a background thread, no dialog, silence when
     * it fails — no connection, no release, a broken answer, all of it ends quietly —
     * and nothing at all if the last check was less than six hours ago. When it finds
     * a newer version it calls [found] on the main thread and the screen decides how
     * to say so.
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
                prefs.setLastUpdateCheck(now)
                if (compare(newest, current) <= 0) return@Thread
                foundVersion = newest
                main.post { found(newest) }
            } catch (t: Throwable) {
                // Silent by design: a launch must never wait on the network.
            }
        }.start()
    }

    /** What the banner's tap does: the release page for the version already found. */
    fun openReleases(activity: AppCompatActivity) {
        val address = activity.getString(R.string.update_releases_page).trim()
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(address))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { activity.startActivity(intent) }
            .onFailure { message(activity, activity.getString(R.string.update_failed)) }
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
     * The newest release that belongs to THIS app, as its version, or null.
     *
     * The repository holds two generations of releases. Everything up to 0.25.46
     * was the previous package, com.temoogin.nadi; this app is
     * com.temoogin.islamna and its tags start at v1. Reading the newest release of
     * the whole repository would compare 1.0.0 against 0.25.40 and could never find
     * a newer build, so the generation is what the tag's major number decides: only
     * v1 and above are ours. When 2.0.0 eventually exists it is higher than 1.x and
     * still wins the comparison.
     */
    private fun newestOfThisApp(list: JSONArray, current: String): String? {
        var best: String? = null
        for (i in 0 until list.length()) {
            val rel = list.optJSONObject(i) ?: continue
            if (rel.optBoolean("draft") || rel.optBoolean("prerelease")) continue
            val tag = rel.optString("tag_name").trim().removePrefix("v").removePrefix("V")
            if (tag.isEmpty()) continue
            val major = tag.substringBefore('.').takeWhile { it.isDigit() }.toIntOrNull() ?: continue
            if (major < 1) continue
            if (best == null || compare(tag, best) > 0) best = tag
        }
        return best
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

    // ---- small helpers ----

    private fun offer(activity: AppCompatActivity, version: String) {
        AlertDialog.Builder(activity)
            .setTitle(activity.getString(R.string.update_title))
            .setMessage(activity.getString(R.string.update_newer, version))
            .setPositiveButton(activity.getString(R.string.update_open_page)) { _, _ ->
                openReleases(activity)
            }
            .setNegativeButton(activity.getString(R.string.update_close), null)
            .runCatching { show() }
    }

    private fun message(activity: AppCompatActivity, text: String) {
        AlertDialog.Builder(activity)
            .setMessage(text)
            .setPositiveButton(activity.getString(R.string.update_close), null)
            .runCatching { show() }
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
