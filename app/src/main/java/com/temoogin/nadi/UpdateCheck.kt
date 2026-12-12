package com.temoogin.nadi

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * التحقق من وجود تحديث: asks the release feed for the latest version and, when
 * there is a newer one, offers to download it in the background.
 *
 * What this app does NOT do: it does not download an APK and it does not install
 * anything. No download service, no PackageInstaller session, no installer
 * intent, no REQUEST_INSTALL_PACKAGES. When there is a newer version it says so
 * and opens the release page in the browser; he gets the file from there.
 *
 * It also asks by itself when the app opens, so he hears about a new version
 * without pressing anything. That check never blocks the screen: it runs on its
 * own thread, keeps the answer for the next open, asks at most once every six
 * hours, and says nothing at all when there is no connection.
 */
object UpdateCheck {

    private val main = Handler(Looper.getMainLooper())
    private const val TIMEOUT = 15000

    private const val PREFS = "update"
    private const val KEY_TAG = "newer_tag"
    private const val KEY_PAGE = "newer_page"
    private const val KEY_AT = "checked_at"

    /** How long an answer stands before asking again. Six hours: often enough to
     *  hear about a release the same day, rare enough to leave the network alone. */
    private const val EVERY = 6L * 60L * 60L * 1000L

    /** The menu row: check now, and answer either way. */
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
                val tag = tagOf(json)
                val apk = firstApk(json)
                main.post {
                    wait.dismiss()
                    when {
                        tag.isEmpty() -> message(activity, activity.getString(R.string.update_failed))
                        compare(tag, current) <= 0 ->
                            message(activity, activity.getString(R.string.update_latest, current))
                        apk == null -> message(activity, activity.getString(R.string.update_no_apk, tag))
                        else -> offer(activity, tag, apk, pageOf(json, tag))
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
     * The quiet check: the last known answer straight away, so the strip appears
     * on the next open without the network, and a fresh answer if it is due.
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
                sp.edit().remove(KEY_TAG).remove(KEY_PAGE).apply()
            }
        }

        val last = sp.getLong(KEY_AT, 0L)
        if (System.currentTimeMillis() - last < EVERY) return

        Thread {
            try {
                val json = fetch(feed)
                val tag = tagOf(json)
                val apk = firstApk(json)
                sp.edit().putLong(KEY_AT, System.currentTimeMillis()).apply()
                if (tag.isNotEmpty() && apk != null && compare(tag, current) > 0) {
                    sp.edit().putString(KEY_TAG, tag).putString(KEY_PAGE, pageOf(json, tag)).apply()
                    main.post {
                        if (!activity.isFinishing && !activity.isDestroyed) onNewer(tag)
                    }
                } else {
                    sp.edit().remove(KEY_TAG).remove(KEY_PAGE).apply()
                }
            } catch (t: Throwable) {
                // No connection, or the feed is down: the app carries on as if
                // it had never asked.
            }
        }.start()
    }

    /** The strip was tapped: offer the download. */
    fun open(activity: AppCompatActivity) {
        val sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val tag = sp.getString(KEY_TAG, null) ?: return
        val page = sp.getString(KEY_PAGE, null)
            ?: activity.getString(R.string.update_releases_page)
        offer(activity, tag, "", page)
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

    /** Where he goes to get the build: the release's own page. */
    private fun pageOf(json: JSONObject, tag: String): String {
        val page = json.optString("html_url").trim()
        if (page.startsWith("http")) return page
        return "https://github.com/TeMoGiN/islamna/releases/tag/v$tag"
    }

    private fun tagOf(json: JSONObject): String =
        json.optString("tag_name").trim().removePrefix("v").removePrefix("V")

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

    // ---- the answer ----

    private fun offer(activity: AppCompatActivity, tag: String, apkUrl: String, page: String) {
        AlertDialog.Builder(activity)
            .setTitle(activity.getString(R.string.update_available_title, tag))
            .setMessage(activity.getString(R.string.update_available_body))
            .setPositiveButton(activity.getString(R.string.update_open_page)) { _, _ ->
                openPage(activity, page)
            }
            .setNegativeButton(activity.getString(R.string.update_close), null)
            .show()
    }

    private fun openPage(activity: AppCompatActivity, page: String) {
        runCatching {
            activity.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(page))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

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
