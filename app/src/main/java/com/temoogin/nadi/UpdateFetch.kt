package com.temoogin.nadi

import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * The download itself, kept out of the service so it can be run against the real
 * release address in a test: GitHub redirects by hand, a half-finished file is
 * continued with a Range request, and a resumed download APPENDS to what is there.
 */
object UpdateFetch {

    private const val TAG = "IslamnaUpdate"

    /** @return the bytes now in [target]. */
    fun download(
        url: String,
        target: File,
        cancelled: () -> Boolean = { false },
        onProgress: (Long, Long) -> Unit = { _, _ -> }
    ): Long {
        var done = 0L
        var total = 0L
        val already = if (target.exists()) target.length() else 0L
        val conn = openFollowing(url, already)
        val code = conn.responseCode
        Log.i(TAG, "GET $url -> $code, type=${conn.contentType}, length=${conn.contentLength}, already=$already")
        if (code == HttpURLConnection.HTTP_PARTIAL) {
            done = already
            total = already + conn.contentLengthLong.coerceAtLeast(0)
        } else if (code == HttpURLConnection.HTTP_OK) {
            target.delete()
            done = 0
            total = conn.contentLengthLong.coerceAtLeast(0)
        } else if (code == 416 && already > 0) {
            // The server says there is nothing past that point: what is on disk is
            // already the whole file (or longer), so take it again from zero.
            target.delete()
            return download(url, target, cancelled, onProgress)
        } else {
            throw IllegalStateException("HTTP $code from $url")
        }
        val type = conn.contentType ?: ""
        if (type.contains("text/html", true)) {
            throw IllegalStateException("the answer was a page, not an APK ($type)")
        }
        conn.inputStream.use { input ->
            // A resumed download must append: FileOutputStream(file) truncates, so
            // continuing a half-finished download wrote only its tail and the APK
            // arrived without its first bytes.
            val out = if (code == HttpURLConnection.HTTP_PARTIAL && already > 0) {
                FileOutputStream(target, true)
            } else {
                FileOutputStream(target)
            }
            out.use {
                val buffer = ByteArray(64 * 1024)
                var lastPost = 0L
                while (true) {
                    if (cancelled()) throw IllegalStateException("cancelled")
                    val read = input.read(buffer)
                    if (read < 0) break
                    it.write(buffer, 0, read)
                    done += read
                    val now = System.currentTimeMillis()
                    if (now - lastPost > 400) {
                        lastPost = now
                        onProgress(done, total)
                    }
                }
                it.flush()
            }
        }
        Log.i(TAG, "downloaded $done bytes of $total into ${target.absolutePath}")
        return done
    }

    /** Follows GitHub's redirects by hand, keeping the Range header on each hop. */
    fun openFollowing(url: String, already: Long): HttpURLConnection {
        var current = url
        var hops = 0
        while (true) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20000
                readTimeout = 20000
                setRequestProperty("User-Agent", "islamna-update")
                setRequestProperty("Accept", "application/octet-stream")
                if (already > 0) setRequestProperty("Range", "bytes=$already-")
            }
            val code = conn.responseCode
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                if (next.isNullOrEmpty() || hops++ > 6) {
                    throw IllegalStateException("redirect without a target from $current")
                }
                current = if (next.startsWith("http")) next else URL(URL(current), next).toString()
                continue
            }
            return conn
        }
    }
}
